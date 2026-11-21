package vn.bbdolphin.offline;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;

final class CurriculumPath {
    private static final String CHAPTER_KEY = "curriculum-selected-chapter";

    static void render(Context context, LinearLayout page, List<Curriculum.Chapter> chapters,
                       SharedPreferences progress, Consumer<String> open) {
        LinearLayout header = Ui.card(context);
        header.setBackground(Ui.background(Color.rgb(229,247,250), 20, context));
        header.setPadding(Ui.dp(context,12),Ui.dp(context,10),Ui.dp(context,12),Ui.dp(context,10));
        LinearLayout row = Ui.row(context);
        Ui.weighted(row, Ui.text(context, "Lộ trình Cambridge", 20, Color.rgb(18,66,83), true));
        ImageView mascot = new ImageView(context);
        mascot.setImageResource(R.drawable.roadmap_dolphin);
        mascot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(mascot, new LinearLayout.LayoutParams(Ui.dp(context, 52), Ui.dp(context, 48)));
        header.addView(row);
        if(context instanceof android.app.Activity activity) {
            LinearLayout actions=Ui.row(context);
            Ui.weighted(actions,Ui.button(context,"Gia sư",false,
                    () -> TutorPicker.show(activity,StudyLanguage.EN,() -> {})));
            Ui.weighted(actions,Ui.button(context,"Nói",true,
                    () -> AppTabs.navigate(activity,AppTabs.Tab.PERSONAL)));
            Ui.weighted(actions,Ui.button(context,"Bài mẫu",false,() ->
                    context.startActivity(new android.content.Intent(context,StudyGameActivity.class).putExtra("pilot",true))));
            header.addView(actions);
        }
        page.addView(header);
        Ui.gap(page,12);
        if (chapters.isEmpty()) {
            page.addView(Ui.text(context, "Chưa mở được giáo trình tiếng Anh.", 16, Ui.MUTED, true));
            return;
        }

        String[] labels = chapters.stream()
                .map(chapter -> DisplayText.translate(context,chapter.title() + " (" + chapter.topics().size() + " bài)"))
                .toArray(String[]::new);
        Spinner chapterPicker = new Spinner(context);
        chapterPicker.setContentDescription("Chọn chặng học");
        ArrayAdapter<String> choices = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, labels);
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        chapterPicker.setAdapter(choices);
        int saved = progress.getInt(CHAPTER_KEY, 0);
        chapterPicker.setSelection(Math.max(0, Math.min(saved, chapters.size() - 1)));
        page.addView(chapterPicker, new LinearLayout.LayoutParams(-1, Ui.dp(context, 48)));
        Ui.gap(page, 12);
        LinearLayout chapterView = Ui.column(context);
        page.addView(chapterView);
        // Chỉ dựng chặng đang xem để tránh tạo 373 nút khi mở màn hình.
        chapterPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                progress.edit().putInt(CHAPTER_KEY, index).apply();
                renderChapter(context, chapterView, chapters.get(index), progress, open);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private static void renderChapter(Context context, LinearLayout page, Curriculum.Chapter chapter,
                                      SharedPreferences progress, Consumer<String> open) {
        page.removeAllViews();
        RoadmapTrack track = new RoadmapTrack(context);
        page.addView(track, new LinearLayout.LayoutParams(-1, -2));
        int completed=0;
        for (int index=0;index<chapter.topics().size();index++) {
            Curriculum.Topic topic=chapter.topics().get(index);
            boolean done=progress.getBoolean(Curriculum.completedKey(topic.slug()),false);
            if(done)completed++;
            track.addLesson(topic,done,index,open);
        }
        LinearLayout progressCard=Ui.card(context);
        progressCard.setPadding(Ui.dp(context,14),Ui.dp(context,10),Ui.dp(context,14),Ui.dp(context,10));
        int percent=chapter.topics().isEmpty()?0:completed*100/chapter.topics().size();
        progressCard.addView(Ui.text(context,"Tiến độ: "+percent+"%  ·  "+completed+" / "+chapter.topics().size()+" bài",14,Color.rgb(18,66,83),true));
        android.widget.ProgressBar bar=new android.widget.ProgressBar(context,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(1,chapter.topics().size()));bar.setProgress(completed);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(32,166,194)));
        progressCard.addView(bar,new LinearLayout.LayoutParams(-1,Ui.dp(context,12)));
        page.addView(progressCard,0);
    }

    private CurriculumPath() {}
}
