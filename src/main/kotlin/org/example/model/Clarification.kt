package org.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class ClarificationType {
    TEXT,
    BUTTONS
}

@Serializable
data class ClarificationOption(
    val label: String,
    val value: String,
    val description: String? = null
)

@Serializable
data class Clarification(
    val question: String,
    val type: ClarificationType = ClarificationType.TEXT,
    val options: List<ClarificationOption> = emptyList()
)
