package com.vinodsakala.firebaseagent.presentation.dashboard


import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vinodsakala.firebaseagent.data.repository.FirebaseAIRepository
import com.vinodsakala.firebaseagent.domain.model.AiFeatureMode
import com.vinodsakala.firebaseagent.domain.model.ChatMessage

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID
import javax.inject.Inject
import kotlin.collections.map

data class DashboardUiState(
    val activeMode: AiFeatureMode = AiFeatureMode.CHAT_STREAM,
    val inputText: String = "",
    val selectedBitmap: Bitmap? = null,
    val recordedAudioBytes: ByteArray? = null,
    val isVoiceListening: Boolean = false,
    val liveVoicePartialText: String = "",
    val isProcessing: Boolean = false,
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            text = "Welcome to NexusAI Studio. Select any Firebase AI capability from the side menu—Chat, Audio Search, Vision Analysis, Image Modification, Video Generation, or the Holiday Travel Advisor—or tap the orange mic FAB to search by voice.",
            isUser = false
        )
    ),
    val errorBanner: String? = null
)

sealed interface DashboardIntent {
    data class SelectMode(val mode: AiFeatureMode) : DashboardIntent
    data class UpdateInput(val text: String) : DashboardIntent
    data class AttachBitmap(val bitmap: Bitmap?) : DashboardIntent
    data class AttachAudio(val bytes: ByteArray?) : DashboardIntent
    data class VoiceStateChanged(val listening: Boolean, val partialText: String = "") : DashboardIntent
    data class VoiceResultConfirmed(val spokenText: String) : DashboardIntent
    data object SendPrompt : DashboardIntent
    data object DismissError : DashboardIntent
}

sealed interface DashboardEffect {
    data object LaunchVoiceRecognizer : DashboardEffect
    data object ScrollToBottom : DashboardEffect
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: FirebaseAIRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<DashboardEffect>()
    val effect: SharedFlow<DashboardEffect> = _effect.asSharedFlow()

    fun onIntent(intent: DashboardIntent) {
        when (intent) {
            is DashboardIntent.SelectMode -> _state.update {
                it.copy(activeMode = intent.mode, errorBanner = null)
            }
            is DashboardIntent.UpdateInput -> _state.update { it.copy(inputText = intent.text) }
            is DashboardIntent.AttachBitmap -> _state.update { it.copy(selectedBitmap = intent.bitmap) }
            is DashboardIntent.AttachAudio -> _state.update { it.copy(recordedAudioBytes = intent.bytes) }
            is DashboardIntent.VoiceStateChanged -> _state.update {
                it.copy(isVoiceListening = intent.listening, liveVoicePartialText = intent.partialText)
            }
            is DashboardIntent.VoiceResultConfirmed -> {
                _state.update {
                    it.copy(
                        isVoiceListening = false,
                        liveVoicePartialText = "",
                        inputText = intent.spokenText
                    )
                }
                executePrompt(voiceTriggered = true)
            }
            DashboardIntent.SendPrompt -> executePrompt(voiceTriggered = false)
            DashboardIntent.DismissError -> _state.update { it.copy(errorBanner = null) }
        }
    }

    fun triggerVoiceSearch() {
        viewModelScope.launch {
            _effect.emit(DashboardEffect.LaunchVoiceRecognizer)
        }
    }

