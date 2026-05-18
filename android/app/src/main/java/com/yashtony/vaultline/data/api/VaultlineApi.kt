package com.yashtony.vaultline.data.api

import com.yashtony.vaultline.data.dto.AccountDto
import com.yashtony.vaultline.data.dto.AuthResponseDto
import com.yashtony.vaultline.data.dto.LoginRequestDto
import com.yashtony.vaultline.data.dto.PageDto
import com.yashtony.vaultline.data.dto.RefreshRequestDto
import com.yashtony.vaultline.data.dto.RegisterRequestDto
import com.yashtony.vaultline.data.dto.TransactionDto
import com.yashtony.vaultline.data.dto.TransferRequestDto
import com.yashtony.vaultline.data.dto.TransferResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface VaultlineApi {

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): AuthResponseDto

    @GET("api/accounts")
    suspend fun listAccounts(): List<AccountDto>

    @GET("api/accounts/{accountNumber}")
    suspend fun getAccount(@Path("accountNumber") accountNumber: String): AccountDto

    @GET("api/accounts/{accountNumber}/transactions")
    suspend fun getTransactions(
        @Path("accountNumber") accountNumber: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): PageDto<TransactionDto>

    @POST("api/transfers")
    suspend fun transfer(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: TransferRequestDto
    ): TransferResponseDto
}
