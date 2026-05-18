package com.yashtony.vaultline.service;

import com.yashtony.vaultline.domain.Account;
import com.yashtony.vaultline.domain.Transaction;
import com.yashtony.vaultline.domain.TransferIdempotency;
import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.TransferRequest;
import com.yashtony.vaultline.dto.TransferResponse;
import com.yashtony.vaultline.exception.BusinessException;
import com.yashtony.vaultline.repository.AccountRepository;
import com.yashtony.vaultline.repository.TransactionRepository;
import com.yashtony.vaultline.repository.TransferIdempotencyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Money-movement pipeline for Vaultline.
 *
 * Guarantees:
 *  - <b>Idempotency</b> — repeated requests with the same Idempotency-Key from the
 *    same user return the original outcome instead of debiting twice.
 *  - <b>Race-safety</b> — accounts are loaded with a pessimistic write lock, so
 *    two concurrent transfers cannot read a stale balance.
 *  - <b>Double-entry ledger</b> — every successful transfer writes a DEBIT row
 *    on the source and a matching CREDIT row on the destination, linked by a
 *    shared reference uuid.
 *  - <b>Currency-safe arithmetic</b> — amounts move in minor units (long), never
 *    via {@code BigDecimal} math, so we don't lose cents to rounding.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransferService {

    private final AccountRepository              accounts;
    private final TransactionRepository          transactions;
    private final TransferIdempotencyRepository  idempotency;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransferResponse transfer(User caller, String idempotencyKey, TransferRequest req) {

        // 1. Idempotency replay check ---------------------------------------
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<TransferIdempotency> existing =
                    idempotency.findByIdempotencyKeyAndUserId(idempotencyKey, caller.getId());
            if (existing.isPresent()) {
                log.info("Idempotent replay: user={} key={} ref={}",
                        caller.getId(), idempotencyKey, existing.get().getTransferRef());
                return replayResponse(existing.get().getTransferRef());
            }
        }

        // 2. Validation ------------------------------------------------------
        if (req.fromAccountNumber().equals(req.toAccountNumber())) {
            throw BusinessException.badRequest("SAME_ACCOUNT", "Source and destination must differ");
        }
        long amountMinor = toMinor(req.amount());
        if (amountMinor <= 0) {
            throw BusinessException.badRequest("INVALID_AMOUNT", "Amount must be positive");
        }

        Account from = accounts.findByAccountNumber(req.fromAccountNumber())
                .orElseThrow(() -> BusinessException.notFound("Source account"));
        Account to = accounts.findByAccountNumber(req.toAccountNumber())
                .orElseThrow(() -> BusinessException.notFound("Destination account"));

        if (!from.getUser().getId().equals(caller.getId())) {
            throw BusinessException.forbidden("You do not own the source account");
        }
        if (!from.getCurrency().equals(to.getCurrency())) {
            throw BusinessException.badRequest("CURRENCY_MISMATCH", "Cross-currency transfer not supported");
        }

        // 3. Lock both account rows in a deterministic order to avoid deadlock
        Long lowId  = Math.min(from.getId(), to.getId());
        Long highId = Math.max(from.getId(), to.getId());
        accounts.findByIdForUpdate(lowId)
                .orElseThrow(() -> BusinessException.notFound("Account"));
        accounts.findByIdForUpdate(highId)
                .orElseThrow(() -> BusinessException.notFound("Account"));

        // Re-load after locking to pick up any concurrent change
        from = accounts.findById(from.getId()).orElseThrow();
        to   = accounts.findById(to.getId()).orElseThrow();

        if (from.getBalanceMinor() < amountMinor) {
            throw BusinessException.badRequest("INSUFFICIENT_FUNDS",
                    "Source account has insufficient balance for this transfer");
        }

        // 4. Mutate balances --------------------------------------------------
        long newFromBalance = from.getBalanceMinor() - amountMinor;
        long newToBalance   = to.getBalanceMinor()   + amountMinor;
        from.setBalanceMinor(newFromBalance);
        to.setBalanceMinor(newToBalance);
        accounts.save(from);
        accounts.save(to);

        // 5. Write double-entry ledger rows -----------------------------------
        String reference = UUID.randomUUID().toString();

        Transaction debit = Transaction.builder()
                .account(from)
                .counterparty(to)
                .type(Transaction.Type.DEBIT)
                .category("TRANSFER")
                .description(req.description())
                .amountMinor(amountMinor)
                .balanceAfterMinor(newFromBalance)
                .currency(from.getCurrency())
                .reference(reference)
                .build();

        Transaction credit = Transaction.builder()
                .account(to)
                .counterparty(from)
                .type(Transaction.Type.CREDIT)
                .category("TRANSFER")
                .description(req.description())
                .amountMinor(amountMinor)
                .balanceAfterMinor(newToBalance)
                .currency(to.getCurrency())
                .reference(reference)
                .build();

        transactions.save(debit);
        transactions.save(credit);

        // 6. Record idempotency key ------------------------------------------
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotency.save(TransferIdempotency.builder()
                    .idempotencyKey(idempotencyKey)
                    .userId(caller.getId())
                    .transferRef(reference)
                    .build());
        }

        log.info("Transfer executed: ref={} from={} to={} amount={} {}",
                reference, from.getAccountNumber(), to.getAccountNumber(),
                req.amount(), from.getCurrency());

        return new TransferResponse(
                reference,
                from.getAccountNumber(),
                to.getAccountNumber(),
                req.amount(),
                fromMinor(newFromBalance),
                from.getCurrency(),
                Instant.now(),
                false
        );
    }

    // -------- helpers --------

    private TransferResponse replayResponse(String reference) {
        // Recover the DEBIT row to reconstruct the response for the client.
        // (Stored ledger is the source of truth, not a side cache.)
        Transaction debit = transactions.findAll().stream()
                .filter(t -> reference.equals(t.getReference())
                        && t.getType() == Transaction.Type.DEBIT)
                .findFirst()
                .orElseThrow(() -> BusinessException.notFound("Transfer"));
        return new TransferResponse(
                reference,
                debit.getAccount().getAccountNumber(),
                debit.getCounterparty().getAccountNumber(),
                fromMinor(debit.getAmountMinor()),
                fromMinor(debit.getBalanceAfterMinor()),
                debit.getCurrency(),
                debit.getCreatedAt(),
                true
        );
    }

    private static long toMinor(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).longValueExact();
    }

    private static BigDecimal fromMinor(long minor) {
        return BigDecimal.valueOf(minor).movePointLeft(2);
    }
}
