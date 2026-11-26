package vn.bbdolphin.offline.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.bbdolphin.offline.domain.DailyStudyGoal
import vn.bbdolphin.offline.domain.StudyLanguage

data class LearnerSettingsState(
    val displayLanguage: String = "vi",
    val studyLanguage: StudyLanguage = StudyLanguage.EN,
    val dailyMinutes: Int = 5,
    val voicesByLanguage: Map<String, String> = emptyMap(),
    val speedId: String = "steady",
    val semanticEndpoint: String = "",
    val semanticToken: String = "",
    val aiGradingEnabled: Boolean = false
) {
    fun voiceFor(language: StudyLanguage): String = voicesByLanguage[language.tag].orEmpty()
}

class LearnerSettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("learner_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<LearnerSettingsState> = _state.asStateFlow()

    private fun readState(): LearnerSettingsState {
        val voices = StudyLanguage.entries.associate { lang ->
            lang.tag to (prefs.getString("voice_${lang.tag}", "") ?: "")
        }
        return LearnerSettingsState(
            displayLanguage = if (prefs.getString("display_language", "vi") == "en") "en" else "vi",
            studyLanguage = StudyLanguage.fromTag(prefs.getString("study_language", StudyLanguage.EN.tag)),
            dailyMinutes = DailyStudyGoal.normalize(prefs.getInt("daily_minutes", 5)),
            voicesByLanguage = voices,
            speedId = prefs.getString("speech_speed", "steady") ?: "steady",
            semanticEndpoint = prefs.getString("semantic_endpoint", "") ?: "",
            semanticToken = prefs.getString("semantic_token", "") ?: "",
            aiGradingEnabled = prefs.getBoolean("ai_grading_enabled", false)
        )
    }

    fun setDisplayLanguage(lang: String) {
        val value = if (lang == "en") "en" else "vi"
        prefs.edit().putString("display_language", value).apply()
        _state.value = readState()
    }

    fun setStudyLanguage(language: StudyLanguage) {
        prefs.edit().putString("study_language", language.tag).apply()
        _state.value = readState()
    }

    fun setDailyMinutes(minutes: Int) {
        prefs.edit().putInt("daily_minutes", DailyStudyGoal.normalize(minutes)).apply()
        _state.value = readState()
    }

    fun setVoice(language: StudyLanguage, voiceName: String) {
        prefs.edit().putString("voice_${language.tag}", voiceName).apply()
        _state.value = readState()
    }

    fun setSpeedId(speedId: String) {
        prefs.edit().putString("speech_speed", speedId).apply()
        _state.value = readState()
    }

    fun setSemanticConfig(endpoint: String, token: String, enabled: Boolean) {
        prefs.edit()
            .putString("semantic_endpoint", endpoint.trim())
            .putString("semantic_token", token.trim())
            .putBoolean("ai_grading_enabled", enabled)
            .apply()
        _state.value = readState()
    }
}
