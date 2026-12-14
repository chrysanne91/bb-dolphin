package vn.bbdolphin.offline;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

public class PilotLessonDeviceTest {
    @Test public void learnerCanFinishWithActualBundledAudioAndTypedAnswers() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent=new Intent(context,StudyGameActivity.class).putExtra("pilot",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<StudyGameActivity> scenario=ActivityScenario.launch(intent)) {
            for(int i=0;i<40;i++) {
                if(evaluate(scenario,"!!document.getElementById('pilot-reset')").contains("true"))break;
                Thread.sleep(200);
            }
            evaluate(scenario,"document.getElementById('pilot-reset').click();document.getElementById('pilot-setup').requestSubmit();true");
            for(int stage=0;stage<11;stage++) {
                evaluate(scenario,"document.getElementById('pilot-listen').click();true");
                boolean passed=false;
                // Chỉ tiến bước khi audio thật đã kết thúc và UI chấp nhận đáp án.
                for(int attempt=0;attempt<100;attempt++) {
                    Thread.sleep(300);
                    String script="(()=>{const d=JSON.parse(document.getElementById('study-data').textContent);const s=d.steps["+stage+"];"
                            +"if(s.choices){for(const b of document.getElementById('pilot-choices').children)if(b.textContent===s.correct)b.click();}"
                            +"else if(s.kind!=='dialogue'){document.getElementById('pilot-input').value=s.kind==='apply'?'My card is orange.':s.kind==='intro'||s.kind==='recall'?\"I'm Mai.\":s.answers[0];document.getElementById('pilot-form').requestSubmit();}"
                            +"return !document.getElementById('pilot-next').hidden;})()";
                    if(evaluate(scenario,script).contains("true")){passed=true;break;}
                }
                assertTrue("Audio/answer did not unlock stage "+stage,passed);
                evaluate(scenario,"document.getElementById('pilot-next').click();true");
            }
            assertTrue(evaluate(scenario,"!document.getElementById('pilot-result').hidden").contains("true"));
            evaluate(scenario,"localStorage.removeItem('bb_pilot_v1_bb-a1-01');true");
        }
    }
    private WebView browser(View view) {
        if(view instanceof WebView) return (WebView)view;
        if(view instanceof ViewGroup group) for(int i=0;i<group.getChildCount();i++) {
            WebView found=browser(group.getChildAt(i));if(found!=null)return found;
        }
        return null;
    }
    private String evaluate(ActivityScenario<StudyGameActivity> scenario,String script) throws Exception {
        CountDownLatch latch=new CountDownLatch(1);AtomicReference<String> result=new AtomicReference<>();
        scenario.onActivity(activity -> browser(activity.findViewById(android.R.id.content)).evaluateJavascript(script,value -> {result.set(value);latch.countDown();}));
        assertTrue(latch.await(8,TimeUnit.SECONDS));return result.get();
    }
    @Test public void pilotLoadsAndRestoresItsOwnCheckpoint() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent=new Intent(context,StudyGameActivity.class).putExtra("pilot",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<StudyGameActivity> scenario=ActivityScenario.launch(intent)) {
            String ready="";
            for(int i=0;i<30;i++){ready=evaluate(scenario,"document.getElementById('pilot-title')?.textContent || ''");if(ready.contains("All About Me"))break;Thread.sleep(200);}
            assertTrue(ready.contains("All About Me"));
            assertTrue(evaluate(scenario,"document.getElementById('pilot-setup') !== null").contains("true"));
            evaluate(scenario,"localStorage.setItem('bb_pilot_v1_bb-a1-01',JSON.stringify({name:'Leo',colour:'green',stage:12}));true");
            scenario.recreate();Thread.sleep(800);
            String title="";
            for(int i=0;i<30;i++){title=evaluate(scenario,"document.getElementById('pilot-step')?.textContent || ''");if(title.contains("nhắc lại"))break;Thread.sleep(200);}
            assertTrue(title.contains("nhắc lại"));
            assertTrue(evaluate(scenario,"document.getElementById('pilot-own-card').textContent").contains("Leo"));
            evaluate(scenario,"localStorage.removeItem('bb_pilot_v1_bb-a1-01');true");
        }
    }
}
