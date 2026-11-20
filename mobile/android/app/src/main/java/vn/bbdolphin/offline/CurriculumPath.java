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
        header.setBackground(Ui.background(Color.rgb(0, 87, 68), 22, context));
        LinearLayout row = Ui.row(context);
        Ui.weighted(row, Ui.text(context, "Cambridge\nLộ trình tiếng Anh", 22, Color.WHITE, true));
        Bitmap dolphin = null;
        try (var input = context.getAssets().open("study/mascot/dolphin-still.png")) {
            dolphin = BitmapFactory.decodeStream(input);
        } catch (java.io.IOException ignored) { }
        ImageView mascot = dolphinImage(context, dolphin);
        row.addView(mascot, new LinearLayout.LayoutParams(Ui.dp(context, 82), Ui.dp(context, 76)));
        header.addView(row);
        if(context instanceof android.app.Activity activity) {
            LinearLayout actions=Ui.row(context);
            Ui.weighted(actions,Ui.button(context,"👥 Gia sư",false,
                    () -> TutorPicker.show(activity,StudyLanguage.EN,() -> {})));
            Ui.weighted(actions,Ui.button(context,"🎙 Nói",true,
                    () -> AppTabs.navigate(activity,AppTabs.Tab.PERSONAL)));
            header.addView(actions);
        }
        page.addView(header);
        page.addView(Ui.button(context,"🎓 Học thử Level 1 · Chiếc thẻ đầu tiên",true,() ->
                context.startActivity(new android.content.Intent(context,StudyGameActivity.class).putExtra("pilot",true))));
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
        Bitmap badgeMascot = dolphin;
        // Chỉ dựng chặng đang xem để tránh tạo 373 nút khi mở màn hình.
        chapterPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                progress.edit().putInt(CHAPTER_KEY, index).apply();
                renderChapter(context, chapterView, chapters.get(index), progress, badgeMascot, open);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private static void renderChapter(Context context, LinearLayout page, Curriculum.Chapter chapter,
                                      SharedPreferences progress, Bitmap dolphin, Consumer<String> open) {
        page.removeAllViews();
        PathColumn stops = new PathColumn(context);
        page.addView(stops, new LinearLayout.LayoutParams(-1, -2));
        for (int index = 0; index < chapter.topics().size(); index++) {
            Curriculum.Topic topic = chapter.topics().get(index);
            boolean completed = progress.getBoolean(Curriculum.completedKey(topic.slug()), false);
            addStop(context, stops, topic, completed, index, dolphin, open);
        }
    }

    private static ImageView dolphinImage(Context context, Bitmap dolphin) {
        ImageView image = new ImageView(context);
        image.setImageBitmap(dolphin);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private static void addStop(Context context, LinearLayout page, Curriculum.Topic topic,
                                boolean completed, int index, Bitmap dolphin, Consumer<String> open) {
        LinearLayout stop = Ui.column(context);
        stop.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams location = new LinearLayout.LayoutParams(Ui.dp(context, 145), -2);
        location.gravity = switch (index % 4) {
            case 1 -> Gravity.RIGHT;
            case 3 -> Gravity.LEFT;
            default -> Gravity.CENTER_HORIZONTAL;
        };
        // Điểm học lệch hai bên để người học nhìn được thứ tự theo chiều dọc.
        location.setMargins(Ui.dp(context, 12), 0, Ui.dp(context, 12), Ui.dp(context, 20));
        Button badge = Ui.button(context, topic.icon() + (completed ? " ✓" : ""), true, () -> open.accept(topic.slug()));
        boolean available = !topic.entries().isEmpty();
        badge.setEnabled(available);
        badge.setTextSize(25);
        badge.setContentDescription(topic.title() + (completed ? ", đã hoàn thành" : available ? "" : ", chưa có bài luyện"));
        int color = !available ? Ui.MUTED : completed ? Ui.INDIGO
                : index % 2 == 0 ? Color.rgb(0, 112, 101) : Color.rgb(131, 89, 51);
        badge.setBackground(Ui.background(color, 28, context));
        FrameLayout badgeFrame = new FrameLayout(context);
        badgeFrame.addView(badge, new FrameLayout.LayoutParams(-1, -1));
        ImageView badgeDolphin = dolphinImage(context, dolphin);
        badgeFrame.addView(badgeDolphin, new FrameLayout.LayoutParams(
                Ui.dp(context, 24), Ui.dp(context, 24), Gravity.BOTTOM | Gravity.START));
        stop.addView(badgeFrame, new LinearLayout.LayoutParams(Ui.dp(context, 66), Ui.dp(context, 62)));
        TextView label = Ui.text(context, topic.title(), 14, Color.rgb(22, 61, 56), true);
        label.setGravity(Gravity.CENTER);
        stop.addView(label);
        if (!available) stop.addView(Ui.text(context, "Chưa có bài luyện", 12, Ui.MUTED, false));
        page.addView(stop, location);
    }

    private static final class PathColumn extends LinearLayout {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path line = new android.graphics.Path();

        PathColumn(Context context) {
            super(context);
            setOrientation(VERTICAL);
            paint.setColor(Color.rgb(161, 204, 194));
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(context, 3));
        }

        @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
            line.rewind();
            float previousX = 0, previousY = 0;
            for (int index = 0; index < getChildCount(); index++) {
                LinearLayout stop = (LinearLayout) getChildAt(index);
                float x = stop.getX() + stop.getWidth() / 2f;
                float y = stop.getY() + stop.getChildAt(0).getHeight() / 2f;
                float middle = (previousY + y) / 2f;
                if (index == 0) line.moveTo(x, y);
                else line.cubicTo(previousX, middle, x, middle, x, y);
                previousX = x;
                previousY = y;
            }
            canvas.drawPath(line, paint);
            super.dispatchDraw(canvas);
        }
    }

    private CurriculumPath() {}
}
