package com.example.data.model

enum class GradeLevel(val labelAr: String) {
    PRIMARY("ابتدائي"),
    PREPARATORY("إعدادي"),
    SECONDARY("ثانوي"),
    UNIVERSITY("جامعي"),
}

enum class Subject(val labelAr: String, val iconName: String) {
    MATH("رياضيات", "calculate"),
    SCIENCE("علوم وفيزياء", "science"),
    CHEMISTRY("كيمياء", "biotech"),
    BIOLOGY("أحياء", "eco"),
    ARABIC("لغة عربية", "menu_book"),
    ENGLISH("إنجليزي", "translate"),
    HISTORY("تاريخ وجغرافيا", "public"),
    CS("برمجة وحاسب", "code"),
}

enum class DrawElementType {
    LINE, ARROW, CIRCLE, RECT, TRIANGLE, LABEL, HIGHLIGHT, AXIS;

    companion object {
        fun fromRaw(raw: String): DrawElementType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: LABEL
    }
}

enum class ExampleDifficulty(val labelAr: String, val rank: Int) {
    EASY("سهل", 1),
    MEDIUM("متوسط", 2),
    HARD("صعب", 3);

    companion object {
        fun fromRaw(raw: String): ExampleDifficulty = when {
            raw.contains("صعب") || raw.equals("HARD", true) -> HARD
            raw.contains("متوسط") || raw.equals("MEDIUM", true) -> MEDIUM
            else -> EASY
        }
    }
}

enum class ExamQuestionType(val labelAr: String) {
    MCQ("اختيار من متعدد"),
    TRUE_FALSE("صح وغلط"),
    ESSAY("سؤال مقالي");

    companion object {
        fun fromRaw(raw: String): ExamQuestionType = when {
            raw.contains("TRUE", true) || raw.contains("صح") -> TRUE_FALSE
            raw.contains("ESSAY", true) || raw.contains("مقالي") -> ESSAY
            else -> MCQ
        }
    }
}

/**
 * Normalized drawing command on the 0..1000 whiteboard coordinate grid.
 */
data class DrawElement(
    val type: DrawElementType,
    val x1: Float,
    val y1: Float,
    val x2: Float = x1,
    val y2: Float = y1,
    val text: String = "",
    val colorKey: String = "teal",
)

data class WhiteboardStep(
    val stepNumber: Int,
    val title: String,
    val boardText: String,
    val formula: String = "",
    val narration: String,
    val drawings: List<DrawElement> = emptyList(),
)

data class WorkedExample(
    val difficulty: ExampleDifficulty,
    val problem: String,
    val solutionSteps: List<String>,
    val finalAnswer: String,
)

data class LessonSummary(
    val headline: String,
    val keyPoints: List<String>,
    val keyTerms: List<String>,
    val quickTip: String,
)

data class LicensedImage(
    val title: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val author: String,
    val license: String,
    val sourceUrl: String,
    val sourceName: String = "ويكيميديا كومنز",
)

data class SaboortyLesson(
    val id: Long = 0,
    val topic: String,
    val gradeLevel: GradeLevel,
    val subject: Subject,
    val imageSearchQueries: List<String>,
    val steps: List<WhiteboardStep>,
    val examples: List<WorkedExample>,
    val summary: LessonSummary,
    val createdAt: Long = System.currentTimeMillis(),
)

data class ExamQuestion(
    val id: Int,
    val type: ExamQuestionType,
    val question: String,
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val explanation: String,
    val points: Int = 2,
)

data class ExamQuestionFeedback(
    val questionId: Int,
    val isCorrect: Boolean,
    val earnedPoints: Int,
    val maxPoints: Int,
    val feedback: String,
)

data class ExamBundle(
    val topic: String,
    val gradeLabel: String,
    val questions: List<ExamQuestion>,
)

data class ExamResultSummary(
    val totalScore: Int,
    val maxScore: Int,
    val feedbackById: Map<Int, ExamQuestionFeedback>,
)

data class QuizQuestion(
    val level: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val timeLimitSeconds: Int = 20,
)

data class VoiceMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
)

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}
