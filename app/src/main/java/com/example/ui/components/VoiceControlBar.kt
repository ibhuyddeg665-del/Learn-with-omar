package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.VoiceMessage
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ErrorCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTutorBottomSheet(
    messages: List<VoiceMessage>,
    streamingReply: String,
    isThinking: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    partialTranscript: String,
    voiceError: String?,
    dialectLabel: String,
    preferEgyptian: Boolean,
    isMuted: Boolean,
    speechRate: Float,
    onToggleMute: () -> Unit,
    onSelectRate: (Float) -> Unit,
    onToggleDialect: () -> Unit,
    onStartInterruptListen: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendTextQuestion: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var textDraft by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartInterruptListen()
        } else {
            permissionDeniedNote = true
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "scale",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = DeepTeal)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "المحادثة الصوتية مع سبورتي",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                AssistChip(
                    onClick = onToggleDialect,
                    label = { Text(if (preferEgyptian) dialectLabel else "فصحى") },
                    modifier = Modifier.testTag("toggle_dialect_chip"),
                )
            }

            // Mute + speed controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("voice_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                        tint = if (isMuted) ErrorCoral else DeepTeal,
                    )
                }
                listOf(0.75f to "0.75x", 1.0f to "1x", 1.25f to "1.25x", 1.5f to "1.5x").forEach { (rate, label) ->
                    FilterChip(
                        selected = kotlin.math.abs(speechRate - rate) < 0.05f,
                        onClick = { onSelectRate(rate) },
                        label = { Text(label) },
                    )
                }
            }

            if (isThinking) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
            }

            // Conversation list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (messages.isEmpty() && streamingReply.isBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "اضغط على الميكروفون واسألني بصوتك في أي وقت — حتى وأنا بشرح تقدر تقاطعني وأجاوبك فوراً!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(text = msg.text, isUser = msg.isUser)
                }
                if (streamingReply.isNotBlank()) {
                    item { ChatBubble(text = streamingReply, isUser = false) }
                }
            }

            if (isListening && partialTranscript.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "باسمعك: $partialTranscript",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChalkAmber,
                )
            }

            val errMsg = if (permissionDeniedNote) "محتاجين إذن الميكروفون عشان تسمعنا سؤالك." else voiceError
            if (!errMsg.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(errMsg, style = MaterialTheme.typography.bodyMedium, color = ErrorCoral)
            }

            Spacer(Modifier.height(12.dp))

            // Mic interrupt button + stop speaking button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        if (isListening) {
                            onStopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartInterruptListen()
                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    color = if (isListening) ErrorCoral else DeepTeal,
                    modifier = Modifier
                        .size(64.dp)
                        .scale(if (isListening) pulseScale else 1f)
                        .testTag("voice_mic_interrupt_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isListening) "إيقاف الاستماع" else "قاطع واسأل بصوتك",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                if (isSpeaking) {
                    Spacer(Modifier.width(16.dp))
                    AssistChip(
                        onClick = onStopSpeaking,
                        label = { Text("اسكت شوية") },
                        leadingIcon = { Icon(Icons.Filled.Stop, contentDescription = null) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Typed fallback input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    placeholder = { Text("أو اكتب سؤالك هنا...") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_text_input"),
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (textDraft.isNotBlank()) {
                            onSendTextQuestion(textDraft)
                            textDraft = ""
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ChalkAmber)
                        .testTag("voice_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال السؤال",
                        tint = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChatBubble(text: String, isUser: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End,
    ) {
        Surface(
            color = if (isUser) DeepTeal else MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 4.dp else 18.dp,
                bottomEnd = if (isUser) 18.dp else 4.dp,
            ),
            modifier = Modifier.fillMaxWidth(0.86f),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}
