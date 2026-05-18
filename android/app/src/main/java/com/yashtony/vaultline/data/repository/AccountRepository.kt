package com.yashtony.vaultline.data.repository

import com.yashtony.vaultline.data.api.VaultlineApi
import com.yashtony.vaultline.data.dto.TransferRequestDto
import com.yashtony.vaultline.data.local.TransactionDao
import com.yashtony.vaultline.data.local.TransactionEntity
import com.yashtony.vaultline.domain.model.Account
import com.yashtony.vaultline.domain.model.Outcome
import com.yashtony.vaultline.domain.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepository @Inject constructor(
    private val api: VaultlineApi,
    private val transactionDao: TransactionDao
) {

    suspend fun listAccounts(): Outcome<List<Account>> = runCatching {
        api.listAccounts().map {
            Account(it.id, it.accountNumber, it.accountType, it.balance, it.currency)
        }
    }.fold(
        onSuccess = { Outcome.Success(it) },
        onFailure = { Outcome.Failure(it.message ?: "Failed to load accounts") }
    )

    /** Offline-first stream backed by Room; refreshes from the API on demand. */
    fun observeTransactions(accountNumber: String): Flow<List<Transaction>> =
        transactionDao.observeRecent(accountNumber).map { rows ->
            rows.map { e ->
                Transaction(
                    id           = e.id,
                    type         = e.type,
                    category     = e.category,
                    description  = e.description,
                    amount       = BigDecimal.valueOf(e.amountMinor).movePointLeft(2),
                    balanceAfter = BigDecimal.valueOf(e.balanceAfterMinor).movePointLeft(2),
                    currency     = e.currency,
                    reference    = e.reference,
                    createdAt    = e.createdAt
                )
            }
        }

    suspend fun refreshTransactions(accountNumber: String): Outcome<Unit> = runCatching {
        val page = api.getTransactions(accountNumber, page = 0, size = 50)
        val entities = page.content.map { dto ->
            TransactionEntity(
                id            = dto.id,
                accountNumber = accountNumber,
                type          = dto.type,
                category      = dto.category,
                description   = dto.description,
                amountMinor       = dto.amount.movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).toLong(),
                balanceAfterMinor = dto.balanceAfter.movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).toLong(),
                currency      = dto.currency,
                reference     = dto.reference,
                createdAt     = dto.createdAt
            )
        }
        transactionDao.upsertAll(entities)
    }.fold(
        onSuccess = { Outcome.Success(Unit) },
        onFailure = { Outcome.Failure(it.message ?: "Refresh failed") }
    )
}

@Singleton
class TransferRepository @Inject constructor(
    private val api: VaultlineApi
) {

    /** Generates a fresh idempotency key for each user-initiated transfer attempt. */
    fun newIdempotencyKey(): String = UUID.randomUUID().toString()

    suspend fun transfer(
        idempotencyKey: String,
        from: String, to: String, amount: BigDecimal, description: String?
    ): Outcome<Unit> = runCatching {
        api.transfer(idempotencyKey, TransferRequestDto(from, to, amount, description))
    }.fold(
        onSuccess = { Outcome.Success(Unit) },
        onFailure = {
            val msg = if (it is HttpException) "Transfer failed (${it.code()})" else it.message ?: "Transfer failed"
            Outcome.Failure(msg)
        }
    )
}
