package vn.bbdolphin.offline.domain

object BookParser {
    private val ignoredPrefixes = listOf(
        "chú thích", "note:", "notes:", "exercise", "bài tập",
        "key:", "lưu ý", "chapter ", "unit ", "page ", "trang "
    )

    private val vietnameseAccents = Regex("[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", RegexOption.IGNORE_CASE)

    fun parsePages(pages: List<String>): List<SentenceInput> =
        parseText(pages.joinToString("\n"))

    fun parseText(raw: String): List<SentenceInput> {
        val lines = raw.replace("\r\n", "\n")
            .split('\n')
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 2 }

        val results = mutableListOf<SentenceInput>()
        val seen = HashSet<String>()
        var index = 0

        while (index < lines.size && results.size < 3000) {
            val current = cleanNumberPrefix(lines[index])
            if (shouldSkip(current)) {
                index++
                continue
            }

            if (looksEnglish(current)) {
                val next = if (index + 1 < lines.size) cleanNumberPrefix(lines[index + 1]) else ""
                if (next.isNotEmpty() && looksVietnamese(next) && !shouldSkip(next)) {
                    addUnique(results, seen, current, next)
                    index += 2
                    continue
                }
                for (sentence in splitEnglishSentences(current)) {
                    addUnique(results, seen, sentence, "")
                }
                index++
            } else if (looksVietnamese(current)) {
                val next = if (index + 1 < lines.size) cleanNumberPrefix(lines[index + 1]) else ""
                if (next.isNotEmpty() && looksEnglish(next) && !shouldSkip(next)) {
                    addUnique(results, seen, next, current)
                    index += 2
                    continue
                }
                index++
            } else {
                index++
            }
        }
        return results
    }

    private fun addUnique(
        list: MutableList<SentenceInput>,
        seen: MutableSet<String>,
        en: String,
        vi: String
    ) {
        val trimmedEn = en.trim()
        if (trimmedEn.length < 3) return
        val key = trimmedEn.lowercase()
        if (seen.add(key)) {
            list.add(SentenceInput(trimmedEn, vi.trim()))
        }
    }

    private fun cleanNumberPrefix(line: String): String =
        line.replace(Regex("^(\\d+[.)]|[-•*])\\s*"), "").trim()

    private fun shouldSkip(line: String): Boolean {
        if (line.length < 3 || line.all { it.isDigit() || it == '.' || it == '-' }) return true
        val lower = line.lowercase()
        return ignoredPrefixes.any { lower.startsWith(it) }
    }

    private fun looksVietnamese(line: String): Boolean = vietnameseAccents.containsMatchIn(line)

    private fun looksEnglish(line: String): Boolean {
        if (looksVietnamese(line)) return false
        val asciiLetters = line.count { it in 'a'..'z' || it in 'A'..'Z' }
        return asciiLetters >= 3
    }

    private fun splitEnglishSentences(text: String): List<String> {
        val out = mutableListOf<String>()
        val buf = StringBuilder()
        for (ch in text) {
            buf.append(ch)
            if (ch == '.' || ch == '!' || ch == '?') {
                val sentence = buf.toString().trim()
                if (sentence.length >= 3) out.add(sentence)
                buf.setLength(0)
            }
        }
        val tail = buf.toString().trim()
        if (tail.length >= 3) out.add(tail)
        return out
    }
}
