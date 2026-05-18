package com.yashtony.vaultline.data.repository

import com.yashtony.vaultline.data.api.VaultlineApi
import com.yashtony.vaultline.data.dto.LoginRequestDto
import com.yashtony.vaultline.data.dto.RegisterRequestDto
import com.yashtony.vaultline.data.local.TokenStore
import com.yashtony.vaultline.domain.model.Outcome
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: VaultlineApi,
    private val tokenStore: TokenStore
) {

    suspend fun login(email: String, password: String): Outcome<Unit> = runCatching {
        val resp = api.login(LoginRequestDto(email.trim(), password))
        tokenStore.save(resp.accessToken, resp.refreshToken)
    }.fold(
        onSuccess = { Outcome.Success(Unit) },
        onFailure = { mapError(it) }
    )

    suspend fun register(email: String, password: String, fullName: String): Outcome<Unit> = runCatching {
        val resp = api.register(RegisterRequestDto(email.trim(), password, fullName.trim()))
        tokenStore.save(resp.accessToken, resp.refreshToken)
    }.fold(
        onSuccess = { Outcome.Success(Unit) },
        onFailure = { mapError(it) }
    )

    suspend fun logout() {
        tokenStore.clear()
    }

    suspend fun isLoggedIn(): Boolean = tokenStore.isLoggedIn()

    private fun mapError(t: Throwable): Outcome.Failure = when (t) {
        is HttpException -> Outcome.Failure(
            message = "Request failed (${t.code()})",
            code    = t.code().toString()
        )
        else -> Outcome.Failure(message = t.message ?: "Unknown error")
    }
}
