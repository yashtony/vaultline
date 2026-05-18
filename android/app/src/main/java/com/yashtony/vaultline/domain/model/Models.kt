package com.yashtony.vaultline.domain.model

import java.math.BigDecimal

data class Account(
    val id:            Long,
    val accountNumber: String,
    val type:          String,
    val balance:       BigDecimal,
    val currency:      String
)

data class Transaction(
    val id:            Long,
    val type:          String,            // DEBIT / CREDIT
    val category:      String?,
    val description:   String?,
    val amount:        BigDecimal,
    val balanceAfter:  BigDecimal,
    val currency:      String,
    val reference:     String?,
    val createdAt:     String
)

/** Lightweight Result type for use cases — avoids leaking HTTP details into the UI. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T)          : Outcome<T>
    data class Failure   (val message: String,
                          val code: String? = null) : Outcome<Nothing>
}
