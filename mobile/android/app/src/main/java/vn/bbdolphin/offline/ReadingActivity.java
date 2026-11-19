package vn.bbdolphin.offline;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

public final class ReadingActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout outer = Ui.column(this);
        outer.setBackgroundColor(Ui.BACKGROUND);
        LinearLayout content = Ui.column(this);
        int padding = Ui.dp(this, 20);
        content.setPadding(padding, padding, padding, padding);
        content.addView(Ui.text(this, "📖 Reading", 24, Ui.INDIGO, true));
        Ui.gap(content, 18);
        content.addView(Ui.text(this, "Phần đọc truyện đang được chuẩn bị.", 18, Ui.MUTED, false));
        outer.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        outer.addView(AppTabs.create(this, AppTabs.Tab.READING, tab -> AppTabs.navigate(this, tab)));
        outer.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(outer);
        outer.requestApplyInsets();
    }
}