    private fun executePrompt(voiceTriggered: Boolean) {
        val current = _state.value
        val prompt = current.inputText.trim()
        if (prompt.isEmpty() && current.selectedBitmap == null && current.recordedAudioBytes == null) return

        val userMsg = ChatMessage(
            text = prompt.ifEmpty { "Analyze attached media" },
            isUser = true,
            featureMode = current.activeMode,
            attachedBitmap = current.selectedBitmap,
            audioTranscriptBadge = if (voiceTriggered) "Voice-to-Text Search" else null
        )

        val bitmapSnapshot = current.selectedBitmap
        val audioSnapshot = current.recordedAudioBytes
        val modeSnapshot = current.activeMode

        _state.update {
            it.copy(
                messages = it.messages + userMsg,
                inputText = "",
                selectedBitmap = null,
                recordedAudioBytes = null,
                isProcessing = true,
                errorBanner = null
            )
        }

        // 1. Save to Firestore in the background so it NEVER blocks the AI response
        viewModelScope.launch {
            runCatching {
                withTimeout(5_000L) {
                    repository.saveMessageToFirestore(userMsg.text, isUser = true, mode = modeSnapshot.name)
                }
            }.onFailure { err ->
                android.util.Log.w("DashboardVM", "Firestore save skipped: ${err.message}")
            }
        }
        viewModelScope.launch {
            _effect.emit(DashboardEffect.ScrollToBottom)
            try {
                withTimeout(60_000L) {
                    when {
                        // 1. Image attached while in regular Chat mode -> analyze it directly
                        modeSnapshot == AiFeatureMode.CHAT_STREAM && bitmapSnapshot != null -> {
                            val reply = repository.analyzeImage(
                                bitmap = bitmapSnapshot,
                                prompt = prompt.ifBlank { "Describe this image in detail." }
                            )
                            _state.update { it.copy(isProcessing = false) }
                            appendBotMessage(
                                ChatMessage(
                                    text = reply,
                                    isUser = false,
                                    featureMode = AiFeatureMode.IMAGE_ANALYSIS
                                )
                            )
                        }
                        modeSnapshot == AiFeatureMode.CHAT_STREAM -> handleStreamingChat(prompt)
                        modeSnapshot == AiFeatureMode.IMAGE_ANALYSIS -> {
                            val bmp = bitmapSnapshot ?: throw IllegalArgumentException("Attach an image first for Vision Analysis.")
                            val reply = repository.analyzeImage(bmp, prompt)
                            appendBotMessage(
                                ChatMessage(
                                    text = reply,
                                    isUser = false,
                                    featureMode = modeSnapshot
                                )
                            )
                        }
                        modeSnapshot == AiFeatureMode.IMAGE_MODIFICATION -> {
                            val (replyText, resultBmp) = repository.modifyOrGenerateImage(bitmapSnapshot, prompt)
                            appendBotMessage(
                                ChatMessage(
                                    text = replyText,
                                    isUser = false,
                                    featureMode = modeSnapshot,
                                    generatedBitmap = resultBmp
                                )
                            )
                        }
                        modeSnapshot == AiFeatureMode.AUDIO_UNDERSTANDING -> {
                            val audio = audioSnapshot ?: throw IllegalArgumentException("Record or attach an audio sample first.")
                            val reply = repository.understandAndSearchAudio(audio, "audio/mp4", prompt)
                            appendBotMessage(
                                ChatMessage(
                                    text = reply,
                                    isUser = false,
                                    featureMode = modeSnapshot
                                )
                            )
                        }
                        modeSnapshot == AiFeatureMode.VIDEO_GENERATION -> {
                            val videoUrl = repository.generateVideoFromPrompt(prompt)
                            appendBotMessage(
                                ChatMessage(
                                    text = "Generated video for: \"$prompt\"",
                                    isUser = false,
                                    featureMode = modeSnapshot,
                                    generatedVideoUrl = videoUrl
                                )
                            )
                        }
                    }
                }
            } catch (e: com.google.firebase.ai.type.ServerException) {
                showAiError("Gemini is temporarily busy (server overloaded). Please tap send to retry in a few seconds.")
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                showAiError(
                    "Request timed out after 30s. Check your internet connection, Firebase App Check debug token, or whether Firebase AI Logic is enabled in the Firebase Console."
                )
            } catch (e: Throwable) {
                Log.e(
                    "DashboardVM",
                    "Firebase AI error: type=${e::class.simpleName}, msg=${e.message}, cause=${e.cause}",
                    e
                )
                showAiError("Firebase AI Error: ${e.cause?.localizedMessage ?: e.localizedMessage ?: e::class.simpleName}")
            }

        }
    }

    private suspend fun showAiError(message: String) {
        _state.update { state ->
            state.copy(
                isProcessing = false,
                errorBanner = message,
                // Clean up any empty streaming placeholder bubble
                messages = state.messages.filterNot { it.isStreaming && it.text.isEmpty() } +
                        ChatMessage(text = "⚠️ $message", isUser = false)
            )
        }
        _effect.emit(DashboardEffect.ScrollToBottom)
    }

    private suspend fun handleStreamingChat(prompt: String) {
        val streamMsgId = UUID.randomUUID().toString()
        appendBotMessage(
            ChatMessage(
                id = streamMsgId,
                text = "",
                isUser = false,
                isStreaming = true
            )
        )

        val builder = StringBuilder()
        try {
            repository.streamTextChat(prompt).collect { chunk ->
                builder.append(chunk)
                val accumulated = builder.toString()
                _state.update { state ->
                    state.copy(
                        errorBanner = null,
                        messages = state.messages.map { msg ->
                            if (msg.id == streamMsgId) msg.copy(text = accumulated) else msg
                        }
                    )
                }
                _effect.emit(DashboardEffect.ScrollToBottom)
            }
        } catch (e: Throwable) {
            if (builder.isEmpty()) {
                // Nothing was received yet -> propagate so the error banner shows
                throw e
            } else {
                // Partial response already streamed -> log it, keep the text cleanly
                Log.w("DashboardVM", "Stream interrupted after ${builder.length} chars", e)
            }
        } finally {
            _state.update { state ->
                state.copy(
                    isProcessing = false,
                    messages = state.messages.map { msg ->
                        if (msg.id == streamMsgId) msg.copy(isStreaming = false) else msg
                    }
                )
            }
        }

        _state.update { state ->
            state.copy(
                isProcessing = false,
                messages = state.messages.map { msg ->
                    if (msg.id == streamMsgId) msg.copy(isStreaming = false) else msg
                }
            )
        }

        viewModelScope.launch {
            runCatching {
                withTimeout(5_000L) {
                    repository.saveMessageToFirestore(builder.toString(), isUser = false, mode = AiFeatureMode.CHAT_STREAM.name)
                }
            }
        }
    }

    private suspend fun appendBotMessage(message: ChatMessage) {
        _state.update {
            it.copy(
                isProcessing = false,
                messages = it.messages + message
            )
        }
        _effect.emit(DashboardEffect.ScrollToBottom)
    }
}