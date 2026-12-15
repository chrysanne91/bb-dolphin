package vn.bbdolphin.offline.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.CurriculumTopic
import vn.bbdolphin.offline.domain.ListeningLine
import vn.bbdolphin.offline.domain.ListeningQuestion
import vn.bbdolphin.offline.domain.ListeningStory
import vn.bbdolphin.offline.domain.ListeningWord
import vn.bbdolphin.offline.domain.PilotDialogueLine
import vn.bbdolphin.offline.domain.PilotLesson
import vn.bbdolphin.offline.domain.PilotStep
import vn.bbdolphin.offline.domain.ReadingEntry
import vn.bbdolphin.offline.domain.ReadingLine
import vn.bbdolphin.offline.domain.SentenceInput
import vn.bbdolphin.offline.domain.SpeechMatcher
import java.util.Locale

class AssetDataSources(private val context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var enDictionary: Map<String, String>? = null

    @Volatile
    private var uiEnMap: Map<String, String>? = null

    suspend fun loadRoadmap(): List<CurriculumChapter> = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open("roadmap.json").bufferedReader().use { it.readText() }
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val ch = array.getJSONObject(i)
            val topicsArr = ch.getJSONArray("topics")
            val topics = (0 until topicsArr.length()).map { j ->
                val t = topicsArr.getJSONObject(j)
                val entriesArr = t.getJSONArray("entries")
                val entries = (0 until entriesArr.length()).map { k ->
                    val e = entriesArr.getJSONObject(k)
                    SentenceInput(e.getString("en"), e.optString("vi", ""))
                }
                CurriculumTopic(
                    slug = t.getString("slug"),
                    title = t.getString("title"),
                    icon = t.optString("icon", "dolphin"),
                    guidance = t.optString("guidance", ""),
                    grammarTitle = t.optString("grammarTitle", ""),
                    grammarAnswer = t.optString("grammarAnswer", ""),
                    entries = entries
                )
            }
            CurriculumChapter(ch.getString("title"), topics)
        }
    }

    suspend fun loadPilotLesson(): PilotLesson = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open("a1-welcome-card.json").bufferedReader().use { it.readText() }
        val obj = JSONObject(raw)
        val dialogueArr = obj.getJSONArray("dialogue")
        val dialogue = (0 until dialogueArr.length()).map { i ->
            val d = dialogueArr.getJSONObject(i)
            PilotDialogueLine(
                speaker = d.getString("speaker"),
                text = d.getString("text"),
                meaning = d.getString("meaning")
            )
        }
        val stepsArr = obj.getJSONArray("steps")
        val steps = (0 until stepsArr.length()).map { i ->
            val s = stepsArr.getJSONObject(i)
            val choices = mutableListOf<String>()
            s.optJSONArray("choices")?.let { arr ->
                for (c in 0 until arr.length()) choices.add(arr.getString(c))
            }
            val answers = mutableListOf<String>()
            s.optJSONArray("answers")?.let { arr ->
                for (a in 0 until arr.length()) answers.add(arr.getString(a))
            }
            PilotStep(
                id = s.getString("id"),
                kind = s.getString("kind"),
                title = s.getString("title"),
                coach = s.getString("coach"),
                audio = s.optString("audio").ifBlank { null },
                question = s.optString("question").ifBlank { null },
                choices = choices,
                correct = s.optString("correct").ifBlank { null },
                answers = answers,
                hint = s.optString("hint", "")
            )
        }
        PilotLesson(
            id = obj.getString("id"),
            title = obj.getString("title"),
            objective = obj.getString("objective"),
            audioNote = obj.optString("audio_note", ""),
            dialogue = dialogue,
            steps = steps
        )
    }

    suspend fun loadListeningStories(): List<ListeningStory> = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open("listening/library.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val linesArr = o.getJSONArray("lines")
            val lines = (0 until linesArr.length()).map { idx ->
                val pair = linesArr.getJSONArray(idx)
                ListeningLine(pair.getString(0), pair.getString(1))
            }
            val wordsArr = o.getJSONArray("vocabulary")
            val words = (0 until wordsArr.length()).map { idx ->
                val pair = wordsArr.getJSONArray(idx)
                ListeningWord(pair.getString(0), pair.getString(1))
            }
            val qArr = o.getJSONArray("questions")
            val questions = (0 until qArr.length()).map { idx ->
                val item = qArr.getJSONArray(idx)
                val ansArr = item.getJSONArray(2)
                val answers = (0 until ansArr.length()).map { a -> ansArr.getString(a) }
                ListeningQuestion(item.getString(0), item.getString(1), answers)
            }
            ListeningStory(
                id = o.getString("id"),
                title = o.getString("title"),
                level = o.getString("level"),
                image = o.getString("image"),
                lines = lines,
                words = words,
                questions = questions
            )
        }
    }

    suspend fun loadReadingEntries(): List<ReadingEntry> = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open("reading.json").bufferedReader().use { it.readText() }
        val obj = JSONObject(raw)
        val out = mutableListOf<ReadingEntry>()
        fun parseList(arr: JSONArray, isSpeech: Boolean) {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val linesArr = item.getJSONArray("lines")
                val lines = (0 until linesArr.length()).map { l ->
                    val lineObj = linesArr.getJSONObject(l)
                    val glossObj = lineObj.optJSONObject("glossary")
                    val glossary = linkedMapOf<String, String>()
                    glossObj?.keys()?.forEach { k -> glossary[k] = glossObj.getString(k) }
                    ReadingLine(
                        english = lineObj.getString("english"),
                        vietnamese = lineObj.getString("vietnamese"),
                        glossary = glossary
                    )
                }
                out.add(
                    ReadingEntry(
                        id = item.getString("id"),
                        title = item.getString("title"),
                        level = item.getString("level"),
                        isSpeech = isSpeech,
                        lines = lines
                    )
                )
            }
        }
        parseList(obj.getJSONArray("stories"), false)
        parseList(obj.getJSONArray("speeches"), true)
        out
    }

    suspend fun lookupWordMeaning(word: String): String? = withContext(Dispatchers.IO) {
        val dict = ensureDictionary()
        val key = word.trim().lowercase(Locale.ROOT).trim('"', '\'', '.', ',', '!', '?', ';', ':')
        val direct = dict[key] ?: dict[key.removeSuffix("s")] ?: dict[key.removeSuffix("ed")] ?: dict[key.removeSuffix("ing")]
        direct?.let { SpeechMatcher.shortMeaning(it) }?.ifBlank { null }
    }

    suspend fun searchDictionary(query: String, limit: Int = 30): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return@withContext emptyList()
        val dict = ensureDictionary()
        val prefixMatches = mutableListOf<Pair<String, String>>()
        val otherMatches = mutableListOf<Pair<String, String>>()
        for ((k, raw) in dict) {
            val lower = k.lowercase(Locale.ROOT)
            if (lower == q || lower.startsWith(q)) {
                val meaning = SpeechMatcher.shortMeaning(raw)
                if (meaning.isNotBlank()) prefixMatches.add(k to meaning)
            } else if (prefixMatches.size < limit && (lower.contains(q) || raw.lowercase(Locale.ROOT).contains(q))) {
                val meaning = SpeechMatcher.shortMeaning(raw)
                if (meaning.isNotBlank()) otherMatches.add(k to meaning)
            }
            if (prefixMatches.size >= limit && otherMatches.size >= limit) break
        }
        (prefixMatches.sortedBy { it.first.length } + otherMatches).take(limit)
    }

    private fun ensureDictionary(): Map<String, String> {
        enDictionary?.let { return it }
        return synchronized(this) {
            enDictionary ?: runCatching {
                val raw = appContext.assets.open("dictionaries/en-vi.json").bufferedReader().use { it.readText() }
                val json = JSONObject(raw)
                val map = HashMap<String, String>(json.length())
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = json.optString(k)
                }
                map
            }.getOrElse { emptyMap() }.also { enDictionary = it }
        }
    }

    fun translateUi(text: String, displayLang: String): String {
        if (displayLang != "en") return text
        val map = ensureUiMap()
        return map[text] ?: text
    }

    private fun ensureUiMap(): Map<String, String> {
        uiEnMap?.let { return it }
        return synchronized(this) {
            uiEnMap ?: runCatching {
                val raw = appContext.assets.open("interface/en.json").bufferedReader().use { it.readText() }
                val json = JSONObject(raw)
                val map = HashMap<String, String>(json.length())
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = json.optString(k)
                }
                map
            }.getOrElse { emptyMap() }.also { uiEnMap = it }
        }
    }
}
