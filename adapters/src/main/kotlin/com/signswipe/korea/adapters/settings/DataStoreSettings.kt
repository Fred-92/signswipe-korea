package com.signswipe.korea.adapters.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.signswipe.korea.application.SettingsPort
import com.signswipe.korea.domain.LocaleTag
import com.signswipe.korea.domain.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore("settings")

@Singleton
class DataStoreSettings @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SettingsPort {
    override val settings: Flow<UserSettings> = context.settingsDataStore.data.map { values ->
        UserSettings(
            locale = LocaleTag(values[LOCALE] ?: "en"),
            slowPronunciation = values[SLOW] ?: false,
            haptics = values[HAPTICS] ?: true,
            reduceMotion = values[REDUCE_MOTION] ?: false,
            adaptiveQuiz = values[ADAPTIVE] ?: true,
            onboardingCompleted = values[ONBOARDING] ?: false,
        )
    }

    override suspend fun update(settings: UserSettings) {
        context.settingsDataStore.edit { values ->
            values[LOCALE] = settings.locale.value
            values[SLOW] = settings.slowPronunciation
            values[HAPTICS] = settings.haptics
            values[REDUCE_MOTION] = settings.reduceMotion
            values[ADAPTIVE] = settings.adaptiveQuiz
            values[ONBOARDING] = settings.onboardingCompleted
        }
    }

    override suspend fun reset() { context.settingsDataStore.edit { it.clear() } }

    private companion object {
        val LOCALE = stringPreferencesKey("locale")
        val SLOW = booleanPreferencesKey("slow_pronunciation")
        val HAPTICS = booleanPreferencesKey("haptics")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ADAPTIVE = booleanPreferencesKey("adaptive_quiz")
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
    }
}
