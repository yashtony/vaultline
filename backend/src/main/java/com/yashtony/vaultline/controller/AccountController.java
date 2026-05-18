package com.yashtony.vaultline.controller;

import com.yashtony.vaultline.domain.User;
import com.yashtony.vaultline.dto.AccountResponse;
import com.yashtony.vaultline.dto.TransactionResponse;
import com.yashtony.vaultline.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@PreAuthorize("hasRole('USER')")
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public List<AccountResponse> listMyAccounts(@AuthenticationPrincipal User caller) {
        return accountService.listOwn(caller);
    }

    @GetMapping("/{accountNumber}")
    public AccountResponse getAccount(@AuthenticationPrincipal User caller,
                                      @PathVariable String accountNumber) {
        return accountService.getOwn(caller, accountNumber);
    }

    @GetMapping("/{accountNumber}/transactions")
    public Page<TransactionResponse> getTransactions(
            @AuthenticationPrincipal User caller,
            @PathVariable String accountNumber,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return accountService.listTransactions(caller, accountNumber, pageable);
    }
}
