package vn.bbdolphin.offline.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import vn.bbdolphin.offline.domain.DailyStudyGoal
import vn.bbdolphin.offline.domain.StudyHistoryItem
import java.time.LocalDate

data class DayDurationInfo(
    val date: LocalDate,
    val durationMillis: Long,
    val goalMinutes: Int,
    val achieved: Boolean
)

data class LearningReportSnapshot(
    val retries: Int = 0,
    val learnedWords: Set<String> = emptySet(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalDurationMillis: Long = 0L,
    val weekDurationMillis: Long = 0L,
    val todayDurationMillis: Long = 0L,
    val todayGoalMinutes: Int = 5,
    val last7Days: List<DayDurationInfo> = emptyList(),
    val completedCount: Int = 0,
    val attempts: Int = 0,
    val averageScore: Int = 0,
    val history: List<StudyHistoryItem> = emptyList()
)

class LearningReportStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("learning_report", Context.MODE_PRIVATE)

    private val _snapshot = MutableStateFlow(buildSnapshot())
    val snapshot: StateFlow<LearningReportSnapshot> = _snapshot.asStateFlow()

    fun refresh() {
        _snapshot.value = buildSnapshot()
    }

    fun recordScore(score: Int) {
        val attempts = prefs.getInt("attempts", 0) + 1
        val total = prefs.getLong("score_total", 0L) + score
        val retries = prefs.getInt("retries", 0) + if (score < 80) 1 else 0
        prefs.edit()
            .putInt("attempts", attempts)
            .putLong("score_total", total)
            .putInt("retries", retries)
            .apply()
        refresh()
    }

    fun recordLearnedWord(word: String) {
        val normalized = word.trim().lowercase()
        if (normalized.isEmpty()) return
        val existing = prefs.getStringSet("learned_words", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (existing.add(normalized)) {
            prefs.edit().putStringSet("learned_words", existing).apply()
            refresh()
        }
    }

    fun recordCompleted(key: String) {
        val completed = prefs.getStringSet("completed_keys", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (completed.add(key)) {
            prefs.edit().putStringSet("completed_keys", completed).apply()
            refresh()
        }
    }

    fun syncListeningGoal(date: String, goalMinutes: Int, elapsedMillis: Long) {
        val safeMinutes = DailyStudyGoal.normalize(goalMinutes)
        val previous = prefs.getLong("day_ms_$date", 0L)
        val next = maxOf(previous, maxOf(0L, elapsedMillis))
        val delta = next - previous
        prefs.edit()
            .putLong("day_ms_$date", next)
            .putInt("day_goal_$date", safeMinutes)
            .putLong("total_ms", prefs.getLong("total_ms", 0L) + delta)
            .apply()
        refresh()
    }

    fun addStudySession(title: String, path: String, durationMillis: Long) {
        if (durationMillis <= 0L) return
        val today = LocalDate.now().toString()
        val prevDay = prefs.getLong("day_ms_$today", 0L)
        prefs.edit()
            .putLong("day_ms_$today", prevDay + durationMillis)
            .putLong("total_ms", prefs.getLong("total_ms", 0L) + durationMillis)
            .apply()
        appendHistory(title, path, durationMillis)
        refresh()
    }

    fun recordListeningHistory(title: String, deltaMillis: Long) {
        if (deltaMillis <= 0L) return
        appendHistory(title, "Nghe", deltaMillis)
        refresh()
    }

    private fun appendHistory(title: String, path: String, deltaMillis: Long) {
        val raw = prefs.getString("history_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val updated = JSONArray()
        var merged = false
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (!merged && item.optString("title") == title && item.optString("path") == path) {
                item.put("time", item.optLong("time", 0L) + deltaMillis)
                item.put("at", now)
                merged = true
            }
            updated.put(item)
        }
        if (!merged) {
            updated.put(JSONObject().apply {
                put("title", title)
                put("path", path)
                put("time", deltaMillis)
                put("at", now)
            })
        }
        // Sort most recent first, keep up to 30
        val sorted = (0 until updated.length())
            .mapNotNull { updated.optJSONObject(it) }
            .sortedByDescending { it.optLong("at", 0L) }
            .take(30)
        val out = JSONArray()
        sorted.forEach { out.put(it) }
        prefs.edit().putString("history_json", out.toString()).apply()
    }

    private fun durationFor(date: LocalDate): Long =
        prefs.getLong("day_ms_$date", 0L)

    private fun goalFor(date: LocalDate): Int =
        DailyStudyGoal.normalize(prefs.getInt("day_goal_$date", 5))

    private fun achieved(date: LocalDate): Boolean =
        durationFor(date) >= goalFor(date) * 60_000L

    private fun computeStreaks(today: LocalDate): Pair<Int, Int> {
        var current = 0
        var cursor = if (achieved(today)) today else today.minusDays(1)
        while (achieved(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }
        var longest = current
        val dates = prefs.all.keys
            .filter { it.startsWith("day_ms_") }
            .mapNotNull { runCatching { LocalDate.parse(it.removePrefix("day_ms_")) }.getOrNull() }
            .sorted()
        var run = 0
        var prev: LocalDate? = null
        for (d in dates) {
            if (!achieved(d)) {
                run = 0
                prev = null
                continue
            }
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }
        return current to longest
    }

    private fun buildSnapshot(): LearningReportSnapshot {
        val today = LocalDate.now()
        val last7 = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            DayDurationInfo(
                date = d,
                durationMillis = durationFor(d),
                goalMinutes = goalFor(d),
                achieved = achieved(d)
            )
        }
        val (currentStreak, longestStreak) = computeStreaks(today)
        val attempts = prefs.getInt("attempts", 0)
        val totalScore = prefs.getLong("score_total", 0L)
        val avg = if (attempts == 0) 0 else (totalScore / attempts).toInt()
        val historyArr = runCatching {
            JSONArray(prefs.getString("history_json", "[]") ?: "[]")
        }.getOrElse { JSONArray() }
        val historyList = (0 until historyArr.length()).mapNotNull { i ->
            historyArr.optJSONObject(i)?.let {
                StudyHistoryItem(
                    title = it.optString("title"),
                    path = it.optString("path"),
                    timeMillis = it.optLong("time", 0L),
                    timestampMillis = it.optLong("at", 0L)
                )
            }
        }
        return LearningReportSnapshot(
            retries = prefs.getInt("retries", 0),
            learnedWords = prefs.getStringSet("learned_words", emptySet()) ?: emptySet(),
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalDurationMillis = prefs.getLong("total_ms", 0L),
            weekDurationMillis = last7.sumOf { it.durationMillis },
            todayDurationMillis = durationFor(today),
            todayGoalMinutes = goalFor(today),
            last7Days = last7,
            completedCount = prefs.getStringSet("completed_keys", emptySet())?.size ?: 0,
            attempts = attempts,
            averageScore = avg,
            history = historyList
        )
    }
}
