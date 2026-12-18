package com.vinodsakala.firebaseagent.domain.model

import android.graphics.Bitmap
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

enum class AiFeatureMode(val title: String, val subtitle: String) {
    CHAT_STREAM("Gemini Chat", "Real-time multimodal reasoning"),
    AUDIO_UNDERSTANDING("Audio Intelligence", "Analyze & search recorded audio via Gemini"),
    IMAGE_ANALYSIS("Vision Inspector", "Deep OCR, scene & object understanding"),
    IMAGE_MODIFICATION("Magic Image Studio", "Generate & restyle images with prompts"),
    VIDEO_GENERATION("Veo Video Studio", "Text-to-video synthesis via Firebase")
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val featureMode: AiFeatureMode = AiFeatureMode.CHAT_STREAM,
    val attachedBitmap: Bitmap? = null,
    val generatedBitmap: Bitmap? = null,
    val generatedVideoUrl: String? = null,
    val audioTranscriptBadge: String? = null,
    val isStreaming: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class HolidayItinerary(
    val destination: String = "",
    val summary: String = "",
    @JsonNames("estimatedBudgetINR", "estimatedBudgetInr", "estimatedBudget", "estimated_budget_inr", "totalBudgetINR")
    val estimatedBudgetINR: Int = 0,
    val packingTips: List<String> = emptyList(),
    val days: List<DayPlan> = emptyList()
)

@Serializable
data class DayPlan(
    val dayNumber: Int = 1,
    val title: String = "",
    val morningActivity: String = "",
    val afternoonActivity: String = "",
    val eveningActivity: String = "",
    val kidFriendlyNote: String = ""
)