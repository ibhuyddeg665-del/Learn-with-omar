package com.example

import com.example.ui.screens.QuizScorer
import com.example.ui.viewmodel.TimerMode
import com.example.ui.viewmodel.TimerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaboortyUnitTest {

    @Test
    fun quizScorer_rewardsHigherLevelSpeedAndStreak() {
        val easySlow = QuizScorer.pointsForAnswer(level = 1, remainingSeconds = 2, streak = 1)
        val hardFastStreak = QuizScorer.pointsForAnswer(level = 3, remainingSeconds = 14, streak = 4)
        assertEquals(11, easySlow)
        assertEquals(52, hardFastStreak)
        assertTrue(hardFastStreak > easySlow)
    }

    @Test
    fun timerUiState_meltProgressComputesAccurately() {
        val start = TimerUiState(mode = TimerMode.STUDY, totalSeconds = 1000, remainingSeconds = 1000)
        val half = TimerUiState(mode = TimerMode.STUDY, totalSeconds = 1000, remainingSeconds = 500)
        val done = TimerUiState(mode = TimerMode.STUDY, totalSeconds = 1000, remainingSeconds = 0)
        assertEquals(0f, start.meltProgress, 0.001f)
        assertEquals(0.5f, half.meltProgress, 0.001f)
        assertEquals(1f, done.meltProgress, 0.001f)
    }
}
