package com.yashtony.vaultline.service;

import com.yashtony.vaultline.domain.Account;
import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.AccountResponse;
import com.yashtony.vaultline.dto.TransactionResponse;
import com.yashtony.vaultline.exception.BusinessException;
import com.yashtony.vaultline.repository.AccountRepository;
import com.yashtony.vaultline.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository     accounts;
    private final TransactionRepository transactions;

    @Transactional(readOnly = true)
    public List<AccountResponse> listOwn(User caller) {
        return accounts.findByUserId(caller.getId()).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getOwn(User caller, String accountNumber) {
        Account a = lookupOwned(caller, accountNumber);
        return AccountResponse.from(a);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> listTransactions(User caller, String accountNumber, Pageable pageable) {
        Account a = lookupOwned(caller, accountNumber);
        return transactions.findByAccountIdOrderByCreatedAtDesc(a.getId(), pageable)
                .map(TransactionResponse::from);
    }

    private Account lookupOwned(User caller, String accountNumber) {
        Account a = accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> BusinessException.notFound("Account"));
        if (!a.getUser().getId().equals(caller.getId())) {
            throw BusinessException.forbidden("You do not own this account");
        }
        return a;
    }
}
