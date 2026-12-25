package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ArabicVoiceManager
import com.example.data.ai.LessonJsonParser
import com.example.data.ai.SaboortyAiRepository
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.QuizScoreEntity
import com.example.data.local.SaboortyDatabase
import com.example.data.local.SavedLessonEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AsyncUiState
import com.example.data.model.ExamBundle
import com.example.data.model.ExamQuestionFeedback
import com.example.data.model.ExamQuestionType
import com.example.data.model.ExamResultSummary
import com.example.data.model.GradeLevel
import com.example.data.model.LessonSummary
import com.example.data.model.LicensedImage
import com.example.data.model.QuizQuestion
import com.example.data.model.SaboortyLesson
import com.example.data.model.Subject
import com.example.data.model.VoiceMessage
import com.example.data.remote.WikimediaCommonsClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SaboortyViewModel"

class SaboortyViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SaboortyDatabase.getInstance(application)
    private val dao = db.dao()
    private val prefsManager = PreferencesManager(application)
    private val aiRepo = SaboortyAiRepository()
    private val wikimediaClient = WikimediaCommonsClient()
    val voiceManager = ArabicVoiceManager(application)

    val preferences: StateFlow<UserPreferences> = prefsManager.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val savedLessons: StateFlow<List<SavedLessonEntity>> = dao.observeLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptEntity>> = dao.observeExamAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topQuizScores: StateFlow<List<QuizScoreEntity>> = dao.observeTopQuizScores()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGrade = MutableStateFlow(GradeLevel.PREPARATORY)
    val selectedGrade: StateFlow<GradeLevel> = _selectedGrade.asStateFlow()

    private val _selectedSubject = MutableStateFlow(Subject.MATH)
    val selectedSubject: StateFlow<Subject> = _selectedSubject.asStateFlow()

    // Active lesson state
    private val _lessonState = MutableStateFlow<AsyncUiState<SaboortyLesson>>(AsyncUiState.Idle)
    val lessonState: StateFlow<AsyncUiState<SaboortyLesson>> = _lessonState.asStateFlow()

    private val _currentStepIndex = MutableStateFlow(0)
    val currentStepIndex: StateFlow<Int> = _currentStepIndex.asStateFlow()

    private val _isBoardPlaying = MutableStateFlow(false)
    val isBoardPlaying: StateFlow<Boolean> = _isBoardPlaying.asStateFlow()

    // Licensed images state
    private val _imagesState = MutableStateFlow<AsyncUiState<List<LicensedImage>>>(AsyncUiState.Idle)
    val imagesState: StateFlow<AsyncUiState<List<LicensedImage>>> = _imagesState.asStateFlow()

    // Quick standalone summary state
    private val _customSummaryState = MutableStateFlow<AsyncUiState<LessonSummary>>(AsyncUiState.Idle)
    val customSummaryState: StateFlow<AsyncUiState<LessonSummary>> = _customSummaryState.asStateFlow()

    // Exam state
    private val _examState = MutableStateFlow<AsyncUiState<ExamBundle>>(AsyncUiState.Idle)
    val examState: StateFlow<AsyncUiState<ExamBundle>> = _examState.asStateFlow()

    private val _examAnswers = MutableStateFlow<Map<Int, String>>(emptyMap())
    val examAnswers: StateFlow<Map<Int, String>> = _examAnswers.asStateFlow()

    private val _examResult = MutableStateFlow<AsyncUiState<ExamResultSummary>>(AsyncUiState.Idle)
    val examResult: StateFlow<AsyncUiState<ExamResultSummary>> = _examResult.asStateFlow()

    // Quiz game state
    private val _quizQuestionsState = MutableStateFlow<AsyncUiState<List<QuizQuestion>>>(AsyncUiState.Idle)
    val quizQuestionsState: StateFlow<AsyncUiState<List<QuizQuestion>>> = _quizQuestionsState.asStateFlow()

    // Voice conversation state
    private val _voiceMessages = MutableStateFlow<List<VoiceMessage>>(emptyList())
    val voiceMessages: StateFlow<List<VoiceMessage>> = _voiceMessages.asStateFlow()

    private val _voiceStreamingReply = MutableStateFlow("")
    val voiceStreamingReply: StateFlow<String> = _voiceStreamingReply.asStateFlow()

    private val _isVoiceThinking = MutableStateFlow(false)
    val isVoiceThinking: StateFlow<Boolean> = _isVoiceThinking.asStateFlow()

    private val _voiceSheetVisible = MutableStateFlow(false)
    val voiceSheetVisible: StateFlow<Boolean> = _voiceSheetVisible.asStateFlow()

    private val _voiceErrorBanner = MutableStateFlow<String?>(null)
    val voiceErrorBanner: StateFlow<String?> = _voiceErrorBanner.asStateFlow()

    private var nextMessageId = 1L

    init {
        viewModelScope.launch {
            preferences.collect { p ->
                voiceManager.updateSettings(p.speechRate, p.isMuted, p.preferEgyptianDialect)
                _selectedGrade.value = p.defaultGrade
            }
        }
    }

    fun selectGrade(grade: GradeLevel) {
        _selectedGrade.value = grade
        viewModelScope.launch { prefsManager.setDefaultGrade(grade) }
    }

    fun selectSubject(subject: Subject) {
        _selectedSubject.value = subject
    }

    fun toggleMute() {
        val next = !preferences.value.isMuted
        viewModelScope.launch { prefsManager.setMuted(next) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { prefsManager.setSpeechRate(rate) }
    }

    fun toggleEgyptianDialect() {
        val next = !preferences.value.preferEgyptianDialect
        viewModelScope.launch { prefsManager.setPreferEgyptianDialect(next) }
    }

    fun toggleDarkTheme() {
        val next = !preferences.value.darkThemeEnabled
        viewModelScope.launch { prefsManager.setDarkTheme(next) }
    }

    fun setVoiceSheetVisible(visible: Boolean) {
        _voiceSheetVisible.value = visible
    }

    fun startLesson(topic: String, extraText: String = "", onReady: () -> Unit = {}) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        voiceManager.stopSpeaking()
        _isBoardPlaying.value = false
        _currentStepIndex.value = 0
        _lessonState.value = AsyncUiState.Loading
        _imagesState.value = AsyncUiState.Loading
        _examResult.value = AsyncUiState.Idle
        _examAnswers.value = emptyMap()
        onReady()

        viewModelScope.launch {
            try {
                val grade = _selectedGrade.value
                val subject = _selectedSubject.value
                val lesson = aiRepo.generateLesson(
                    topic = cleanTopic,
                    grade = grade,
                    subject = subject,
                    egyptianDialect = preferences.value.preferEgyptianDialect,
                    extraText = extraText,
                )
                val serialized = LessonJsonParser.serializeLesson(lesson)
                val rowId = dao.insertLesson(
                    SavedLessonEntity(
                        topic = lesson.topic,
                        gradeName = grade.name,
                        subjectName = subject.name,
                        lessonJson = serialized,
                    )
                )
                val savedLesson = lesson.copy(id = rowId)
                _lessonState.value = AsyncUiState.Success(savedLesson)
                _currentStepIndex.value = 0
                loadWikimediaImages(savedLesson.imageSearchQueries)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lesson generation timed out", e)
                _lessonState.value = AsyncUiState.Error("انتهت مهلة الشرح، جرب تاني بعد لحظات.")
                _imagesState.value = AsyncUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson generation failed", e)
                _lessonState.value = AsyncUiState.Error(e.localizedMessage ?: "تعذر تحضير الدرس، تأكد من الاتصال بالإنترنت.")
                _imagesState.value = AsyncUiState.Idle
            }
        }
    }

    fun openSavedLesson(entity: SavedLessonEntity, onReady: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val grade = GradeLevel.entries.firstOrNull { it.name == entity.gradeName } ?: GradeLevel.PREPARATORY
                val subject = Subject.entries.firstOrNull { it.name == entity.subjectName } ?: Subject.MATH
                val lesson = LessonJsonParser.parseLesson(entity.lessonJson, entity.topic, grade, subject)
                    .copy(id = entity.id, createdAt = entity.createdAt)
                _selectedGrade.value = grade
                _selectedSubject.value = subject
                _lessonState.value = AsyncUiState.Success(lesson)
                _currentStepIndex.value = 0
                _isBoardPlaying.value = false
                loadWikimediaImages(lesson.imageSearchQueries)
                onReady()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open saved lesson", e)
            }
        }
    }

    fun deleteSavedLesson(id: Long) {
        viewModelScope.launch { dao.deleteLesson(id) }
    }

    private fun loadWikimediaImages(queries: List<String>) {
        viewModelScope.launch {
            _imagesState.value = AsyncUiState.Loading
            try {
                val images = wikimediaClient.searchImages(queries)
                _imagesState.value = AsyncUiState.Success(images)
            } catch (e: Exception) {
                Log.w(TAG, "Image fetch error", e)
                _imagesState.value = AsyncUiState.Error("تعذر جلب الصور الموثقة حالياً.")
            }
        }
    }

    fun playCurrentStep(autoAdvance: Boolean = true) {
        val lesson = (_lessonState.value as? AsyncUiState.Success)?.data ?: return
        val idx = _currentStepIndex.value.coerceIn(0, lesson.steps.lastIndex)
        val step = lesson.steps[idx]
        _isBoardPlaying.value = true
        voiceManager.speak(step.narration) {
            if (autoAdvance && _isBoardPlaying.value && idx < lesson.steps.lastIndex) {
                _currentStepIndex.value = idx + 1
                playCurrentStep(autoAdvance = true)
            } else {
                _isBoardPlaying.value = false
            }
        }
    }

    fun pauseBoard() {
        _isBoardPlaying.value = false
        voiceManager.stopSpeaking()
    }

    fun replayBoard() {
        _currentStepIndex.value = 0
        playCurrentStep(autoAdvance = true)
    }

    fun goToStep(index: Int, speakAfter: Boolean = false) {
        val lesson = (_lessonState.value as? AsyncUiState.Success)?.data ?: return
        val clamped = index.coerceIn(0, lesson.steps.lastIndex)
        voiceManager.stopSpeaking()
        _currentStepIndex.value = clamped
        if (speakAfter) {
            playCurrentStep(autoAdvance = false)
        } else {
            _isBoardPlaying.value = false
        }
    }

    fun speakText(text: String) {
        _isBoardPlaying.value = false
        voiceManager.speak(text)
    }

    fun summarizeCustomText(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        _customSummaryState.value = AsyncUiState.Loading
        viewModelScope.launch {
            try {
                val summary = aiRepo.summarizeText(clean, _selectedGrade.value, preferences.value.preferEgyptianDialect)
                _customSummaryState.value = AsyncUiState.Success(summary)
            } catch (e: TimeoutCancellationException) {
                _customSummaryState.value = AsyncUiState.Error("انتهت مهلة التلخيص، جرب تاني.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summary failed", e)
                _customSummaryState.value = AsyncUiState.Error(e.localizedMessage ?: "تعذر تلخيص النص.")
            }
        }
    }

    fun generateExam(topicOverride: String? = null) {
        val activeLesson = (_lessonState.value as? AsyncUiState.Success)?.data
        val topic = topicOverride?.trim().takeUnless { it.isNullOrBlank() }
            ?: activeLesson?.topic
            ?: return
        val contextText = activeLesson?.summary?.keyPoints?.joinToString("\n").orEmpty()

        _examState.value = AsyncUiState.Loading
        _examResult.value = AsyncUiState.Idle
        _examAnswers.value = emptyMap()

        viewModelScope.launch {
            try {
                val exam = aiRepo.generateExam(topic, _selectedGrade.value, _selectedSubject.value, contextText)
                _examState.value = AsyncUiState.Success(exam)
            } catch (e: TimeoutCancellationException) {
                _examState.value = AsyncUiState.Error("انتهت مهلة تجهيز الامتحان، حاول تاني.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exam generation failed", e)
                _examState.value = AsyncUiState.Error(e.localizedMessage ?: "تعذر إنشاء الامتحان.")
            }
        }
    }

    fun updateExamAnswer(questionId: Int, answer: String) {
        _examAnswers.value = _examAnswers.value + (questionId to answer)
    }

    fun gradeCurrentExam() {
        val exam = (_examState.value as? AsyncUiState.Success)?.data ?: return
        val answers = _examAnswers.value
        _examResult.value = AsyncUiState.Loading

        viewModelScope.launch {
            try {
                val feedbackMap = mutableMapOf<Int, ExamQuestionFeedback>()
                exam.questions.filter { it.type != ExamQuestionType.ESSAY }.forEach { q ->
                    val userAns = answers[q.id].orEmpty().trim()
                    val isRight = userAns.equals(q.correctAnswer.trim(), ignoreCase = true)
                    feedbackMap[q.id] = ExamQuestionFeedback(
                        questionId = q.id,
                        isCorrect = isRight,
                        earnedPoints = if (isRight) q.points else 0,
                        maxPoints = q.points,
                        feedback = if (isRight) "إجابة صحيحة! أحسنت." else "الإجابة الصحيحة: ${q.correctAnswer}. ${q.explanation}",
                    )
                }

                val essayFeedback = aiRepo.gradeEssayAnswers(
                    exam.questions,
                    answers,
                    preferences.value.preferEgyptianDialect,
                )
                feedbackMap.putAll(essayFeedback)

                val totalScore = feedbackMap.values.sumOf { it.earnedPoints }
                val maxScore = exam.questions.sumOf { it.points }
                dao.insertExamAttempt(ExamAttemptEntity(topic = exam.topic, score = totalScore, maxScore = maxScore))
                _examResult.value = AsyncUiState.Success(
                    ExamResultSummary(totalScore = totalScore, maxScore = maxScore, feedbackById = feedbackMap)
                )
            } catch (e: TimeoutCancellationException) {
                _examResult.value = AsyncUiState.Error("انتهت مهلة تصحيح السؤال المقالي، جرب تاني.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Grading failed", e)
                _examResult.value = AsyncUiState.Error(e.localizedMessage ?: "تعذر تصحيح الامتحان.")
            }
        }
    }

    fun generateQuizGame(topicOverride: String? = null) {
        val activeLesson = (_lessonState.value as? AsyncUiState.Success)?.data
        val topic = topicOverride?.trim().takeUnless { it.isNullOrBlank() }
            ?: activeLesson?.topic
            ?: return
        val contextText = activeLesson?.summary?.keyPoints?.joinToString("\n").orEmpty()

        _quizQuestionsState.value = AsyncUiState.Loading
        viewModelScope.launch {
            try {
                val questions = aiRepo.generateQuizGame(topic, _selectedGrade.value, _selectedSubject.value, contextText)
                if (questions.isEmpty()) {
                    _quizQuestionsState.value = AsyncUiState.Error("لم يتم توليد أسئلة كافية للعبة.")
                } else {
                    _quizQuestionsState.value = AsyncUiState.Success(questions)
                }
            } catch (e: TimeoutCancellationException) {
                _quizQuestionsState.value = AsyncUiState.Error("انتهت مهلة تجهيز اللعبة، جرب تاني.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz game generation failed", e)
                _quizQuestionsState.value = AsyncUiState.Error(e.localizedMessage ?: "تعذر تجهيز اللعبة.")
            }
        }
    }

    fun saveQuizScore(topic: String, score: Int, levelReached: Int) {
        if (score <= 0) return
        viewModelScope.launch {
            dao.insertQuizScore(QuizScoreEntity(topic = topic, score = score, levelReached = levelReached))
        }
    }

    fun interruptAndAskVoice() {
        pauseBoard()
        _voiceSheetVisible.value = true
        _voiceErrorBanner.value = null
        voiceManager.startListening { spokenText ->
            askTutorQuestion(spokenText)
        }
    }

    fun askTutorQuestion(question: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        pauseBoard()
        _voiceErrorBanner.value = null
        val userMsg = VoiceMessage(id = nextMessageId++, isUser = true, text = clean)
        val historySnapshot = _voiceMessages.value
        _voiceMessages.value = historySnapshot + userMsg
        _voiceStreamingReply.value = ""
        _isVoiceThinking.value = true

        val activeLesson = (_lessonState.value as? AsyncUiState.Success)?.data
        val lessonContext = activeLesson?.let {
            "الدرس: ${it.topic} (${it.subject.labelAr}). الملخص: ${it.summary.headline}. " +
                it.summary.keyPoints.joinToString("؛ ")
        }.orEmpty()

        viewModelScope.launch {
            try {
                val reply = aiRepo.askVoiceTutorStream(
                    question = clean,
                    lessonContext = lessonContext,
                    history = historySnapshot,
                    egyptianDialect = preferences.value.preferEgyptianDialect,
                ) { partial ->
                    _voiceStreamingReply.value = partial
                }
                _isVoiceThinking.value = false
                _voiceStreamingReply.value = ""
                if (reply.isNotBlank()) {
                    _voiceMessages.value = _voiceMessages.value + VoiceMessage(
                        id = nextMessageId++,
                        isUser = false,
                        text = reply,
                    )
                    voiceManager.speak(reply)
                }
            } catch (e: TimeoutCancellationException) {
                _isVoiceThinking.value = false
                _voiceStreamingReply.value = ""
                _voiceErrorBanner.value = "المدرس اتأخر في الرد، جرب تسأل تاني."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isVoiceThinking.value = false
                _voiceStreamingReply.value = ""
                Log.e(TAG, "Voice tutor failed", e)
                _voiceErrorBanner.value = e.localizedMessage ?: "تعذر الرد حالياً."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
