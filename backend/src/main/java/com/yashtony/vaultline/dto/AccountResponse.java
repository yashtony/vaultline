package com.yashtony.vaultline.dto;

import com.yashtony.vaultline.domain.Account;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record AccountResponse(
        Long id,
        String accountNumber,
        String accountType,
        BigDecimal balance,
        String currency
) {
    public static AccountResponse from(Account a) {
        BigDecimal balance = BigDecimal.valueOf(a.getBalanceMinor())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_EVEN);
        return new AccountResponse(
                a.getId(),
                a.getAccountNumber(),
                a.getAccountType().name(),
                balance,
                a.getCurrency()
        );
    }
}
