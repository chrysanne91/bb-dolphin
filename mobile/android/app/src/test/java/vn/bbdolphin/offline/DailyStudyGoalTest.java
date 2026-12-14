package vn.bbdolphin.offline;

import org.junit.Test;
import static org.junit.Assert.*;

public class DailyStudyGoalTest {
    @Test public void requiresFullSelectedTimeAndAllowsMore() {
        for (int minutes : DailyStudyGoal.OPTIONS) {
            DailyStudyGoal goal = new DailyStudyGoal("2026-11-18", minutes, 0);
            goal.add("2026-11-18", minutes * 60000L - 1);
            assertFalse(goal.complete());
            goal.add("2026-11-18", 1);
            assertTrue(goal.complete());
            goal.add("2026-11-18", 60000);
            assertEquals((minutes + 1) * 60000L, goal.elapsed());
        }
    }

    @Test public void restoresTimeAcrossLessonsAndAppRestarts() {
        DailyStudyGoal goal = new DailyStudyGoal("2026-11-18", 10, 120000);
        goal.add("2026-11-18", 180000);
        DailyStudyGoal restored = new DailyStudyGoal(goal.day(), goal.minutes(), goal.elapsed());
        assertEquals(300000, restored.elapsed());
        assertFalse(restored.complete());
        restored.add("2026-11-18", 300000);
        assertTrue(restored.complete());
    }

    @Test public void resetsOnNewDayWithFiveMinuteDefault() {
        DailyStudyGoal goal = new DailyStudyGoal("2026-11-18", 30, 1800000);
        goal.add("2026-11-19", 0);
        assertEquals(5, goal.minutes());
        assertEquals(0, goal.elapsed());
        assertFalse(goal.complete());
    }

    @Test public void changingTargetReevaluatesCompletion() {
        DailyStudyGoal goal = new DailyStudyGoal("2026-11-18", 5, 300000);
        assertTrue(goal.complete());
        goal.select(15);
        assertFalse(goal.complete());
        goal.select(20);
        assertEquals(5, goal.minutes());
    }
}
