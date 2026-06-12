package com.appfitness.data.remote

import com.appfitness.data.local.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Cuando una petición devuelve 401, intenta renovar el access token
 * con el refresh token (POST /api/auth/refresh) y reintenta la petición.
 * Si el refresco falla, limpia la sesión (la UI redirigirá a Login).
 *
 * Nota: authApi debe venir de un Retrofit SIN AuthInterceptor para
 * evitar dependencias circulares (ver @Named("authRetrofit") en AppModule).
 */
class TokenAuthenticator(
    private val tokenManager: TokenManager,
    private val authApi: AuthApi
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Evitar bucles: si ya reintentamos una vez, abandonar
        if (responseCount(response) >= 2) return null

        val refreshToken = tokenManager.getRefreshToken() ?: return null

        synchronized(this) {
            // Otro hilo puede haber refrescado ya mientras esperábamos el lock
            val currentAccess = tokenManager.getAccessToken()
            val failedWith = response.request.header("Authorization")?.removePrefix("Bearer ")
            if (currentAccess != null && currentAccess != failedWith) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }

            val newAccess = try {
                val res = runBlocking { authApi.refresh(RefreshRequest(refreshToken)) }
                if (res.success && res.token != null) {
                    tokenManager.saveTokens(res.token, res.refreshToken ?: refreshToken)
                    res.token
                } else null
            } catch (e: Exception) {
                null
            }

            return if (newAccess == null) {
                tokenManager.clear()
                null
            } else {
                response.request.newBuilder()
                    .header("Authorization", "Bearer $newAccess")
                    .build()
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
