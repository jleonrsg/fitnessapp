package com.appfitness.data.remote

import com.appfitness.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Añade `Authorization: Bearer <jwt>` a todas las peticiones
 * excepto a los endpoints públicos de autenticación.
 */
class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

    private val publicPaths = setOf(
        "/api/auth/login",
        "/api/auth/register",
        "/api/auth/refresh"
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        if (request.url.encodedPath in publicPaths) {
            return chain.proceed(request)
        }

        val token = tokenManager.getAccessToken()
            ?: return chain.proceed(request)

        val authenticated = request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authenticated)
    }
}
