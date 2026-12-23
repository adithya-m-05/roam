package com.app.roam.data.model

data class JourneySummary(
    val journey: Journey,
    val mediaCount: Int,
    val photoCount: Int,
    val videoCount: Int,
    val noteCount: Int,
    val previewPaths: List<String>
)
