package vn.bbdolphin.offline.domain

import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object SpeechMatcher {
    private val contractions = mapOf(
        "i'm" to listOf("i", "am"),
        "you're" to listOf("you", "are"),
        "we're" to listOf("we", "are"),
        "they're" to listOf("they", "are"),
        "he's" to listOf("he", "is"),
        "she's" to listOf("she", "is"),
        "it's" to listOf("it", "is"),
        "that's" to listOf("that", "is"),
        "there's" to listOf("there", "is"),
        "what's" to listOf("what", "is"),
        "who's" to listOf("who", "is"),
        "i've" to listOf("i", "have"),
        "you've" to listOf("you", "have"),
        "we've" to listOf("we", "have"),
        "they've" to listOf("they", "have"),
        "i'll" to listOf("i", "will"),
        "you'll" to listOf("you", "will"),
        "we'll" to listOf("we", "will"),
        "they'll" to listOf("they", "will"),
        "he'll" to listOf("he", "will"),
        "she'll" to listOf("she", "will"),
        "i'd" to listOf("i", "would"),
        "you'd" to listOf("you", "would"),
        "don't" to listOf("do", "not"),
        "doesn't" to listOf("does", "not"),
        "didn't" to listOf("did", "not"),
        "isn't" to listOf("is", "not"),
        "aren't" to listOf("are", "not"),
        "wasn't" to listOf("was", "not"),
        "weren't" to listOf("were", "not"),
        "won't" to listOf("will", "not"),
        "can't" to listOf("can", "not"),
        "cannot" to listOf("can", "not"),
        "couldn't" to listOf("could", "not"),
        "wouldn't" to listOf("would", "not"),
        "shouldn't" to listOf("should", "not"),
        "haven't" to listOf("have", "not"),
        "hasn't" to listOf("has", "not"),
        "hadn't" to listOf("had", "not"),
        "let's" to listOf("let", "us")
    )

    private val smallNumbers = mapOf(
        "zero" to 0, "oh" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
        "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15,
        "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19
    )

    private val tens = mapOf(
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
    )

    private val spellingEquivalents = mapOf(
        "colour" to "color", "favourite" to "favorite", "centre" to "center",
        "theatre" to "theater", "travelling" to "traveling", "cancelled" to "canceled",
        "mum" to "mom", "grey" to "gray", "flavour" to "flavor", "neighbour" to "neighbor",
        "neighbourhood" to "neighborhood", "rumour" to "rumor", "rumours" to "rumors",
        "programme" to "program", "recognise" to "recognize", "organise" to "organize"
    )

    private val englishFillers = setOf("uh", "um", "er", "ah", "hmm")
    private val negations = setOf("not", "no", "never", "none", "nothing", "neither", "nobody")

    fun extractWords(text: String, language: StudyLanguage): List<Pair<String, Int>> {
        if (language == StudyLanguage.JA || language == StudyLanguage.ZH) {
            return text.mapIndexedNotNull { idx, ch ->
                if (ch.isLetterOrDigit()) ch.toString() to idx else null
            }
        }
        val matches = Regex("[\\p{L}\\p{M}\\p{N}]+(?:['’][\\p{L}\\p{M}]+)*").findAll(text)
        return matches.map { it.value to it.range.first }.toList()
    }

    fun normalizeWord(raw: String, language: StudyLanguage): List<String> {
        val lower = Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace('’', '\'')
            .trim()
        if (lower.isEmpty()) return emptyList()
        if (language == StudyLanguage.EN) {
            contractions[lower]?.let { return it }
            val cleaned = lower.replace("'", "")
            val mapped = spellingEquivalents[cleaned] ?: cleaned
            smallNumbers[mapped]?.let { return listOf(it.toString()) }
            tens[mapped]?.let { return listOf(it.toString()) }
            val numVal = mapped.toIntOrNull()
            if (numVal != null && numVal in 21..99 && numVal % 10 != 0) {
                return listOf(((numVal / 10) * 10).toString(), (numVal % 10).toString())
            }
            return listOf(mapped)
        }
        return listOf(lower)
    }

    private fun expandTokens(text: String, language: StudyLanguage, dropFillers: Boolean): List<String> {
        val rawTokens = extractWords(text, language).flatMap { (token, _) ->
            normalizeWord(token, language)
        }
        return if (dropFillers && language == StudyLanguage.EN) {
            rawTokens.filter { it !in englishFillers }
        } else {
            rawTokens
        }
    }

    fun matchWords(
        expectedText: String,
        spokenText: String,
        language: StudyLanguage = StudyLanguage.EN,
        strict: Boolean = false,
        threshold: Int = if (strict) 100 else 70
    ): WordMatchResult {
        val rawExpected = extractWords(expectedText, language)
        if (rawExpected.isEmpty()) return WordMatchResult(0, false, emptyList(), spokenText)

        val spokenTokens = expandTokens(spokenText, language, dropFillers = true)
        if (spokenTokens.isEmpty()) {
            return WordMatchResult(
                0,
                false,
                rawExpected.map { WordTokenResult(it.first, it.second, false) },
                spokenText
            )
        }

        val expectedFlat = mutableListOf<Pair<Int, String>>()
        rawExpected.forEachIndexed { idx, (word, _) ->
            normalizeWord(word, language).forEach { norm ->
                expectedFlat.add(idx to norm)
            }
        }

        // Longest common subsequence preserving word order
        val m = expectedFlat.size
        val n = spokenTokens.size
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (expectedFlat[i].second == spokenTokens[j]) {
                    1 + dp[i + 1][j + 1]
                } else {
                    max(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val matchedRawIndices = BooleanArray(rawExpected.size)
        val matchedUnitCount = IntArray(rawExpected.size)
        val totalUnitCount = IntArray(rawExpected.size)
        expectedFlat.forEach { (idx, _) -> totalUnitCount[idx]++ }

        var i = 0
        var j = 0
        var lcsMatches = 0
        while (i < m && j < n) {
            if (expectedFlat[i].second == spokenTokens[j]) {
                matchedUnitCount[expectedFlat[i].first]++
                lcsMatches++
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++
            } else {
                j++
            }
        }
        for (idx in rawExpected.indices) {
            matchedRawIndices[idx] = totalUnitCount[idx] > 0 && matchedUnitCount[idx] >= totalUnitCount[idx]
        }

        val expectedNormSet = expectedFlat.map { it.second }
        val spokenNegs = spokenTokens.count { it in negations }
        val expectedNegs = expectedNormSet.count { it in negations }

        val essentialMissing = expectedFlat.any { (idx, norm) ->
            val isNum = norm.all { it.isDigit() }
            val isNeg = norm in negations
            (isNum || isNeg) && matchedUnitCount[idx] < totalUnitCount[idx]
        } || (spokenNegs != expectedNegs && language == StudyLanguage.EN)

        val coverage = if (m == 0) 0.0 else lcsMatches.toDouble() / m.toDouble()
        val precision = if (n == 0) 0.0 else lcsMatches.toDouble() / n.toDouble()
        val f1 = if (coverage + precision == 0.0) 0.0 else (2 * coverage * precision) / (coverage + precision)
        val score = (f1 * 100.0).roundToInt().coerceIn(0, 100)

        val passed = if (strict) {
            lcsMatches == m && !essentialMissing
        } else {
            score >= threshold && !essentialMissing
        }

        val tokenResults = rawExpected.mapIndexed { idx, (word, start) ->
            WordTokenResult(word, start, matchedRawIndices[idx])
        }
        return WordMatchResult(score, passed, tokenResults, spokenText)
    }

    fun compareListeningScore(expected: String, spoken: String): Int =
        matchWords(expected, spoken, StudyLanguage.EN, strict = false, threshold = 80).score

    fun pilotAnswers(step: PilotStep, state: PilotState): List<String> = when (step.kind) {
        "intro", "recall" -> listOf("I'm ${state.name}.", "I am ${state.name}.", "My name is ${state.name}.")
        "apply" -> listOf("My card is ${state.colour}.", "It's ${state.colour}.", "It is ${state.colour}.")
        else -> step.answers
    }

    fun pilotCheck(step: PilotStep, state: PilotState, candidates: List<String>): WordMatchResult? {
        val answers = pilotAnswers(step, state)
        val results = candidates.map { it.trim() }.filter { it.isNotEmpty() }.flatMap { transcript ->
            answers.map { answer ->
                matchWords(answer, transcript, StudyLanguage.EN, strict = true)
            }
        }
        return results.sortedWith(
            compareByDescending<WordMatchResult> { it.correct }.thenByDescending { it.score }
        ).firstOrNull()
    }

    fun isValidPilotName(name: String): Boolean =
        Regex("^[\\p{L}\\p{M}][\\p{L}\\p{M} '-]{0,29}$").matches(name.trim())

    fun shortMeaning(raw: String): String {
        val first = raw.split(';').firstOrNull()?.trim().orEmpty()
        return first.replace(Regex("^\\([^)]+\\)\\s*"), "").trim().take(72)
    }
}
