package com.appfitness.domain.model

data class TrackingEntry(
    val id: String,
    val date: Long,
    val weightKg: Float,
    val photoUrls: List<String>,
    val measurements: Map<String, Float>?,
    val note: String?,
    val aiFeedback: AIAnalysis?
)

data class AIAnalysis(
    val feedback: String,
    val progressScore: Int,
    val recommendations: List<String>
)
