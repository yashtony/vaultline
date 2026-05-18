package com.yashtony.vaultline.data.dto

import com.squareup.moshi.JsonClass
import java.math.BigDecimal

// --- Auth ---

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val email:    String,
    val password: String,
    val fullName: String
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val email:    String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshRequestDto(
    val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val accessToken:      String,
    val refreshToken:     String,
    val tokenType:        String,
    val expiresInSeconds: Long
)

// --- Accounts / Transactions ---

@JsonClass(generateAdapter = true)
data class AccountDto(
    val id:            Long,
    val accountNumber: String,
    val accountType:   String,
    val balance:       BigDecimal,
    val currency:      String
)

@JsonClass(generateAdapter = true)
data class TransactionDto(
    val id:            Long,
    val type:          String,
    val category:      String?,
    val description:   String?,
    val amount:        BigDecimal,
    val balanceAfter:  BigDecimal,
    val currency:      String,
    val reference:     String?,
    val createdAt:     String
)

// --- Transfers ---

@JsonClass(generateAdapter = true)
data class TransferRequestDto(
    val fromAccountNumber: String,
    val toAccountNumber:   String,
    val amount:            BigDecimal,
    val description:       String?
)

@JsonClass(generateAdapter = true)
data class TransferResponseDto(
    val reference:         String,
    val fromAccountNumber: String,
    val toAccountNumber:   String,
    val amount:            BigDecimal,
    val fromBalanceAfter:  BigDecimal,
    val currency:          String,
    val executedAt:        String,
    val idempotentReplay:  Boolean
)

// --- Spring Pageable response ---

@JsonClass(generateAdapter = true)
data class PageDto<T>(
    val content:       List<T>,
    val number:        Int,
    val size:          Int,
    val totalElements: Long,
    val totalPages:    Int,
    val last:          Boolean
)
