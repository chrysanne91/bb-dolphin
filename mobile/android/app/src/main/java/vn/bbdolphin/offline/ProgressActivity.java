package vn.bbdolphin.offline;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.ProgressBar;
import java.time.LocalDate;

public final class ProgressActivity extends Activity {
    private LearningReport report;
    private LinearLayout page;
    private LinearLayout historyList;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        report = new LearningReport(this);
        var listening = getSharedPreferences("listening", MODE_PRIVATE);
        new LearnerSettings(this).dailyMinutes();
        String date = listening.getString("goal-day", LocalDate.now().toString());
        report.listeningGoal(date, listening.getInt("goal-minutes", 5), listening.getLong("goal-elapsed", 0));
        LinearLayout outer = Ui.column(this);
        outer.setBackgroundColor(Ui.BACKGROUND);
        ScrollView scroll = new ScrollView(this);
        page = Ui.column(this);
        int pad = Ui.dp(this, 16); page.setPadding(pad, pad, pad, pad);
        scroll.addView(page);
        outer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        outer.addView(AppTabs.create(this, AppTabs.Tab.PROGRESS, tab -> AppTabs.navigate(this, tab)));
        outer.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(outer); outer.requestApplyInsets();
        page.addView(Ui.text(this, "Tiến trình học tập", 25, Ui.INDIGO, true));
        page.addView(Ui.text(this, "Báo cáo trên thiết bị này · cập nhật sau mỗi lượt học", 13, Ui.MUTED, false));
        feedback(); vocabulary(); streak(); time(); results(); history(false);
    }

    private void heading(String title) {
        Ui.gap(page, 18); page.addView(Ui.text(this, title, 20, Ui.INDIGO, true)); Ui.gap(page, 10);
    }
    private void feedback() {
        heading("Trung tâm phản hồi");
        LinearLayout row = Ui.row(this);
        Ui.weighted(row, feedbackCard("📚 Lỗi ngữ pháp", "Chưa có dữ liệu", Color.rgb(0,157,168)));
        Ui.weighted(row, feedbackCard("💡 Gợi ý diễn đạt", "Chưa có dữ liệu", Color.rgb(87,135,32)));
        page.addView(row);
        page.addView(feedbackCard("🎙 Luyện nói cần thử lại", report.retries() + " lượt", Color.rgb(91,69,174)));
        page.addView(Ui.text(this, "Dựa trên độ khớp từ dưới 80%; chưa phải điểm phát âm hoặc đánh giá ngữ pháp.", 13, Ui.MUTED, false));
    }
    private LinearLayout feedbackCard(String title, String value, int color) {
        LinearLayout card = Ui.card(this); card.setBackground(Ui.background(color, 18, this));
        card.addView(Ui.text(this, title, 15, Color.WHITE, true));
        card.addView(Ui.text(this, value, 20, Color.WHITE, true));
        return card;
    }
    private void vocabulary() {
        heading("Luyện từ vựng");
        LinearLayout card = Ui.card(this);
        java.util.Set<String> words = new java.util.HashSet<>();
        try { for (var story : ListeningLesson.load(this)) for (var word : story.words()) words.add(word.english().toLowerCase(java.util.Locale.ROOT)); }
        catch (Exception ignored) { }
        int learned = (int) words.stream().filter(report::learned).count();
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(1, words.size())); bar.setProgress(learned); card.addView(bar);
        card.addView(Ui.text(this, "Đã trả lời đúng: " + learned + " từ\nTừ sắp học: " + (words.size() - learned), 17, Ui.INDIGO, true));
        card.addView(Ui.text(this, "Thống kê từ game từ vựng trong lộ trình Nghe.", 13, Ui.MUTED, false));
        page.addView(card);
    }
    private void streak() {
        heading("Số ngày liên tục của bạn");
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "🔥 Chuỗi hiện tại: " + report.currentStreak() + " ngày", 18, Ui.INDIGO, true));
        card.addView(Ui.text(this, "🏅 Chuỗi dài nhất: " + report.longestStreak() + " ngày", 17, Ui.MUTED, true));
        Ui.gap(card, 12);
        LinearLayout week = Ui.row(this);
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String label = dayLabel(date) + "\n" + (report.achieved(date) ? "🔥" : "○");
            var text = Ui.text(this, label, 12, report.achieved(date) ? Ui.INDIGO : Ui.MUTED, true);
            text.setGravity(Gravity.CENTER); Ui.weighted(week, text);
        }
        card.addView(week);
        card.addView(Ui.text(this, "Đủ thời lượng mục tiêu ngày mới tính vào chuỗi. Mặc định 5 phút.", 13, Ui.MUTED, false));
        page.addView(card);
    }
    private void time() {
        heading("Thời gian học");
        LinearLayout card = Ui.card(this); LocalDate today = LocalDate.now();
        long weekTotal = 0, max = 60_000;
        for (int i = 0; i < 7; i++) { long value = report.duration(today.minusDays(i)); weekTotal += value; max = Math.max(max, value); }
        card.addView(Ui.text(this, "Tổng: " + duration(report.total()) + "\nTB ngày (7 ngày): " + duration(weekTotal / 7)
                + "\nHôm nay: " + duration(report.duration(today)) + " / " + report.goal(today) + " phút", 17, Ui.INDIGO, true));
        Ui.gap(card, 16); LinearLayout chart = Ui.row(this); chart.setGravity(Gravity.BOTTOM);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i); long value = report.duration(date);
            LinearLayout column = Ui.column(this); column.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            column.addView(Ui.text(this, String.valueOf(value / 60_000), 11, Ui.INDIGO, true));
            android.view.View bar = new android.view.View(this); bar.setBackground(Ui.background(Ui.INDIGO, 4, this));
            column.addView(bar, new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, Math.max(2, (int)(90 * value / max)))));
            column.addView(Ui.text(this, dayLabel(date), 11, Ui.MUTED, false));
            column.setContentDescription(date + ": " + duration(value));
            chart.addView(column, new LinearLayout.LayoutParams(0, Ui.dp(this, 130), 1));
        }
        card.addView(chart); card.addView(Ui.text(this, "7 ngày gần nhất · đơn vị phút", 12, Ui.MUTED, false)); page.addView(card);
    }
    private void results() {
        heading("Kết quả học tập"); LinearLayout card = Ui.card(this);
        int cambridge = 0;
        for (var entry : getSharedPreferences("selection", MODE_PRIVATE).getAll().entrySet())
            if (entry.getKey().startsWith("curriculum-completed-") && Boolean.TRUE.equals(entry.getValue())) cambridge++;
        int listening = 0;
        for (var entry : getSharedPreferences("listening", MODE_PRIVATE).getAll().entrySet())
            if (entry.getKey().startsWith("story-") && entry.getKey().endsWith("-complete") && Boolean.TRUE.equals(entry.getValue())) listening++;
        card.addView(Ui.text(this, "Cambridge: " + cambridge + " bài hoàn thành\nNghe: " + listening + " bài hoàn thành\nLượt hoàn thành mới ghi nhận: " + report.completed(), 17, Ui.INDIGO, true));
        card.addView(Ui.text(this, report.attempts() == 0 ? "Chưa có điểm luyện nói." : "Khớp từ trung bình: " + report.averageScore() + "% · " + report.attempts() + " lượt nói", 16, Ui.MUTED, false));
        page.addView(card);
    }
    private void history(boolean all) {
        if (historyList == null) {
            heading("Bài học gần đây"); historyList = Ui.card(this); page.addView(historyList);
        }
        LinearLayout list = historyList; list.removeAllViews();
        var history = report.history();
        if (history.isEmpty()) list.addView(Ui.text(this, "Chưa có lịch sử. Bắt đầu một bài học để ghi nhận tiến trình.", 16, Ui.MUTED, false));
        for (int i = 0; i < (all ? history.size() : Math.min(5, history.size())); i++) {
            var item = history.get(i);
            String date = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(new java.util.Date(item.optLong("at")));
            list.addView(Ui.text(this, item.optString("title"), 17, Ui.INDIGO, true));
            list.addView(Ui.text(this, item.optString("path") + " · " + duration(item.optLong("time")) + "\nGần nhất: " + date, 13, Ui.MUTED, false)); Ui.gap(list, 12);
        }
        if (!all && history.size() > 5) list.addView(Ui.button(this, "Xem tất cả", false, () -> {
            history(true);
        }));
        list.addView(Ui.text(this, "Thời gian và lịch sử chi tiết được ghi từ bản cập nhật này; dữ liệu cũ không có ngày học sẽ không được suy đoán.", 12, Ui.MUTED, false));
    }
    private static String dayLabel(LocalDate date) { return date.getDayOfWeek().getValue() == 7 ? "CN" : "T" + (date.getDayOfWeek().getValue() + 1); }
    private static String duration(long millis) { long seconds = millis / 1000; return seconds / 60 + " phút " + seconds % 60 + " giây"; }
}
