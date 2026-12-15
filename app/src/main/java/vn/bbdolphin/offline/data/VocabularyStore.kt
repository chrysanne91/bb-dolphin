package vn.bbdolphin.offline.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.LearningHelpers
import vn.bbdolphin.offline.domain.ListeningStory
import vn.bbdolphin.offline.domain.ReadingEntry
import vn.bbdolphin.offline.domain.SrsReviewRating
import vn.bbdolphin.offline.domain.VocabCard
import java.util.Locale

class VocabularyStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("vocab_srs", Context.MODE_PRIVATE)

    private val _cards = MutableStateFlow(loadCards())
    val cards: StateFlow<List<VocabCard>> = _cards.asStateFlow()

    fun seedFromCurriculumIfEmpty(
        stories: List<ListeningStory>,
        readingEntries: List<ReadingEntry>,
        chapters: List<CurriculumChapter>
    ) {
        if (_cards.value.isNotEmpty()) return
        val seeded = linkedMapOf<String, VocabCard>()

        stories.forEach { story ->
            val firstExample = story.lines.firstOrNull()?.english.orEmpty()
            story.words.forEach { w ->
                val key = w.english.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty() && !seeded.containsKey(key)) {
                    seeded[key] = VocabCard(
                        word = w.english.trim(),
                        meaning = w.meaning.trim(),
                        example = firstExample,
                        source = "Nghe · ${story.title}"
                    )
                }
            }
        }

        readingEntries.forEach { entry ->
            entry.lines.forEach { line ->
                line.glossary.forEach { (phrase, meaning) ->
                    val key = phrase.trim().lowercase(Locale.ROOT)
                    if (key.isNotEmpty() && !seeded.containsKey(key)) {
                        seeded[key] = VocabCard(
                            word = phrase.trim(),
                            meaning = meaning.trim(),
                            example = line.english,
                            source = "Reading · ${entry.title}"
                        )
                    }
                }
            }
        }

        chapters.take(2).forEach { chapter ->
            chapter.topics.take(5).forEach { topic ->
                val answer = topic.grammarAnswer.trim()
                val key = answer.lowercase(Locale.ROOT)
                val firstEntry = topic.entries.firstOrNull()
                if (key.length >= 2 && !seeded.containsKey(key) && firstEntry != null) {
                    seeded[key] = VocabCard(
                        word = answer,
                        meaning = topic.grammarTitle.ifBlank { topic.title },
                        example = firstEntry.text,
                        source = "Cambridge · ${topic.title}"
                    )
                }
            }
        }

        val list = seeded.values.take(60).toList()
        if (list.isNotEmpty()) {
            saveCards(list)
        }
    }

    fun addOrUpdateWord(
        word: String,
        meaning: String,
        example: String = "",
        source: String = "Từ điển"
    ): Boolean {
        val cleanWord = word.trim()
        val cleanMeaning = meaning.trim()
        if (cleanWord.isEmpty() || cleanMeaning.isEmpty()) return false
        val current = _cards.value.toMutableList()
        val idx = current.indexOfFirst { it.word.equals(cleanWord, ignoreCase = true) }
        if (idx >= 0) {
            val old = current[idx]
            current[idx] = old.copy(
                meaning = cleanMeaning,
                example = example.ifBlank { old.example },
                source = source.ifBlank { old.source }
            )
        } else {
            current.add(
                0,
                VocabCard(
                    word = cleanWord,
                    meaning = cleanMeaning,
                    example = example.trim(),
                    source = source.trim()
                )
            )
        }
        saveCards(current)
        return true
    }

    fun recordReview(
        word: String,
        rating: SrsReviewRating,
        reportStore: LearningReportStore? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val current = _cards.value.toMutableList()
        val idx = current.indexOfFirst { it.word.equals(word.trim(), ignoreCase = true) }
        if (idx < 0) return
        val updated = LearningHelpers.nextSrsState(current[idx], rating, nowMillis)
        current[idx] = updated
        saveCards(current)

        if (rating == SrsReviewRating.MASTERED) {
            reportStore?.recordLearnedWord(updated.word)
            reportStore?.addXp(10)
        } else if (rating == SrsReviewRating.HARD) {
            reportStore?.addXp(5)
        }
    }

    fun removeWord(word: String) {
        val current = _cards.value.filterNot { it.word.equals(word.trim(), ignoreCase = true) }
        saveCards(current)
    }

    fun dueCards(nowMillis: Long = System.currentTimeMillis()): List<VocabCard> =
        _cards.value
            .filter { it.isDue(nowMillis) }
            .sortedByDescending { it.priorityScore(nowMillis) }

    fun weakCards(nowMillis: Long = System.currentTimeMillis()): List<VocabCard> =
        _cards.value
            .filter { it.wrongCount > 0 || it.boxLevel == 0 }
            .sortedByDescending { it.priorityScore(nowMillis) }

    private fun loadCards(): List<VocabCard> {
        val raw = prefs.getString("vocab_deck_json", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrElse { return emptyList() }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val word = o.optString("word").trim()
            val meaning = o.optString("meaning").trim()
            if (word.isEmpty() || meaning.isEmpty()) return@mapNotNull null
            VocabCard(
                word = word,
                meaning = meaning,
                example = o.optString("example"),
                source = o.optString("source", "Kho từ"),
                boxLevel = o.optInt("boxLevel", 0),
                dueAtMillis = o.optLong("dueAtMillis", 0L),
                correctCount = o.optInt("correctCount", 0),
                wrongCount = o.optInt("wrongCount", 0),
                lastReviewedMillis = o.optLong("lastReviewedMillis", 0L)
            )
        }
    }

    private fun saveCards(list: List<VocabCard>) {
        val arr = JSONArray()
        list.take(500).forEach { card ->
            arr.put(
                JSONObject().apply {
                    put("word", card.word)
                    put("meaning", card.meaning)
                    put("example", card.example)
                    put("source", card.source)
                    put("boxLevel", card.boxLevel)
                    put("dueAtMillis", card.dueAtMillis)
                    put("correctCount", card.correctCount)
                    put("wrongCount", card.wrongCount)
                    put("lastReviewedMillis", card.lastReviewedMillis)
                }
            )
        }
        prefs.edit().putString("vocab_deck_json", arr.toString()).apply()
        _cards.value = list.take(500)
    }
}
