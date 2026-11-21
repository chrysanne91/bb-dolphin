package vn.bbdolphin.offline;

import android.app.Activity;
import android.graphics.drawable.AnimatedImageDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;

public class PracticeNavigationDeviceTest {
    private View find(View view,String description) {
        if(description.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),description);if(found!=null)return found;}
        return null;
    }
    private boolean hasText(View view,String text) {
        if(view instanceof TextView label && text.contentEquals(label.getText()))return true;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(hasText(group.getChildAt(i),text))return true;
        return false;
    }
    private MascotView mascot(View view) {
        if(view instanceof MascotView mascot)return mascot;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){MascotView found=mascot(group.getChildAt(i));if(found!=null)return found;}
        return null;
    }
    @Test public void practiceTabOpensPageWithAllPathsAndRunningMascot() throws Exception {
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        var monitor=instrumentation.addMonitor(PracticeActivity.class.getName(),null,false);
        Activity practice=null;
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            boolean[] ready={false};
            for(int i=0;i<80&&!ready[0];i++) {
                scenario.onActivity(activity->{View tab=find(activity.findViewById(android.R.id.content),"Luyện tập");if(tab!=null){ready[0]=true;tab.performClick();}});
                if(!ready[0])Thread.sleep(200);
            }
            assertTrue("Practice tab missing",ready[0]);
            practice=instrumentation.waitForMonitorWithTimeout(monitor,10000);
            assertNotNull("Expected PracticeActivity, not a dialog",practice);
            Activity page=practice;
            instrumentation.runOnMainSync(()->{
                View root=page.findViewById(android.R.id.content);
                assertTrue(hasText(root,"Cá nhân · Nói"));assertTrue(hasText(root,"Reading · Đọc"));assertTrue(hasText(root,"Nghe"));
                MascotView mascot=mascot(root);assertNotNull(mascot);
                assertTrue(mascot.getDrawable() instanceof AnimatedImageDrawable);
                assertTrue(((AnimatedImageDrawable)mascot.getDrawable()).isRunning());
            });
        } finally {
            if(practice!=null){Activity page=practice;instrumentation.runOnMainSync(page::finish);}
            instrumentation.removeMonitor(monitor);
        }
    }
}
