package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GradeLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.saboortyDataStore by preferencesDataStore(name = "saboorty_prefs")

data class UserPreferences(
    val speechRate: Float = 1.0f,
    val isMuted: Boolean = false,
    val preferEgyptianDialect: Boolean = true,
    val defaultGrade: GradeLevel = GradeLevel.PREPARATORY,
    val darkThemeEnabled: Boolean = false,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val EGYPTIAN_DIALECT = booleanPreferencesKey("egyptian_dialect")
        val DEFAULT_GRADE = stringPreferencesKey("default_grade")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val preferences: Flow<UserPreferences> = context.saboortyDataStore.data.map { prefs ->
        val gradeName = prefs[Keys.DEFAULT_GRADE]
        val grade = GradeLevel.entries.firstOrNull { it.name == gradeName }
            ?: GradeLevel.PREPARATORY
        UserPreferences(
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.8f),
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            preferEgyptianDialect = prefs[Keys.EGYPTIAN_DIALECT] ?: true,
            defaultGrade = grade,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
        )
    }

    suspend fun setSpeechRate(rate: Float) {
        context.saboortyDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun setMuted(muted: Boolean) {
        context.saboortyDataStore.edit { it[Keys.IS_MUTED] = muted }
    }

    suspend fun setPreferEgyptianDialect(enabled: Boolean) {
        context.saboortyDataStore.edit { it[Keys.EGYPTIAN_DIALECT] = enabled }
    }

    suspend fun setDefaultGrade(grade: GradeLevel) {
        context.saboortyDataStore.edit { it[Keys.DEFAULT_GRADE] = grade.name }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.saboortyDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }
}
