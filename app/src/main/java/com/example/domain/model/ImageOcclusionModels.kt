package com.example.domain.model

data class OcclusionBox(
    val id: String,
    val left: Float,   // normalized 0f..1f
    val top: Float,    // normalized 0f..1f
    val right: Float,  // normalized 0f..1f
    val bottom: Float, // normalized 0f..1f
    val label: String = ""
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

data class OcclusionDeck(
    val id: String,
    val title: String,
    val imagePath: String,
    val boxes: List<OcclusionBox>,
    val createdAt: Long
)
