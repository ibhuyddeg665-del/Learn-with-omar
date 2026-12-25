package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.model.AsyncUiState
import com.example.ui.components.VoiceTutorBottomSheet
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonWorkspaceScreen
import com.example.ui.screens.QuizGameScreen
import com.example.ui.screens.StudyTimerScreen
import com.example.ui.theme.SaboortyTheme
import com.example.ui.viewmodel.SaboortyViewModel
import com.example.ui.viewmodel.TimerViewModel

enum class AppTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    BOARD("board", "السبورة", Icons.Filled.Draw, Icons.Outlined.Draw),
    EXAM("exam", "الامتحان", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    GAME("game", "اللعبة", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    TIMER("timer", "المؤقت", Icons.Filled.AcUnit, Icons.Outlined.AcUnit),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val mainVm: SaboortyViewModel = viewModel()
            val timerVm: TimerViewModel = viewModel()
            val prefs by mainVm.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(mainVm, timerVm) {
                timerVm.onSpeakReminder = { msg -> mainVm.speakText(msg) }
            }

            SaboortyTheme(darkTheme = prefs.darkThemeEnabled) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    SaboortyAppShell(mainVm = mainVm, timerVm = timerVm)
                }
            }
        }
    }
}

@Composable
private fun SaboortyAppShell(
    mainVm: SaboortyViewModel,
    timerVm: TimerViewModel,
) {
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var boardInitialSubTab by remember { mutableIntStateOf(0) }
    var lastRequestedTopic by remember { mutableStateOf("") }
    var lastRequestedExtra by remember { mutableStateOf("") }

    val prefs by mainVm.preferences.collectAsStateWithLifecycle()
    val selectedGrade by mainVm.selectedGrade.collectAsStateWithLifecycle()
    val selectedSubject by mainVm.selectedSubject.collectAsStateWithLifecycle()
    val savedLessons by mainVm.savedLessons.collectAsStateWithLifecycle()
    val lessonState by mainVm.lessonState.collectAsStateWithLifecycle()
    val imagesState by mainVm.imagesState.collectAsStateWithLifecycle()
    val customSummaryState by mainVm.customSummaryState.collectAsStateWithLifecycle()
    val currentStepIndex by mainVm.currentStepIndex.collectAsStateWithLifecycle()
    val isBoardPlaying by mainVm.isBoardPlaying.collectAsStateWithLifecycle()
    val examState by mainVm.examState.collectAsStateWithLifecycle()
    val examAnswers by mainVm.examAnswers.collectAsStateWithLifecycle()
    val examResult by mainVm.examResult.collectAsStateWithLifecycle()
    val examAttempts by mainVm.examAttempts.collectAsStateWithLifecycle()
    val quizState by mainVm.quizQuestionsState.collectAsStateWithLifecycle()
    val topQuizScores by mainVm.topQuizScores.collectAsStateWithLifecycle()
    val voiceMessages by mainVm.voiceMessages.collectAsStateWithLifecycle()
    val voiceStreaming by mainVm.voiceStreamingReply.collectAsStateWithLifecycle()
    val isVoiceThinking by mainVm.isVoiceThinking.collectAsStateWithLifecycle()
    val voiceSheetVisible by mainVm.voiceSheetVisible.collectAsStateWithLifecycle()
    val voiceErrorBanner by mainVm.voiceErrorBanner.collectAsStateWithLifecycle()

    val isSpeaking by mainVm.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val isListening by mainVm.voiceManager.isListening.collectAsStateWithLifecycle()
    val partialTranscript by mainVm.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val managerVoiceError by mainVm.voiceManager.voiceError.collectAsStateWithLifecycle()
    val dialectLabel by mainVm.voiceManager.activeDialectLabel.collectAsStateWithLifecycle()

    val timerUiState by timerVm.uiState.collectAsStateWithLifecycle()
    val recentStudySessions by timerVm.recentSessions.collectAsStateWithLifecycle()

    val activeTopic = (lessonState as? AsyncUiState.Success)?.data?.topic

    // Allow system Back button on secondary tabs to return cleanly to Home
    if (activeTab != AppTab.HOME) {
        BackHandler { activeTab = AppTab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        AppTab.HOME -> HomeScreen(
                            selectedGrade = selectedGrade,
                            selectedSubject = selectedSubject,
                            savedLessons = savedLessons,
                            darkThemeEnabled = prefs.darkThemeEnabled,
                            onToggleDarkTheme = mainVm::toggleDarkTheme,
                            onSelectGrade = mainVm::selectGrade,
                            onSelectSubject = mainVm::selectSubject,
                            onStartLesson = { topic, extra ->
                                lastRequestedTopic = topic
                                lastRequestedExtra = extra
                                boardInitialSubTab = 0
                                mainVm.startLesson(topic, extra) {
                                    activeTab = AppTab.BOARD
                                }
                            },
                            onQuickSummary = { text ->
                                boardInitialSubTab = 3
                                mainVm.summarizeCustomText(text)
                                activeTab = AppTab.BOARD
                            },
                            onAskByVoice = { mainVm.setVoiceSheetVisible(true) },
                            onOpenSavedLesson = { entity ->
                                boardInitialSubTab = 0
                                mainVm.openSavedLesson(entity) { activeTab = AppTab.BOARD }
                            },
                            onDeleteLesson = mainVm::deleteSavedLesson,
                            onOpenTimer = { activeTab = AppTab.TIMER },
                        )

                        AppTab.BOARD -> LessonWorkspaceScreen(
                            lessonState = lessonState,
                            imagesState = imagesState,
                            customSummaryState = customSummaryState,
                            currentStepIndex = currentStepIndex,
                            isBoardPlaying = isBoardPlaying,
                            isMuted = prefs.isMuted,
                            speechRate = prefs.speechRate,
                            dialectLabel = dialectLabel,
                            initialSubTab = boardInitialSubTab,
                            onPlay = { mainVm.playCurrentStep(autoAdvance = true) },
                            onPause = mainVm::pauseBoard,
                            onReplay = mainVm::replayBoard,
                            onGoToStep = { idx -> mainVm.goToStep(idx, speakAfter = false) },
                            onSpeakText = mainVm::speakText,
                            onToggleMute = mainVm::toggleMute,
                            onInterruptVoice = mainVm::interruptAndAskVoice,
                            onSummarizeText = mainVm::summarizeCustomText,
                            onGoHome = { activeTab = AppTab.HOME },
                            onStartExamFromLesson = {
                                mainVm.generateExam(activeTopic)
                                activeTab = AppTab.EXAM
                            },
                            onStartGameFromLesson = {
                                mainVm.generateQuizGame(activeTopic)
                                activeTab = AppTab.GAME
                            },
                            onRetryLesson = {
                                if (lastRequestedTopic.isNotBlank()) {
                                    mainVm.startLesson(lastRequestedTopic, lastRequestedExtra)
                                }
                            },
                        )

                        AppTab.EXAM -> ExamScreen(
                            activeLessonTopic = activeTopic,
                            examState = examState,
                            examAnswers = examAnswers,
                            examResultState = examResult,
                            recentAttempts = examAttempts,
                            onGenerateExam = mainVm::generateExam,
                            onUpdateAnswer = mainVm::updateExamAnswer,
                            onGradeExam = mainVm::gradeCurrentExam,
                            onSpeakText = mainVm::speakText,
                        )

                        AppTab.GAME -> QuizGameScreen(
                            activeLessonTopic = activeTopic,
                            quizState = quizState,
                            topScores = topQuizScores,
                            onGenerateQuiz = mainVm::generateQuizGame,
                            onSaveScore = mainVm::saveQuizScore,
                            onSpeakText = mainVm::speakText,
                        )

                        AppTab.TIMER -> StudyTimerScreen(
                            uiState = timerUiState,
                            recentSessions = recentStudySessions,
                            onSelectPreset = timerVm::selectPresetMinutes,
                            onToggleStartPause = timerVm::toggleStartPause,
                            onReset = timerVm::reset,
                            onDismissBreakDialog = timerVm::dismissBreakDialog,
                            onStartBreakNow = { timerVm.startBreakNow(5) },
                        )
                    }
                }
            }
        }
    }

    if (voiceSheetVisible) {
        VoiceTutorBottomSheet(
            messages = voiceMessages,
            streamingReply = voiceStreaming,
            isThinking = isVoiceThinking,
            isSpeaking = isSpeaking,
            isListening = isListening,
            partialTranscript = partialTranscript,
            voiceError = voiceErrorBanner ?: managerVoiceError,
            dialectLabel = dialectLabel,
            preferEgyptian = prefs.preferEgyptianDialect,
            isMuted = prefs.isMuted,
            speechRate = prefs.speechRate,
            onToggleMute = mainVm::toggleMute,
            onSelectRate = mainVm::setSpeechRate,
            onToggleDialect = mainVm::toggleEgyptianDialect,
            onStartInterruptListen = mainVm::interruptAndAskVoice,
            onStopListening = { mainVm.voiceManager.stopListening() },
            onStopSpeaking = { mainVm.voiceManager.stopSpeaking() },
            onSendTextQuestion = mainVm::askTutorQuestion,
            onDismiss = { mainVm.setVoiceSheetVisible(false) },
        )
    }
}
