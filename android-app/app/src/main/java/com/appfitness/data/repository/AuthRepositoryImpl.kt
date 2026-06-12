package com.appfitness.data.repository

import com.appfitness.data.local.TokenManager
import com.appfitness.data.remote.AuthApi
import com.appfitness.data.remote.LoginRequest
import com.appfitness.data.remote.RegisterRequest
import com.appfitness.domain.repository.AuthRepository
import retrofit2.HttpException
import java.io.IOException

class AuthRepositoryImpl(
    private val api: AuthApi,
    private val tokenManager: TokenManager
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<Unit> {
        return try {
            val res = api.login(LoginRequest(email, password))
            if (res.success && res.token != null && res.refreshToken != null) {
                tokenManager.saveTokens(res.token, res.refreshToken)
                Result.success(Unit)
            } else {
                Result.failure(Exception(res.message ?: "Credenciales inválidas"))
            }
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> "Credenciales inválidas"
                429 -> "Demasiados intentos. Espera unos minutos."
                else -> "Error del servidor (${e.code()})"
            }
            Result.failure(Exception(msg))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    override suspend fun register(name: String, email: String, password: String, goalType: String): Result<Unit> {
        return try {
            val res = api.register(RegisterRequest(email, password, name, goalType))
            if (res.success && res.token != null && res.refreshToken != null) {
                tokenManager.saveTokens(res.token, res.refreshToken)
                Result.success(Unit)
            } else {
                Result.failure(Exception(res.message ?: "No se pudo crear la cuenta"))
            }
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                400 -> "Datos inválidos o el usuario ya existe"
                429 -> "Demasiados intentos. Espera unos minutos."
                else -> "Error del servidor (${e.code()})"
            }
            Result.failure(Exception(msg))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    override fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()

    override fun logout() = tokenManager.clear()
}
