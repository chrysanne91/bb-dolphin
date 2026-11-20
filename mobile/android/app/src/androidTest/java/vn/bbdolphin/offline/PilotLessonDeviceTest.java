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
            for(int i=0;i<30;i++){ready=evaluate(scenario,"document.getElementById('pilot-title')?.textContent || ''");if(ready.contains("Chiếc thẻ"))break;Thread.sleep(200);}
            assertTrue(ready.contains("Chiếc thẻ"));
            assertTrue(evaluate(scenario,"document.getElementById('pilot-setup') !== null").contains("true"));
            evaluate(scenario,"localStorage.setItem('bb_pilot_v1_bb-a1-01',JSON.stringify({name:'Leo',colour:'green',stage:7}));true");
            scenario.recreate();Thread.sleep(800);
            String title="";
            for(int i=0;i<30;i++){title=evaluate(scenario,"document.getElementById('pilot-step')?.textContent || ''");if(title.contains("nhắc lại"))break;Thread.sleep(200);}
            assertTrue(title.contains("nhắc lại"));
            assertTrue(evaluate(scenario,"document.getElementById('pilot-own-card').textContent").contains("Leo"));
            evaluate(scenario,"localStorage.removeItem('bb_pilot_v1_bb-a1-01');true");
        }
    }
}
