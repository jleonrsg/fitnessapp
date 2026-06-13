package com.appfitness.domain.model

import java.io.File

data class ProgressPhoto(
    val url: String,
    val type: String // FRONT | BACK | SIDE | OTHER
)

data class TrackingEntry(
    val id: String,
    val date: Long,
    val weightKg: Float,
    val photos: List<ProgressPhoto>,
    val measurements: Map<String, Float>?,
    val note: String?,
    val aiFeedback: AIAnalysis?,
    val isSynced: Boolean = true
)

data class AIAnalysis(
    val feedback: String,
    val progressScore: Int,
    val recommendations: List<String>
)

/** Foto pendiente de subir, seleccionada en el formulario de registro */
data class NewProgressPhoto(
    val file: File,
    val type: String // FRONT | BACK | SIDE
)
