package vn.bbdolphin.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.bbdolphin.offline.domain.BookParser
import vn.bbdolphin.offline.domain.DailyStudyGoal
import vn.bbdolphin.offline.domain.LearningHelpers
import vn.bbdolphin.offline.domain.PilotState
import vn.bbdolphin.offline.domain.PilotStep
import vn.bbdolphin.offline.domain.SpeechMatcher
import vn.bbdolphin.offline.domain.SrsReviewRating
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.StudySchedule
import vn.bbdolphin.offline.domain.VocabCard
import vn.bbdolphin.offline.domain.WeakPromptStat

class DomainLogicTest {

    @Test
    fun `schedule inserts weekly monthly and quarterly slots`() {
        val schedule = StudySchedule.days(90)
        assertEquals("daily", schedule[1]?.mode)
        assertEquals("week", schedule[8]?.mode)
        assertEquals(1, schedule[8]?.firstDay)
        assertEquals(7, schedule[8]?.lastDay)
        val monthSlot = schedule.values.first { it.mode == "month" }
        assertEquals(1, monthSlot.firstDay)
        assertEquals(30, monthSlot.lastDay)
        val quarterSlot = schedule.values.first { it.mode == "quarter" }
        assertEquals(1, quarterSlot.firstDay)
        assertEquals(90, quarterSlot.lastDay)
    }

    @Test
    fun `speech matcher expands contractions and numbers and enforces negation`() {
        val contractionMatch = SpeechMatcher.matchWords("I'm Mai.", "I am Mai", StudyLanguage.EN, strict = true)
        assertTrue(contractionMatch.correct)
        assertEquals(100, contractionMatch.score)

        val numberMatch = SpeechMatcher.matchWords("I have twenty five books.", "I have 25 books", StudyLanguage.EN)
        assertTrue(numberMatch.correct)

        val droppedNegation = SpeechMatcher.matchWords("I do not like coffee.", "I do like coffee", StudyLanguage.EN)
        assertFalse(droppedNegation.correct)

        val droppedNumber = SpeechMatcher.matchWords("Could I have three tickets?", "Could I have tickets", StudyLanguage.EN)
        assertFalse(droppedNumber.correct)
    }

    @Test
    fun `pilot check personalizes name and colour strictly`() {
        val state = PilotState(name = "Lan", colour = "green", stage = 9)
        val introStep = PilotStep(id = "intro", kind = "intro", title = "Intro", coach = "")
        val applyStep = PilotStep(id = "apply", kind = "apply", title = "Apply", coach = "")

        assertTrue(SpeechMatcher.pilotCheck(introStep, state, listOf("I'm Lan"))?.correct == true)
        assertTrue(SpeechMatcher.pilotCheck(introStep, state, listOf("My name is Lan"))?.correct == true)
        assertFalse(SpeechMatcher.pilotCheck(introStep, state, listOf("I am"))?.correct == true)
        assertTrue(SpeechMatcher.pilotCheck(applyStep, state, listOf("My card is green"))?.correct == true)
    }

    @Test
    fun `daily study goal normalizes options and tracks completion`() {
        val goal = DailyStudyGoal("2026-11-26", 99, 0L)
        assertEquals(5, goal.minutes)
        goal.add("2026-11-26", 5 * 60_000L)
        assertTrue(goal.isComplete())
        goal.select(10)
        assertFalse(goal.isComplete())
        assertEquals(5 * 60_000L, goal.remainingMillis())
        goal.add("2026-11-27", 1_000L)
        assertEquals(1_000L, goal.elapsedMillis)
    }

    @Test
    fun `book parser pairs English and Vietnamese lines and skips notes`() {
        val parsed = BookParser.parseText(
            """
            Unit 1: Greetings
            1. Good morning!
            Chào buổi sáng!
            Note: practice daily
            How are you today?
            Hôm nay bạn thế nào?
            """.trimIndent()
        )
        assertEquals(2, parsed.size)
        assertEquals("Good morning!", parsed[0].text)
        assertEquals("Chào buổi sáng!", parsed[0].translation)
        assertEquals("How are you today?", parsed[1].text)
        assertEquals("Hôm nay bạn thế nào?", parsed[1].translation)
    }

    @Test
    fun `japanese parser splits by Japanese sentence punctuation`() {
        val items = StudyLanguage.JA.parse("こんにちは。元気ですか？はい、元気です！")
        assertEquals(3, items.size)
        assertEquals("こんにちは。", items[0].text)
    }

    @Test
    fun `srs scheduling updates box level due time and priority score`() {
        val now = 1_700_000_000_000L
        val base = VocabCard(word = "ocean", meaning = "đại dương")

        val mastered1 = LearningHelpers.nextSrsState(base, SrsReviewRating.MASTERED, now)
        assertEquals(1, mastered1.boxLevel)
        assertEquals(1, mastered1.correctCount)
        assertEquals(now + 86_400_000L, mastered1.dueAtMillis)
        assertFalse(mastered1.isDue(now + 1000L))

        val forgot = LearningHelpers.nextSrsState(mastered1, SrsReviewRating.FORGOT, now)
        assertEquals(0, forgot.boxLevel)
        assertEquals(1, forgot.wrongCount)
        assertTrue(forgot.priorityScore(now + 1_000_000L) > mastered1.priorityScore(now + 1_000_000L))
    }

    @Test
    fun `word tiles tokenization and weak prompt ranking work deterministically`() {
        val tokens = LearningHelpers.tokenizeForTiles("Hello,   my name is   Mai.")
        assertEquals(listOf("Hello,", "my", "name", "is", "Mai."), tokens)
        assertEquals("Hello, my name is Mai.", LearningHelpers.normalizeTilesAnswer(tokens))

        val highWeak = WeakPromptStat("prompt 1", "target 1", "Unit 1", 3, 3, 40, 100L)
        val lowWeak = WeakPromptStat("prompt 2", "target 2", "Unit 2", 2, 1, 75, 200L)
        assertTrue(highWeak.priorityScore() > lowWeak.priorityScore())
    }
}
