package vn.bbdolphin.offline.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import vn.bbdolphin.offline.domain.PilotState
import vn.bbdolphin.offline.domain.StudyLanguage
import java.time.LocalDate

class CurriculumProgressStore(context: Context) {
    private val selectionPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("selection", Context.MODE_PRIVATE)
    private val listeningPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("listening", Context.MODE_PRIVATE)
    private val guidedPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("guided_progress", Context.MODE_PRIVATE)

    private val _completedTopics = MutableStateFlow(readCompletedTopics())
    val completedTopics: StateFlow<Set<String>> = _completedTopics.asStateFlow()

    private val _completedListening = MutableStateFlow(readCompletedListening())
    val completedListening: StateFlow<Set<String>> = _completedListening.asStateFlow()

    private val _selectedChapter = MutableStateFlow(selectionPrefs.getInt("curriculum-selected-chapter", 0))
    val selectedChapter: StateFlow<Int> = _selectedChapter.asStateFlow()

    private fun readCompletedTopics(): Set<String> =
        selectionPrefs.all.entries
            .filter { it.key.startsWith("curriculum-completed-") && it.value == true }
            .map { it.key.removePrefix("curriculum-completed-") }
            .toSet()

    private fun readCompletedListening(): Set<String> =
        listeningPrefs.all.entries
            .filter { it.key.startsWith("story-") && it.key.endsWith("-complete") && it.value == true }
            .map { it.key.removePrefix("story-").removeSuffix("-complete") }
            .toSet()

    fun setSelectedChapter(index: Int) {
        selectionPrefs.edit().putInt("curriculum-selected-chapter", index).apply()
        _selectedChapter.value = index
    }

    fun markTopicCompleted(slug: String) {
        selectionPrefs.edit().putBoolean("curriculum-completed-$slug", true).apply()
        _completedTopics.value = readCompletedTopics()
    }

    fun getGuidedPosition(slug: String): Int =
        guidedPrefs.getInt("guided_pos_$slug", 0)

    fun setGuidedPosition(slug: String, position: Int) {
        guidedPrefs.edit().putInt("guided_pos_$slug", position).apply()
    }

    fun getPilotState(lessonId: String): PilotState {
        val raw = guidedPrefs.getString("pilot_$lessonId", null) ?: return PilotState()
        return runCatching {
            val obj = JSONObject(raw)
            PilotState(
                name = obj.optString("name", "Mai").ifBlank { "Mai" },
                colour = if (obj.optString("colour") == "green") "green" else "orange",
                stage = obj.optInt("stage", -1)
            )
        }.getOrDefault(PilotState())
    }

    fun savePilotState(lessonId: String, state: PilotState) {
        val json = JSONObject().apply {
            put("name", state.name)
            put("colour", state.colour)
            put("stage", state.stage)
        }.toString()
        guidedPrefs.edit().putString("pilot_$lessonId", json).apply()
    }

    fun getListeningStage(storyId: String): Int =
        listeningPrefs.getInt("story-$storyId-stage", 0)

    fun getListeningPosition(storyId: String): Int =
        listeningPrefs.getInt("story-$storyId-position", 0)

    fun saveListeningProgress(storyId: String, stage: Int, position: Int, complete: Boolean) {
        listeningPrefs.edit()
            .putInt("story-$storyId-stage", stage)
            .putInt("story-$storyId-position", position)
            .putBoolean("story-$storyId-complete", complete)
            .apply()
        _completedListening.value = readCompletedListening()
    }

    fun getListeningGoalSnapshot(): Triple<String, Int, Long> {
        val today = LocalDate.now().toString()
        val day = listeningPrefs.getString("goal-day", today) ?: today
        val minutes = listeningPrefs.getInt("goal-minutes", 5)
        val elapsed = listeningPrefs.getLong("goal-elapsed", 0L)
        return Triple(day, minutes, elapsed)
    }

    fun saveListeningGoalSnapshot(day: String, minutes: Int, elapsed: Long) {
        listeningPrefs.edit()
            .putString("goal-day", day)
            .putInt("goal-minutes", minutes)
            .putLong("goal-elapsed", elapsed)
            .apply()
    }

    fun getSelectedBookId(language: StudyLanguage): Long =
        selectionPrefs.getLong("book_${language.tag}", -1L)

    fun getSelectedDay(language: StudyLanguage): Int =
        selectionPrefs.getInt("day_${language.tag}", 1)

    fun saveBookSelection(language: StudyLanguage, bookId: Long, day: Int) {
        selectionPrefs.edit()
            .putLong("book_${language.tag}", bookId)
            .putInt("day_${language.tag}", day)
            .apply()
    }
}
