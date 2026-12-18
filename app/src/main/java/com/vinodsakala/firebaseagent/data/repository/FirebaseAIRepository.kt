package com.vinodsakala.firebaseagent.data.repository

import android.R.attr.mimeType
import android.R.attr.prompt
import android.R.id.input
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.vinodsakala.firebaseagent.domain.model.HolidayItinerary
import kotlinx.coroutines.NonCancellable.children
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

interface FirebaseAIRepository {
    fun streamTextChat(prompt: String): Flow<String>
    suspend fun analyzeImage(bitmap: Bitmap, prompt: String): String
    suspend fun modifyOrGenerateImage(sourceBitmap: Bitmap?, prompt: String): Pair<String, Bitmap?>
    suspend fun understandAndSearchAudio(audioBytes: ByteArray, mimeType: String, query: String): String
    suspend fun generateVideoFromPrompt(prompt: String): String
    suspend fun generateHolidayPlan(
        destination: String,
        fromDate: String,
        toDate: String,
        adults: Int,
        children: Int,
        preferences: String
    ): HolidayItinerary
    suspend fun saveMessageToFirestore(text: String, isUser: Boolean, mode: String)
}

@Singleton
class FirebaseAIRepositoryImpl @Inject constructor(
    @Named("multimodal_chat") private val chatModel: GenerativeModel,
    @Named("image_editor") private val imageModel: GenerativeModel,
    @Named("travel_advisor") private val travelModel: GenerativeModel,
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) : FirebaseAIRepository {

    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
    private val chatSession by lazy {
        chatModel.startChat()
    }
    override fun streamTextChat(prompt: String): Flow<String> = flow {
//        val responseStream = chatModel.generateContentStream(prompt)
//        responseStream.collect { chunk ->
//            chunk.text?.let { emit(it) }
//        }

//        chatSession.sendMessageStream(prompt).collect { chunk ->
//            chunk.text?.let { emit(it) }
//        }

        var emittedAny = false
        try {
//            chatSession.sendMessageStream(prompt).collect { chunk ->
//                chunk.text?.let {
//                    emittedAny = true
//                    emit(it)
//                }
//            }
            val response = chatSession.sendMessage(prompt)
            val fullText = response.text
                ?: throw IllegalStateException("Empty response from Gemini.")
            emit(fullText)
        } catch (e: com.google.firebase.ai.type.ServerException) {
            if (!emittedAny) {
                delay(1500L)
                chatSession.sendMessageStream(prompt).collect { chunk ->
                    chunk.text?.let { emit(it) }
                }
            } else {
                throw e
            }
        }

    }.retryWhen { cause, attempt ->
        // Retry up to 2 times (attempt 0 and 1) on temporary 503 overload errors
        if (cause is com.google.firebase.ai.type.ServerException && attempt < 2) {
            delay(1500L * (attempt + 1)) // 1.5s, then 3s
            true
        } else {
            false
        }
    }

    override suspend fun analyzeImage(bitmap: Bitmap, prompt: String): String =
        retryOnOverload {
            val input = content {
                image(bitmap)
                text(prompt.ifBlank { "Analyze every detail in this image thoroughly." })
            }
            chatModel.generateContent(input).text
                ?: "No visual insights returned."
        }

    override suspend fun modifyOrGenerateImage(
        sourceBitmap: Bitmap?,
        prompt: String
    ): Pair<String, Bitmap?> = retryOnOverload {
        val input = content {
            sourceBitmap?.let { image(it) }
            text(prompt)
        }
        val response = imageModel.generateContent(input)
        val generatedText = response.text ?: "Image transformation complete."
        val generatedBitmap = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<com.google.firebase.ai.type.ImagePart>()
            ?.firstOrNull()
            ?.image

        generatedText to generatedBitmap
    }

    override suspend fun understandAndSearchAudio(
        audioBytes: ByteArray,
        mimeType: String,
        query: String
    ): String = retryOnOverload {
        val input = content {
            inlineData(audioBytes, mimeType)
            text(
                """
                Listen carefully to the attached audio clip.
                1. Provide an accurate transcription and emotional/acoustic summary.
                2. Answer the user's specific search query based on the audio: "$query"
                """.trimIndent()
            )
        }
        chatModel.generateContent(input).text
            ?: "Unable to process audio stream."
    }

    override suspend fun generateVideoFromPrompt(prompt: String): String = retryOnOverload {
        // Delegates to Firebase Cloud Function invoking Veo 2/3 & returning a signed GCS MP4 URL
        val payload = hashMapOf(
            "prompt" to prompt,
            "aspectRatio" to "16:9",
            "durationSeconds" to 5
        )
        val result = functions
            .getHttpsCallable("generateVeoVideo")
            .call(payload)
            .await()

        val data = result.data as? Map<*, *>
        data?.get("videoUrl") as? String
            ?: throw IllegalStateException("Video generation pipeline did not return a valid stream URL.")
    }

    override suspend fun generateHolidayPlan(
        destination: String,
        fromDate: String,
        toDate: String,
        adults: Int,
        children: Int,
        preferences: String
    ): HolidayItinerary = retryOnOverload {
        val prompt = """
        Create a comprehensive, realistic holiday travel itinerary with **budget-friendly, real-world pricing strictly in Indian Rupees (INR / ₹)**.
        
        Destination: $destination
        Dates: $fromDate to $toDate
        Travelers: $adults Adults, $children Children
        Style/Preferences: ${preferences.ifBlank { "Balanced sightseeing, local cuisine, and comfortable budget/mid-range stay" }}
        
        Important Pricing & Currency Rules:
        - ALL costs and budget totals MUST be in Return the exact JSON key `estimatedBudgetINR` as a **positive whole integer in INR** (e.g., `18000` for ₹18,000) — never `0`,  — NEVER use USD ($), EUR (€), or other foreign currencies, and no commas or currency symbols.
        - Provide **realistic Indian market prices** (e.g., sensible 3-star/4-star or homestay rates, local transport/cabs, and casual dining rather than luxury 5-star resorts unless requested).
        - Break down costs per person and total for the group in ₹.
        - Ensure pacing is realistic and include specific child-friendly recommendations if children > 0.
    """.trimIndent()
        val rawJson = travelModel.generateContent(prompt).text
            ?: throw IllegalStateException("Empty itinerary response from Gemini.")
        Log.d("FirebaseAiRepo", "RawJson: $rawJson")
        jsonParser.decodeFromString<HolidayItinerary>(rawJson)
    }

    override suspend fun saveMessageToFirestore(text: String, isUser: Boolean, mode: String) {
        val uid = auth.currentUser?.uid ?: return
        val record = mapOf(
            "text" to text,
            "isUser" to isUser,
            "mode" to mode,
            "timestamp" to System.currentTimeMillis()
        )
        firestore.collection("users")
            .document(uid)
            .collection("ai_history")
            .add(record)
            .await()
    }
}

private suspend fun <T> retryOnOverload(
    maxRetries: Int = 2,
    initialDelayMs: Long = 1500L,
    block: suspend () -> T
): T {
    var currentDelay = initialDelayMs
    repeat(maxRetries) {
        try {
            return block()
        } catch (e: com.google.firebase.ai.type.ServerException) {
            kotlinx.coroutines.delay(currentDelay)
            currentDelay *= 2
        }
    }
    return block()
}