package com.yashtony.vaultline.dto;

import com.yashtony.vaultline.domain.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

public record TransactionResponse(
        Long id,
        String type,
        String category,
        String description,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String currency,
        String reference,
        Instant createdAt
) {
    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getType().name(),
                t.getCategory(),
                t.getDescription(),
                toDecimal(t.getAmountMinor()),
                toDecimal(t.getBalanceAfterMinor()),
                t.getCurrency(),
                t.getReference(),
                t.getCreatedAt()
        );
    }

    private static BigDecimal toDecimal(long minor) {
        return BigDecimal.valueOf(minor).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_EVEN);
    }
}
