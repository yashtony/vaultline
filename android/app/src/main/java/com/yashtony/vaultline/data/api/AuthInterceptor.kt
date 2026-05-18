package com.yashtony.vaultline.data.api

import com.yashtony.vaultline.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the access token (if any) to every outgoing request, except for
 * the auth endpoints which are part of the token-acquisition flow.
 */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        if (path.startsWith("/api/auth/")) {
            return chain.proceed(request)
        }

        val token: String? = runBlocking { tokenStore.accessToken() }
        val authed = if (token.isNullOrBlank()) request
                     else request.newBuilder()
                         .addHeader("Authorization", "Bearer $token")
                         .build()

        return chain.proceed(authed)
    }
}
