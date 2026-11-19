package vn.bbdolphin.offline;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Before;
import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class LearningReportDeviceTest {
    private Context context;
    private LearningReport report;
    @Before public void setup() {
        Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context = new ContextWrapper(target) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences("test-" + name, mode);
            }
        };
        context.getSharedPreferences("learning-report", Context.MODE_PRIVATE).edit().clear().commit();
        report = new LearningReport(context);
    }
    @Test public void listeningImportIsIdempotentAndPersists() {
        String today = LocalDate.now().toString();
        report.listeningGoal(today, 5, 10_000);
        report.listeningGoal(today, 5, 10_000);
        report.listeningHistory("Garden", 4_000);
        assertEquals(10_000, new LearningReport(context).total());
        report.time("Cambridge", "Habits", 2_000);
        report.listeningGoal(today, 5, 11_000);
        assertEquals(13_000, new LearningReport(context).total());
        assertEquals(2, report.history().size());
    }
    @Test public void streakRequiresFullSelectedGoalAndSurvivesMidnight() {
        LocalDate today = LocalDate.now();
        report.listeningGoal(today.minusDays(3).toString(), 5, 300_000);
        report.listeningGoal(today.minusDays(2).toString(), 5, 300_000);
        report.listeningGoal(today.minusDays(1).toString(), 10, 600_000);
        report.listeningGoal(today.toString(), 5, 299_999);
        assertEquals(3, report.currentStreak());
        assertEquals(3, report.longestStreak());
        assertFalse(report.achieved(today));
        report.listeningGoal(today.toString(), 5, 300_000);
        assertEquals(4, report.currentStreak());
        report.listeningGoal(today.toString(), 10, 300_000);
        assertFalse(report.achieved(today));
        assertEquals(3, report.currentStreak());
    }
    @Test public void vocabularyAndCompletionsAreUniqueAndScoresUseAllAttempts() {
        report.word("Flower"); report.word("flower");
        report.complete("lesson:1"); report.complete("lesson:1");
        report.score(60); report.score(100);
        LearningReport restored = new LearningReport(context);
        assertEquals(1, restored.words()); assertEquals(1, restored.completed());
        assertEquals(2, restored.attempts()); assertEquals(1, restored.retries());
        assertEquals(80, restored.averageScore());
    }
}
