package com.vinodsakala.firebaseagent.presentation.dashboard

import android.Manifest
import android.content.Intent
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vinodsakala.firebaseagent.core.theme.BrandHeroGradient
import com.vinodsakala.firebaseagent.core.theme.SunsetOrange
import com.vinodsakala.firebaseagent.domain.model.AiFeatureMode
import com.vinodsakala.firebaseagent.domain.model.ChatMessage
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenTravelAdvisor: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    // Image Picker for Image Analysis & Image Modification
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
            viewModel.onIntent(DashboardIntent.AttachBitmap(bitmap))
        }
    }

    // Audio File Picker for Audio Understanding
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val bytes = context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() }
            viewModel.onIntent(DashboardIntent.AttachAudio(bytes))
        }
    }

    // Native Android SpeechRecognizer for Voice-to-Text LLM Search
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    DisposableEffect(Unit) {
        onDispose { speechRecognizer.destroy() }
    }

    val startListening = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                viewModel.onIntent(DashboardIntent.VoiceStateChanged(true, "Listening..."))
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                viewModel.onIntent(DashboardIntent.VoiceStateChanged(true, partial))
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    viewModel.onIntent(DashboardIntent.VoiceResultConfirmed(spoken))
                } else {
                    viewModel.onIntent(DashboardIntent.VoiceStateChanged(false))
                }
            }
            override fun onError(error: Int) {
                viewModel.onIntent(DashboardIntent.VoiceStateChanged(false))
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                DashboardEffect.LaunchVoiceRecognizer -> {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                DashboardEffect.ScrollToBottom -> {
                    if (state.messages.isNotEmpty()) {
                        listState.animateScrollToItem(state.messages.lastIndex)
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(310.dp)
            ) {
                // Drawer Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandHeroGradient)
                        .padding(24.dp)
                ) {
                    Column {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Firebase AI Suite", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Select an AI capability or planner", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "FIREBASE GEMINI FEATURES",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                AiFeatureMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        AiFeatureMode.CHAT_STREAM -> Icons.Rounded.Forum
                        AiFeatureMode.AUDIO_UNDERSTANDING -> Icons.Rounded.GraphicEq
                        AiFeatureMode.IMAGE_ANALYSIS -> Icons.Rounded.ImageSearch
                        AiFeatureMode.IMAGE_MODIFICATION -> Icons.Rounded.AutoFixHigh
                        AiFeatureMode.VIDEO_GENERATION -> Icons.Rounded.MovieCreation
                    }
                    NavigationDrawerItem(
                        icon = { Icon(icon, contentDescription = null) },
                        label = {
                            Column {
                                Text(mode.title, style = MaterialTheme.typography.titleMedium)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        selected = state.activeMode == mode,
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            viewModel.onIntent(DashboardIntent.SelectMode(mode))
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = SunsetOrange
                        )
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = "SMART LIFESTYLE APPS",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = SunsetOrange
                )

                // New Feature: Holiday Travel Advisor in Side Menu
                NavigationDrawerItem(
                    icon = { Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = SunsetOrange) },
                    label = {
                        Column {
                            Text("Holiday Travel Advisor", style = MaterialTheme.typography.titleMedium)
                            Text("AI trip planner by dates, adults & kids", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenTravelAdvisor()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                Spacer(modifier = Modifier.weight(1f))

                NavigationDrawerItem(
                    icon = { Icon(Icons.Rounded.Logout, contentDescription = null) },
                    label = { Text("Sign Out") },
                    selected = false,
                    onClick = onSignOut,
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(state.activeMode.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Firebase AI Logic • Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunsetOrange
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open Menu")
                        }
                    },
                    actions = {
                        AssistChip(
                            onClick = onOpenTravelAdvisor,
                            label = { Text("Travel AI") },
                            leadingIcon = {
                                Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, modifier = Modifier.size(16.dp), tint = SunsetOrange)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            floatingActionButton = {
                // Pulsing Orange Voice-to-Text Search FAB
                PulsingVoiceFab(
                    isListening = state.isVoiceListening,
                    onClick = { viewModel.triggerVoiceSearch() }
                )
            },
            bottomBar = {
                ChatComposerBar(
                    state = state,
                    onTextChange = { viewModel.onIntent(DashboardIntent.UpdateInput(it)) },
                    onPickImage = { imagePickerLauncher.launch("image/*") },
                    onPickAudio = { audioPickerLauncher.launch("audio/*") },
                    onClearAttachment = {
                        viewModel.onIntent(DashboardIntent.AttachBitmap(null))
                        viewModel.onIntent(DashboardIntent.AttachAudio(null))
                    },
                    onSend = { viewModel.onIntent(DashboardIntent.SendPrompt) }
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
//                    items(state.messages, key = { it.id }) { message ->
//                        ChatBubbleCard(message = message)
//                    }
                    items(
                        items = state.messages.filterNot { !it.isUser && it.text.isBlank() && !it.isStreaming },
                        key = { it.id }
                    ) { msg ->
                        ChatBubbleCard(message = msg)
                    }
                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }

                // Live Voice Recognition Overlay Banner
                if (state.isVoiceListening) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = SunsetOrange,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = state.liveVoicePartialText.ifBlank { "Speak now to search Gemini..." },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
                // Error Banner Overlay
                state.errorBanner?.let { errorText ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorText,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.onIntent(DashboardIntent.DismissError) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PulsingVoiceFab(
    isListening: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "fabPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.18f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = SunsetOrange,
        modifier = Modifier
            .scale(pulseScale)
            .size(62.dp)
            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    ) {
        Icon(
            imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
            contentDescription = "Voice to Text LLM Search",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun ChatBubbleCard(message: ChatMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val bubbleBrush = if (message.isUser) {
        Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF2563EB)))
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 22.dp,
                topEnd = 22.dp,
                bottomStart = if (message.isUser) 22.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 22.dp
            ),
            shadowElevation = 4.dp,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(bubbleBrush)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.audioTranscriptBadge?.let { badge ->
                    Surface(
                        color = SunsetOrange,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                message.attachedBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Attached Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                if (message.isStreaming && message.text.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SunsetOrange
                        )
                        Text(
                            text = "Gemini is thinking...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                message.generatedBitmap?.let { genBmp ->
                    Image(
                        bitmap = genBmp.asImageBitmap(),
                        contentDescription = "AI Generated Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                message.generatedVideoUrl?.let { url ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, tint = SunsetOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Veo Video Ready: $url",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatComposerBar(
    state: DashboardUiState,
    onTextChange: (String) -> Unit,
    onPickImage: () -> Unit,
    onPickAudio: () -> Unit,
    onClearAttachment: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (state.selectedBitmap != null || state.recordedAudioBytes != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (state.selectedBitmap != null) Icons.Rounded.Image else Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = SunsetOrange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.selectedBitmap != null) "Image attached for Gemini" else "Audio clip attached",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearAttachment, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove")
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPickImage) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach Image", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onPickAudio) {
                    Icon(Icons.Rounded.Audiotrack, contentDescription = "Attach Audio", tint = SunsetOrange)
                }
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = onTextChange,
                    placeholder = { Text("Ask Gemini or describe media...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = onSend,
                    enabled = !state.isProcessing,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    if (state.isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }
}