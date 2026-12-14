package vn.bbdolphin.offline;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.Spinner;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public final class StudyGameDeviceTest {
    @Test public void choosingDayShowsContentWithoutSecondStart() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        long bookId;
        try (LessonRepository repository = new LessonRepository(context)) {
            repository.seed();
            bookId = repository.books().stream().filter(book -> book.count() == 688).findFirst().orElseThrow().id();
        }
        Intent intent = new Intent(context, StudyGameActivity.class)
                .putExtra("book", bookId).putExtra("day", 1);
        try (ActivityScenario<StudyGameActivity> activity = ActivityScenario.launch(intent)) {
            assertTrue("First day did not open", waitForDay(activity, 1));
            CountDownLatch lookup = new CountDownLatch(1);
            AtomicReference<String> meaning = new AtomicReference<>();
            activity.onActivity(screen -> {
                WebView browser = find(screen.findViewById(android.R.id.content), WebView.class);
                browser.evaluateJavascript("document.querySelector('#study-answer button').click();"
                        + "[window.BBDolphin.meaning('when'),typeof window.BBDolphin.grade,"
                        + "document.querySelector('#study-grade-mode').value]", value -> {
                    meaning.set(value);
                    lookup.countDown();
                });
            });
            assertTrue("Offline word lookup must show Vietnamese", lookup.await(10, TimeUnit.SECONDS)
                    && meaning.get() != null && !meaning.get().contains("Chưa") && !meaning.get().contains("Đang"));
            assertTrue("AI bridge must load with basic mode before setup", meaning.get().contains("function") && meaning.get().contains("local"));
            activity.onActivity(screen -> find(screen.findViewById(android.R.id.content), Spinner.class).setSelection(1));
            assertTrue("Second day did not open", waitForDay(activity, 2));
            activity.onActivity(screen -> find(screen.findViewById(android.R.id.content), Spinner.class).setSelection(6));
            assertTrue("Day 7 review did not open", waitForDay(activity, 7));
            activity.onActivity(screen -> find(screen.findViewById(android.R.id.content), Spinner.class).setSelection(7));
            assertTrue("Lesson 7 did not open on day 8", waitForDay(activity, 8));
        }
    }

    private boolean waitForDay(ActivityScenario<StudyGameActivity> activity, int day) throws Exception {
        String last = "";
        for (int attempt = 0; attempt < 12; attempt++) {
            CountDownLatch done = new CountDownLatch(1);
            AtomicReference<String> result = new AtomicReference<>();
            activity.onActivity(screen -> {
                WebView browser = find(screen.findViewById(android.R.id.content), WebView.class);
                browser.evaluateJavascript("(function(){var step=document.querySelector('#study-step');"
                        + "var card=document.querySelector('#study-card');var answer=document.querySelector('#study-answer');"
                        + "var data=document.querySelector('#study-data');return [document.readyState,typeof window.BBDolphin,"
                        + "step?step.textContent:'no step',card?card.hidden:null,answer?answer.hidden:null,"
                        + "data?JSON.parse(data.textContent).day:null,data?JSON.parse(data.textContent).slot.first:null,document.scripts.length];})()", value -> {
                    result.set(value);
                    done.countDown();
                });
            });
            if (done.await(2, TimeUnit.SECONDS) && result.get() != null) {
                last = result.get();
                String expected = day == 7 ? "\"Ôn cuối tuần · 1/10\",false,true,7,1," :
                        "\"Luyện câu · 1/10\",false,false," + day + "," + (day == 8 ? 7 : day) + ",";
                if (last.contains(expected)) return true;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("Day " + day + " state: " + last);
    }

    private <T extends View> T find(View view, Class<T> type) {
        if (type.isInstance(view)) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T result = find(group.getChildAt(i), type);
                if (result != null) return result;
            }
        }
        return null;
    }
}
