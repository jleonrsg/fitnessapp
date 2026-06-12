package com.appfitness.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("/api/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("/api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("/api/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): AuthResponse
}

data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
    val goalType: String? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RefreshRequest(
    val refreshToken: String
)

data class AuthResponse(
    val success: Boolean,
    val token: String?,
    val refreshToken: String?,
    val user: UserDto?,
    val message: String?
)

data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val goalType: String?
)
