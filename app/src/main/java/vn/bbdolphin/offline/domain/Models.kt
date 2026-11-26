package vn.bbdolphin.offline.domain

import java.util.Locale

enum class StudyLanguage(
    val tag: String,
    val displayName: String,
    val nativeLabel: String,
    val locale: Locale,
    val supportsDictionary: Boolean
) {
    EN("en-US", "Tiếng Anh", "English", Locale.US, true),
    JA("ja-JP", "Tiếng Nhật", "日本語", Locale.JAPANESE, false),
    KO("ko-KR", "Tiếng Hàn", "한국어", Locale.KOREAN, false),
    ZH("zh-CN", "Tiếng Trung", "中文", Locale.SIMPLIFIED_CHINESE, false),
    FR("fr-FR", "Tiếng Pháp", "Français", Locale.FRENCH, false),
    DE("de-DE", "Tiếng Đức", "Deutsch", Locale.GERMAN, false),
    ES("es-ES", "Tiếng Tây Ban Nha", "Español", Locale("es", "ES"), false);

    fun label(): String = "$displayName · $nativeLabel"

    fun parse(raw: String?): List<SentenceInput> {
        if (raw.isNullOrBlank()) return emptyList()
        if (this == EN) return BookParser.parseText(raw)
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return emptyList()
        val endMarks = if (this == JA || this == ZH) "。！？!?" else ".!?"
        val items = mutableListOf<SentenceInput>()
        val current = StringBuilder()
        for (ch in collapsed) {
            current.append(ch)
            if (endMarks.indexOf(ch) >= 0) {
                val sentence = current.toString().trim()
                if (sentence.length >= 2) {
                    items.add(SentenceInput(sentence, ""))
                }
                current.setLength(0)
            }
        }
        val tail = current.toString().trim()
        if (tail.length >= 2) items.add(SentenceInput(tail, ""))
        return items.take(3000)
    }

    companion object {
        fun fromTag(tag: String?): StudyLanguage {
            if (tag.isNullOrBlank()) return EN
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: EN
        }
    }
}

data class SentenceInput(
    val text: String,
    val translation: String = ""
)

data class BookSummary(
    val id: Long,
    val title: String,
    val sentenceCount: Int,
    val dayCount: Int,
    val language: StudyLanguage
)

data class SentenceRecord(
    val id: Long,
    val bookId: Long,
    val ordinal: Int,
    val dayNumber: Int,
    val text: String,
    val translation: String
)

data class ScheduleSlot(
    val day: Int,
    val mode: String, // "daily", "week", "month", "quarter"
    val firstDay: Int,
    val lastDay: Int
)

data class CurriculumTopic(
    val slug: String,
    val title: String,
    val icon: String,
    val guidance: String,
    val grammarTitle: String,
    val grammarAnswer: String,
    val entries: List<SentenceInput>
)

data class CurriculumChapter(
    val title: String,
    val topics: List<CurriculumTopic>
)

data class ListeningLine(
    val english: String,
    val vietnamese: String
)

data class ListeningWord(
    val english: String,
    val meaning: String
)

data class ListeningQuestion(
    val english: String,
    val vietnamese: String,
    val answers: List<String>
)

data class ListeningStory(
    val id: String,
    val title: String,
    val level: String,
    val image: String,
    val lines: List<ListeningLine>,
    val words: List<ListeningWord>,
    val questions: List<ListeningQuestion>
)

data class ReadingLine(
    val english: String,
    val vietnamese: String,
    val glossary: Map<String, String>
)

data class ReadingEntry(
    val id: String,
    val title: String,
    val level: String,
    val isSpeech: Boolean,
    val lines: List<ReadingLine>
)

data class PilotDialogueLine(
    val speaker: String,
    val text: String,
    val meaning: String
)

data class PilotStep(
    val id: String,
    val kind: String, // "dialogue", "choice", "speech", "intro", "apply", "recall"
    val title: String,
    val coach: String,
    val audio: String? = null,
    val question: String? = null,
    val choices: List<String> = emptyList(),
    val correct: String? = null,
    val answers: List<String> = emptyList(),
    val hint: String = ""
)

data class PilotLesson(
    val id: String,
    val title: String,
    val objective: String,
    val audioNote: String,
    val dialogue: List<PilotDialogueLine>,
    val steps: List<PilotStep>
)

data class PilotState(
    val name: String = "Mai",
    val colour: String = "orange",
    val stage: Int = -1
)

data class StudyHistoryItem(
    val title: String,
    val path: String,
    val timeMillis: Long,
    val timestampMillis: Long
)

data class WordTokenResult(
    val text: String,
    val start: Int,
    val matched: Boolean
)

data class WordMatchResult(
    val score: Int,
    val correct: Boolean,
    val expected: List<WordTokenResult>,
    val transcript: String = ""
)

enum class SpeedOption(val id: String, val rate: Float, val label: String) {
    PACED("paced", 0.72f, "Chậm rõ"),
    STEADY("steady", 0.88f, "Vừa phải"),
    NORMAL("normal", 1.0f, "Tự nhiên");

    companion object {
        fun fromId(id: String?): SpeedOption =
            entries.firstOrNull { it.id == id } ?: STEADY
    }
}
