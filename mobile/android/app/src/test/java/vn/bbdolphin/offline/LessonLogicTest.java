package vn.bbdolphin.offline;

import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public final class LessonLogicTest {
    @Test public void exactWordsIgnorePunctuation() { assertEquals(100, SpeechScore.compare("How long have you studied English?", "how long have you studied english")); }
    @Test public void wordOrderMatters() { assertTrue(SpeechScore.compare("I like you", "you like I") < 100); }
    @Test public void repeatedWordsAreNotCountedTwice() { assertTrue(SpeechScore.compare("I am what I am", "I am what") < 100); }
    @Test public void silenceDoesNotScore() { assertEquals(0, SpeechScore.compare("Hello world", "")); }
    @Test public void bookIsGroupedIntoTenPerDay() { assertEquals(69, new Lesson.Book(1,"Book",688).days()); }
    @Test public void bilingualEntriesKeepTranslationAndWrappedEnglish() {
        var entries = BookParser.parsePages(Arrays.asList("10 ~ Ông đã câu cá ở đây bao lâu?\nHow long have you been fishing here? - Maybe 3\nmonths.\n11 — Cô đã làm thợ may được bao lâu?\nHow long were you a dressmaker?\nNOTES:\nHow long is a phrase.\n127.0.0.1 downloaded 73452.pdf at Sat Jul 14"));
        assertEquals(2,entries.size());
        assertEquals("How long have you been fishing here? - Maybe 3 months.",entries.get(0).english());
        assertEquals("Ông đã câu cá ở đây bao lâu?",entries.get(0).vietnamese());
    }
    @Test public void plainTextCanBeImportedWithoutTranslationApi() { assertEquals(3, BookParser.plainEnglish("Hello world. How are you?\nI am fine.").size()); }
    @Test public void englishOnlyPdfDoesNotNeedAVietnameseTranslation() { assertEquals(2, BookParser.parsePages(Arrays.asList("Hello world. Wonderful morning!")).size()); }
    @Test public void importedCjkSentencesKeepUnicodeAndSplitWithoutSpaces() {
        assertEquals(2, StudyLanguage.JA.parse("こんにちは。元気ですか？").size());
        assertEquals("안녕하세요.", StudyLanguage.KO.parse("안녕하세요. 감사합니다.").get(0).english());
        assertEquals(2, StudyLanguage.ZH.parse("你好。谢谢！").size());
    }
    @Test public void importedLatinLanguagesKeepAccents() {
        assertEquals("Ça va ?", StudyLanguage.FR.parse("Ça va ? Très bien.").get(0).english());
        assertEquals("Grüß dich!", StudyLanguage.DE.parse("Grüß dich!").get(0).english());
        assertEquals("¿Cómo estás?", StudyLanguage.ES.parse("¿Cómo estás?").get(0).english());
    }
    @Test public void learnerNameAllowsUnicodeAndCommonNamePunctuation() {
        assertTrue(LearnerSettings.validLearnerName("Nguyễn An"));
        assertTrue(LearnerSettings.validLearnerName("Anne-Marie O'Neil"));
        assertFalse(LearnerSettings.validLearnerName("<script>"));
        assertFalse(LearnerSettings.validLearnerName("1A"));
    }
    @Test public void listeningStoriesMustMatchTheSelectedLanguage() {
        var english = new ListeningLesson.Story("garden","Garden","A1","en-US","garden.png",
                java.util.List.of(),java.util.List.of(),java.util.List.of());
        assertTrue(ListeningLesson.forLanguage(java.util.List.of(english),StudyLanguage.ZH).isEmpty());
        assertEquals(java.util.List.of(english),ListeningLesson.forLanguage(java.util.List.of(english),StudyLanguage.EN));
    }
    @Test public void watermarkIsNotALesson() { assertTrue(BookParser.parsePages(Arrays.asList("127.0.0.1 downloaded 73452.pdf at Sat Jul 14")).isEmpty()); }
}
