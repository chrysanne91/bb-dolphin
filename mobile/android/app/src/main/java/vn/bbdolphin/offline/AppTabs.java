package vn.bbdolphin.offline;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;

final class AppTabs {
    enum Tab {
        HOME("⌂", "Trang chủ"), PERSONAL("🎙", "Cá nhân"),
        READING("📖", "Reading"), LISTENING("🎧", "Nghe"), PROGRESS("▥", "Tiến trình"), PROFILE("●", "Hồ sơ");

        final String icon, label;
        Tab(String icon, String label) { this.icon = icon; this.label = label; }
    }

    static LinearLayout create(Activity activity, Tab selected, Consumer<Tab> choose) {
        LinearLayout tabs = Ui.row(activity);
        tabs.setBackgroundColor(Color.WHITE);
        tabs.setPadding(Ui.dp(activity, 6), Ui.dp(activity, 5), Ui.dp(activity, 6), Ui.dp(activity, 5));
        for (Tab tab : Tab.values()) {
            boolean active = tab == selected;
            LinearLayout item = Ui.column(activity);
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(Ui.dp(activity, 72));
            item.setBackground(Ui.background(active ? Color.rgb(229, 246, 239) : Color.WHITE, 12, activity));
            TextView icon = Ui.text(activity, tab.icon, 23, active ? Ui.INDIGO : Ui.MUTED, true);
            TextView label = Ui.text(activity, tab.label, 11, active ? Ui.INDIGO : Ui.MUTED, active);
            label.setGravity(Gravity.CENTER); label.setMinLines(2); label.setMaxLines(2);
            item.addView(icon);
            item.addView(label);
            item.setContentDescription(DisplayText.translate(activity,tab.label));
            item.setSelected(active);
            item.setFocusable(true);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            item.setOnClickListener(view -> { if (!active) choose.accept(tab); });
            Ui.weighted(tabs, item);
        }
        return tabs;
    }

    static void navigate(Activity activity, Tab tab) {
        Class<? extends Activity> target = switch (tab) {
            case HOME, PERSONAL -> MainActivity.class;
            case READING -> ReadingActivity.class;
            case LISTENING -> ListeningActivity.class;
            case PROGRESS -> ProgressActivity.class;
            case PROFILE -> ProfileActivity.class;
        };
        // Tái sử dụng màn hình đích để đổi tab không chồng nhiều bản activity.
        Intent intent = new Intent(activity, target).putExtra("personal", tab == Tab.PERSONAL)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        if (!(activity instanceof MainActivity)) activity.finish();
    }

    private AppTabs() {}
}
