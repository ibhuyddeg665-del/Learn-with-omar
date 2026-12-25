package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.StudySessionEntity
import com.example.ui.components.MeltingIceCubeView
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.GlacialIceDeep
import com.example.ui.viewmodel.TimerMode
import com.example.ui.viewmodel.TimerUiState

@Composable
fun StudyTimerScreen(
    uiState: TimerUiState,
    recentSessions: List<StudySessionEntity>,
    onSelectPreset: (Int, TimerMode) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onDismissBreakDialog: () -> Unit,
    onStartBreakNow: () -> Unit,
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onToggleStartPause()
    }

    val mins = uiState.remainingSeconds / 60
    val secs = uiState.remainingSeconds % 60
    val formatted = "%02d:%02d".format(mins, secs)

    val totalStudyMinutes = recentSessions.sumOf { it.durationMinutes }

    if (uiState.showBreakDialog) {
        AlertDialog(
            onDismissRequest = onDismissBreakDialog,
            icon = {
                Icon(
                    imageVector = if (uiState.mode == TimerMode.STUDY) Icons.Filled.Coffee else Icons.Filled.AcUnit,
                    contentDescription = null,
                    tint = ChalkAmber,
                )
            },
            title = {
                Text(if (uiState.mode == TimerMode.STUDY) "وقت الراحة يا بطل!" else "انتهت الراحة!")
            },
            text = {
                Text(
                    if (uiState.mode == TimerMode.STUDY)
                        "مكعب الثلج ساح تماماً — خُد استراحة 5 دقايق واشرب ميه وريّح عينك."
                    else
                        "جاهز تبدأ جلسة تركيز جديدة مع سبورتي؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (uiState.mode == TimerMode.STUDY) onStartBreakNow()
                        else onSelectPreset(25, TimerMode.STUDY)
                    }
                ) {
                    Text(if (uiState.mode == TimerMode.STUDY) "ابدأ راحة 5 دقايق" else "ابدأ مذاكرة 25 د")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBreakDialog) { Text("لاحقاً") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("مؤقت مكعب الثلج", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "ركز في مذاكرتك بينما يسيح المكعب تدريجياً — وهننبهك وقت الراحة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Study / Break mode chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = uiState.mode == TimerMode.STUDY,
                    onClick = { onSelectPreset(25, TimerMode.STUDY) },
                    leadingIcon = { Icon(Icons.Filled.AcUnit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("مذاكرة") },
                )
                FilterChip(
                    selected = uiState.mode == TimerMode.BREAK,
                    onClick = { onSelectPreset(5, TimerMode.BREAK) },
                    leadingIcon = { Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("راحة") },
                )
            }
        }

        // Melting Ice Cube custom Canvas animation
        item {
            MeltingIceCubeView(
                meltProgress = uiState.meltProgress,
                remainingFormatted = formatted,
                mode = uiState.mode,
                isRunning = uiState.isRunning,
            )
        }

        // Preset minutes
        item {
            val presets = if (uiState.mode == TimerMode.STUDY) listOf(15, 25, 45, 60) else listOf(5, 10, 15)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { m ->
                    FilterChip(
                        selected = uiState.totalSeconds == m * 60,
                        onClick = { onSelectPreset(m, uiState.mode) },
                        label = { Text("$m د") },
                        modifier = Modifier.testTag("timer_preset_$m"),
                    )
                }
            }
        }

        // Primary controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        if (!uiState.isRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onToggleStartPause()
                            else notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleStartPause()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.mode == TimerMode.BREAK) ChalkAmber else DeepTeal
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("timer_start_pause_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (uiState.isRunning) "إيقاف مؤقت" else "ابدأ التركيز")
                }

                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("timer_reset_button"),
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = "تجميد وإعادة")
                    Spacer(Modifier.width(6.dp))
                    Text("إعادة")
                }
            }
        }

        // Study stats card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatColumn(value = "${recentSessions.size}", label = "جلسة مكتملة")
                    StatColumn(value = "$totalStudyMinutes د", label = "إجمالي المذاكرة")
                }
            }
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = GlacialIceDeep,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
