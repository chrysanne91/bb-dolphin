package vn.bbdolphin.offline;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;

final class CurriculumPath {
    private static final String CHAPTER_KEY = "curriculum-selected-chapter";

    static void render(Context context, LinearLayout page, List<Curriculum.Chapter> chapters,
                       SharedPreferences progress, Consumer<String> open) {
        RoadmapTrack track = new RoadmapTrack(context);
        page.addView(track, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout header = Ui.column(context);
        header.setPadding(Ui.dp(context, 14), Ui.dp(context, 10), Ui.dp(context, 14), Ui.dp(context, 10));
        header.setBackground(Ui.background(Color.argb(232, 229, 247, 250), 18, context));
        LinearLayout titleRow = Ui.row(context);
        Ui.weighted(titleRow, Ui.text(context, "Lộ trình Cambridge", 20, Color.rgb(18, 66, 83), true));
        MascotView mascot = new MascotView(context, "practice");
        titleRow.addView(mascot, new LinearLayout.LayoutParams(Ui.dp(context, 56), Ui.dp(context, 48)));
        header.addView(titleRow);

        if (context instanceof android.app.Activity activity) {
            LinearLayout actions = Ui.row(context);
            addAction(actions, context, "Luyện tập", Color.rgb(0, 132, 118),
                    () -> AppTabs.navigate(activity, AppTabs.Tab.PRACTICE));
            addAction(actions, context, "Nói", Color.rgb(35, 122, 161),
                    () -> AppTabs.navigate(activity, AppTabs.Tab.PERSONAL));
            addAction(actions, context, "Bài mẫu", Color.rgb(90, 101, 139),
                    () -> context.startActivity(new android.content.Intent(context, StudyGameActivity.class)
                            .putExtra("pilot", true)));
            header.addView(actions);
        }
        track.addChrome(header);

        if (chapters.isEmpty()) {
            TextView empty = Ui.text(context, "Chưa mở được giáo trình tiếng Anh.", 16, Color.WHITE, true);
            empty.setPadding(Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 12));
            track.addChrome(empty);
            return;
        }

        String[] labels = chapters.stream()
                .map(chapter -> DisplayText.translate(context, chapter.title() + " (" + chapter.topics().size() + " bài)"))
                .toArray(String[]::new);
        Spinner chapterPicker = new Spinner(context);
        chapterPicker.setContentDescription("Chọn chặng học");
        chapterPicker.setBackground(Ui.background(Color.argb(232, 255, 255, 255), 14, context));
        chapterPicker.setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 12), 0);
        ArrayAdapter<String> choices = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, labels);
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        chapterPicker.setAdapter(choices);
        int saved = progress.getInt(CHAPTER_KEY, 0);
        chapterPicker.setSelection(Math.max(0, Math.min(saved, chapters.size() - 1)));
        LinearLayout.LayoutParams pickerParams = new LinearLayout.LayoutParams(-1, Ui.dp(context, 48));
        pickerParams.topMargin = Ui.dp(context, 10);
        track.addChrome(chapterPicker, pickerParams);

        LinearLayout progressCard = Ui.column(context);
        progressCard.setPadding(Ui.dp(context, 14), Ui.dp(context, 8), Ui.dp(context, 14), Ui.dp(context, 8));
        progressCard.setBackground(Ui.background(Color.argb(235, 255, 255, 255), 14, context));
        TextView progressLabel = Ui.text(context, "", 14, Color.rgb(18, 66, 83), true);
        progressCard.addView(progressLabel);
        ProgressBar progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(32, 166, 194)));
        progressCard.addView(progressBar, new LinearLayout.LayoutParams(-1, Ui.dp(context, 10)));
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, -2);
        progressParams.topMargin = Ui.dp(context, 8);
        track.addChrome(progressCard, progressParams);

        chapterPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                progress.edit().putInt(CHAPTER_KEY, index).apply();
                renderChapter(context, track, chapters.get(index), progress, progressLabel, progressBar, open);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private static void addAction(LinearLayout row, Context context, String label, int color, Runnable action) {
        TextView chip = Ui.text(context, label, 13, color, true);
        chip.setGravity(Gravity.CENTER);
        chip.setMinHeight(Ui.dp(context, 38));
        chip.setPadding(Ui.dp(context, 8), 0, Ui.dp(context, 8), 0);
        chip.setBackground(Ui.background(Color.argb(220, 255, 255, 255), 12, context));
        chip.setOnClickListener(view -> action.run());
        Ui.weighted(row, chip);
    }

    private static void renderChapter(Context context, RoadmapTrack track, Curriculum.Chapter chapter,
                                      SharedPreferences progress, TextView progressLabel, ProgressBar progressBar,
                                      Consumer<String> open) {
        track.clearLessons();
        int completed = 0;
        for (int index = 0; index < chapter.topics().size(); index++) {
            Curriculum.Topic topic = chapter.topics().get(index);
            boolean done = progress.getBoolean(Curriculum.completedKey(topic.slug()), false);
            if (done) completed++;
            track.addLesson(topic, done, index, open);
        }
        int total = chapter.topics().size();
        int percent = total == 0 ? 0 : completed * 100 / total;
        progressLabel.setText("Tiến độ: " + percent + "%  ·  " + completed + " / " + total + " bài");
        progressBar.setMax(Math.max(1, total));
        progressBar.setProgress(completed);
    }

    private CurriculumPath() {}
}
