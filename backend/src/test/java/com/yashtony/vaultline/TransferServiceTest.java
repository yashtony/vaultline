package com.yashtony.vaultline;

import com.yashtony.vaultline.domain.Account;
import com.yashtony.vaultline.domain.Role;
import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.TransferRequest;
import com.yashtony.vaultline.dto.TransferResponse;
import com.yashtony.vaultline.exception.BusinessException;
import com.yashtony.vaultline.repository.AccountRepository;
import com.yashtony.vaultline.repository.TransactionRepository;
import com.yashtony.vaultline.repository.UserRepository;
import com.yashtony.vaultline.service.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TransferServiceTest {

    @Autowired TransferService       transferService;
    @Autowired UserRepository        users;
    @Autowired AccountRepository     accounts;
    @Autowired TransactionRepository transactions;
    @Autowired PasswordEncoder       encoder;

    private User    alice;
    private Account aliceChecking;
    private Account bobChecking;

    @BeforeEach
    void seed() {
        alice = users.save(User.builder()
                .email("alice@example.com")
                .passwordHash(encoder.encode("secret123"))
                .fullName("Alice")
                .role(Role.USER)
                .build());

        User bob = users.save(User.builder()
                .email("bob@example.com")
                .passwordHash(encoder.encode("secret123"))
                .fullName("Bob")
                .role(Role.USER)
                .build());

        aliceChecking = accounts.save(Account.builder()
                .user(alice)
                .accountNumber("VL00000000000001")
                .accountType(Account.Type.CHECKING)
                .balanceMinor(100_000L) // $1000.00
                .currency("USD")
                .build());

        bobChecking = accounts.save(Account.builder()
                .user(bob)
                .accountNumber("VL00000000000002")
                .accountType(Account.Type.CHECKING)
                .balanceMinor(50_000L)  // $500.00
                .currency("USD")
                .build());
    }

    @Test
    void happyPath_debitsAndCreditsAndWritesLedger() {
        TransferResponse r = transferService.transfer(alice, "key-1",
                new TransferRequest("VL00000000000001", "VL00000000000002",
                        new BigDecimal("100.50"), "rent"));

        assertThat(r.amount()).isEqualByComparingTo("100.50");
        assertThat(r.fromBalanceAfter()).isEqualByComparingTo("899.50");
        assertThat(r.idempotentReplay()).isFalse();

        Account from = accounts.findById(aliceChecking.getId()).orElseThrow();
        Account to   = accounts.findById(bobChecking.getId()).orElseThrow();
        assertThat(from.getBalanceMinor()).isEqualTo(89_950L);
        assertThat(to.getBalanceMinor()).isEqualTo(60_050L);

        // Double-entry: exactly one DEBIT and one CREDIT linked by reference
        long debits = transactions.findAll().stream()
                .filter(t -> r.reference().equals(t.getReference())
                        && t.getType() == com.yashtony.vaultline.domain.Transaction.Type.DEBIT)
                .count();
        long credits = transactions.findAll().stream()
                .filter(t -> r.reference().equals(t.getReference())
                        && t.getType() == com.yashtony.vaultline.domain.Transaction.Type.CREDIT)
                .count();
        assertThat(debits).isEqualTo(1);
        assertThat(credits).isEqualTo(1);
    }

    @Test
    void idempotentReplay_returnsOriginalRefAndDoesNotDebitAgain() {
        TransferResponse first = transferService.transfer(alice, "dedupe-1",
                new TransferRequest("VL00000000000001", "VL00000000000002",
                        new BigDecimal("25.00"), "coffee"));

        TransferResponse replay = transferService.transfer(alice, "dedupe-1",
                new TransferRequest("VL00000000000001", "VL00000000000002",
                        new BigDecimal("25.00"), "coffee"));

        assertThat(replay.reference()).isEqualTo(first.reference());
        assertThat(replay.idempotentReplay()).isTrue();

        Account from = accounts.findById(aliceChecking.getId()).orElseThrow();
        // Balance only decreased once, by $25.00
        assertThat(from.getBalanceMinor()).isEqualTo(100_000L - 2_500L);
    }

    @Test
    void insufficientFunds_throwsAndDoesNotMutate() {
        assertThatThrownBy(() -> transferService.transfer(alice, "fund-fail",
                new TransferRequest("VL00000000000001", "VL00000000000002",
                        new BigDecimal("9999.99"), "too much")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("INSUFFICIENT_FUNDS");

        Account from = accounts.findById(aliceChecking.getId()).orElseThrow();
        assertThat(from.getBalanceMinor()).isEqualTo(100_000L); // unchanged
    }

    @Test
    void cannotTransferFromAccountYouDoNotOwn() {
        assertThatThrownBy(() -> transferService.transfer(alice, "not-yours",
                new TransferRequest("VL00000000000002", "VL00000000000001",
                        new BigDecimal("10.00"), "nope")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("FORBIDDEN");
    }

    @Test
    void cannotTransferToSameAccount() {
        assertThatThrownBy(() -> transferService.transfer(alice, "same",
                new TransferRequest("VL00000000000001", "VL00000000000001",
                        new BigDecimal("10.00"), "self")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("SAME_ACCOUNT");
    }

    @Test
    void unknownDestinationAccountThrowsNotFound() {
        assertThatThrownBy(() -> transferService.transfer(alice, "unknown",
                new TransferRequest("VL00000000000001", "VL99999999999999",
                        new BigDecimal("10.00"), "ghost")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not found");
    }
}
