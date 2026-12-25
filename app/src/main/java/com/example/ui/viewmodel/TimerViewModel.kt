package com.example.ui.viewmodel

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.SaboortyDatabase
import com.example.data.local.StudySessionEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimerMode(val labelAr: String, val defaultMinutes: Int) {
    STUDY("مذاكرة", 25),
    BREAK("راحة", 5),
}

data class TimerUiState(
    val mode: TimerMode = TimerMode.STUDY,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val showBreakDialog: Boolean = false,
) {
    /** 0f = solid fresh ice cube, 1f = fully melted puddle. */
    val meltProgress: Float
        get() = if (totalSeconds <= 0) 1f
        else (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = SaboortyDatabase.getInstance(application).dao()

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    val recentSessions: StateFlow<List<StudySessionEntity>> = dao.observeStudySessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var tickerJob: Job? = null
    var onSpeakReminder: ((String) -> Unit)? = null

    init {
        ensureNotificationChannel()
    }

    fun selectPresetMinutes(minutes: Int, mode: TimerMode = TimerMode.STUDY) {
        tickerJob?.cancel()
        val secs = (minutes.coerceIn(1, 120)) * 60
        _uiState.value = TimerUiState(
            mode = mode,
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false,
            showBreakDialog = false,
        )
    }

    fun toggleStartPause() {
        val current = _uiState.value
        if (current.isRunning) {
            pause()
        } else {
            start()
        }
    }

    private fun start() {
        if (_uiState.value.remainingSeconds <= 0) {
            reset()
        }
        _uiState.value = _uiState.value.copy(isRunning = true, showBreakDialog = false)
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (_uiState.value.isRunning && _uiState.value.remainingSeconds > 0) {
                delay(1000L)
                val next = (_uiState.value.remainingSeconds - 1).coerceAtLeast(0)
                _uiState.value = _uiState.value.copy(remainingSeconds = next)
                if (next == 0) {
                    onTimerFinished()
                }
            }
        }
    }

    fun pause() {
        tickerJob?.cancel()
        _uiState.value = _uiState.value.copy(isRunning = false)
    }

    fun reset() {
        tickerJob?.cancel()
        val total = _uiState.value.totalSeconds
        _uiState.value = _uiState.value.copy(
            remainingSeconds = total,
            isRunning = false,
            showBreakDialog = false,
        )
    }

    fun dismissBreakDialog() {
        _uiState.value = _uiState.value.copy(showBreakDialog = false)
    }

    fun startBreakNow(minutes: Int = 5) {
        selectPresetMinutes(minutes, TimerMode.BREAK)
        start()
    }

    private fun onTimerFinished() {
        val finishedState = _uiState.value
        _uiState.value = finishedState.copy(isRunning = false, showBreakDialog = true)
        triggerVibration()

        if (finishedState.mode == TimerMode.STUDY) {
            val mins = (finishedState.totalSeconds / 60).coerceAtLeast(1)
            viewModelScope.launch {
                dao.insertStudySession(StudySessionEntity(durationMinutes = mins))
            }
            sendNotification(
                getApplication<Application>().getString(R.string.timer_break_title),
                getApplication<Application>().getString(R.string.timer_break_body),
            )
            onSpeakReminder?.invoke("يا بطل! مكعب الثلج ساح خالص، خدلك راحة خمس دقايق واشرب ميه.")
        } else {
            sendNotification(
                getApplication<Application>().getString(R.string.timer_study_done_title),
                getApplication<Application>().getString(R.string.timer_study_done_body),
            )
            onSpeakReminder?.invoke("خلصت الراحة! يلا نرجع نكمل مذاكرة بنفس حلوة.")
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ctx = getApplication<Application>()
            val channel = NotificationChannel(
                CHANNEL_ID,
                ctx.getString(R.string.timer_break_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            )
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun sendNotification(title: String, body: String) {
        try {
            val ctx = getApplication<Application>()
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            nm.notify(NOTIF_ID, notification)
        } catch (_: SecurityException) {
            // Permission not granted; in-app dialog + vibration still alert the user
        }
    }

    private fun triggerVibration() {
        val ctx = getApplication<Application>()
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 350), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(400)
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val CHANNEL_ID = "saboorty_break_alerts"
        private const val NOTIF_ID = 4401
    }
}
