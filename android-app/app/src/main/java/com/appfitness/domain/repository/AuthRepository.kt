package com.appfitness.domain.repository

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<Unit>
    suspend fun register(name: String, email: String, password: String, goalType: String): Result<Unit>
    fun isLoggedIn(): Boolean
    fun logout()
}
