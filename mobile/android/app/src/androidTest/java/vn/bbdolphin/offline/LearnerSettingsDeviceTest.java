package vn.bbdolphin.offline;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Before;
import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class LearnerSettingsDeviceTest {
    private Context context;
    @Before public void setup() {
        Context target=InstrumentationRegistry.getInstrumentation().getTargetContext();
        context=new ContextWrapper(target) {
            @Override public SharedPreferences getSharedPreferences(String name,int mode) {
                return super.getSharedPreferences("test-profile-"+name,mode);
            }
        };
        for(String name:new String[]{"learner-settings","selection","listening","learning-report"})
            context.getSharedPreferences(name,Context.MODE_PRIVATE).edit().clear().commit();
    }
    @Test public void defaultsAndLanguageChoicesPersist() {
        LearnerSettings settings=new LearnerSettings(context);
        assertEquals("vi",settings.displayLanguage()); assertEquals(StudyLanguage.EN,settings.studyLanguage()); assertEquals(5,settings.dailyMinutes());
        settings.displayLanguage("en"); settings.studyLanguage(StudyLanguage.JA); settings.dailyMinutes(15);
        LearnerSettings restored=new LearnerSettings(context);
        assertEquals("en",restored.displayLanguage()); assertEquals(StudyLanguage.JA,restored.studyLanguage()); assertEquals(15,restored.dailyMinutes());
        assertEquals("Display language",DisplayText.translate(context,"Ngôn ngữ hiển thị"));
        assertEquals("15 minutes/day",DisplayText.translate(context,"15 phút/ngày"));
        assertEquals("Hello, world!",DisplayText.translate(context,"Hello, world!"));
    }
    @Test public void targetChangesPreserveTodaysTimeAndOldDayHistory() {
        String today=LocalDate.now().toString(), yesterday=LocalDate.now().minusDays(1).toString();
        var listening=context.getSharedPreferences("listening",Context.MODE_PRIVATE);
        listening.edit().putString("goal-day",yesterday).putInt("goal-minutes",10).putLong("goal-elapsed",600_000).commit();
        LearnerSettings settings=new LearnerSettings(context);
        settings.dailyMinutes(15);
        LearningReport report=new LearningReport(context);
        assertEquals(600_000,report.duration(LocalDate.parse(yesterday))); assertEquals(10,report.goal(LocalDate.parse(yesterday)));
        assertEquals(15,report.goal(LocalDate.now())); assertEquals(0,listening.getLong("goal-elapsed",-1));
        listening.edit().putLong("goal-elapsed",120_000).commit(); settings.dailyMinutes(30);
        assertEquals(120_000,listening.getLong("goal-elapsed",-1)); assertEquals(today,listening.getString("goal-day",""));
        assertEquals(30,new LearnerSettings(context).dailyMinutes()); assertFalse(new LearningReport(context).achieved(LocalDate.now()));
    }
    @Test public void voicesAreStoredPerLearningLanguage() {
        LearnerSettings settings=new LearnerSettings(context);
        settings.voice(StudyLanguage.EN,"english-voice"); settings.voice(StudyLanguage.JA,"japanese-voice");
        LearnerSettings restored=new LearnerSettings(context);
        assertEquals("english-voice",restored.voice(StudyLanguage.EN)); assertEquals("japanese-voice",restored.voice(StudyLanguage.JA));
        restored.voice(StudyLanguage.EN,""); assertEquals("",settings.voice(StudyLanguage.EN)); assertEquals("japanese-voice",settings.voice(StudyLanguage.JA));
    }
}
