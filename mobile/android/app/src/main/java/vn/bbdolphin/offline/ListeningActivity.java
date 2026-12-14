package vn.bbdolphin.offline;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ListeningActivity extends Activity {
    private static final int MICROPHONE = 51;
    private static final String[] STAGES = {
        "Nghe có phụ đề Anh – Việt", "Game từ vựng", "Nghe và nhắc lại",
        "Nghe câu hỏi và trả lời", "Nghe không phụ đề và nhắc lại"
    };
    private SharedPreferences progress;
    private List<ListeningLesson.Story> stories = List.of();
    private ListeningLesson.Story story;
    private AudioCoach coach;
    private MediaPlayer player;
    private LinearLayout page, controls, navigation;
    private TextView english, vietnamese, notice, goalStatus;
    private File recording;
    private Button microphone;
    private int stage, position, generation, activeGeneration;
    private boolean passed, heard, recordingNow, permissionPending, visible;
    private long lastTick;
    private DailyStudyGoal dailyGoal;
    private LearningReport report;
    private final Handler handler = new Handler();
    private final Runnable goalTick = new Runnable() {
        @Override public void run() { accrue(); updateGoal(); handler.postDelayed(this, 1000); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        progress = getSharedPreferences("listening", MODE_PRIVATE);
        report = new LearningReport(this);
        dailyGoal = new DailyStudyGoal(progress.getString("goal-day", today()),
                progress.getInt("goal-minutes", 5), progress.getLong("goal-elapsed", 0));
        dailyGoal.add(today(), 0);
        dailyGoal.select(new LearnerSettings(this).dailyMinutes());
        coach = new AudioCoach(this);
        try {
            StudyLanguage selectedLanguage = new LearnerSettings(this).studyLanguage();
            stories = ListeningLesson.forLanguage(ListeningLesson.load(this), selectedLanguage);
            showLibrary();
        } catch (Exception error) {
            android.util.Log.e("BBDolphin", "Cannot load listening lessons", error);
            new android.app.AlertDialog.Builder(this).setMessage("Chưa mở được bài nghe.")
                    .setPositiveButton("Quay lại", (dialog, which) -> finish()).show();
        }
    }

    private String key() { return "story-" + story.id(); }

    private void screen(String title) {
        page = Ui.column(this);
        int padding = Ui.dp(this, 16);
        page.setPadding(padding, padding, padding, padding);
        page.setBackgroundColor(Ui.BACKGROUND);
        page.addView(Ui.text(this, title, 22, Ui.INDIGO, true));
        Ui.gap(page, 12);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        LinearLayout outer = Ui.column(this);
        outer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        outer.addView(AppTabs.create(this, AppTabs.Tab.LISTENING, tab -> AppTabs.navigate(this, tab)));
        outer.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(outer);
        outer.requestApplyInsets();
    }

    private void showLibrary() {
        accrue();
        stop();
        story = null;
        screen("🐬 Lộ trình luyện nghe");
        if (stories.isEmpty()) return;
        page.addView(Ui.text(this, "MP3 và ảnh · học qua 5 bước", 15, Ui.MUTED, false));
        page.addView(Ui.text(this, "Bài mẫu tự biên soạn · Giọng đọc tổng hợp", 13, Ui.MUTED, false));
        goalStatus = Ui.text(this, "", 15, Ui.INDIGO, true);
        page.addView(goalStatus);
        page.addView(Ui.text(this, "Mục tiêu học mỗi ngày", 14, Ui.MUTED, true));
        Spinner selection = new Spinner(this);
        selection.setContentDescription("Mục tiêu học mỗi ngày");
        ArrayAdapter<String> choices = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                java.util.Arrays.stream(DailyStudyGoal.OPTIONS).mapToObj(minutes -> DisplayText.translate(this,minutes + " phút")).toArray(String[]::new));
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selection.setAdapter(choices);
        int selected = 0;
        for (int i = 0; i < DailyStudyGoal.OPTIONS.length; i++) {
            if (DailyStudyGoal.OPTIONS[i] == dailyGoal.minutes()) selected = i;
        }
        selection.setSelection(selected);
        selection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                dailyGoal.select(DailyStudyGoal.OPTIONS[index]);
                new LearnerSettings(ListeningActivity.this).dailyMinutes(dailyGoal.minutes());
                storeGoal();
                updateGoal();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        page.addView(selection, new LinearLayout.LayoutParams(-1, Ui.dp(this, 48)));
        updateGoal();
        for (ListeningLesson.Story item : stories) {
            Ui.gap(page, 12);
            boolean completed = progress.getBoolean("story-" + item.id() + "-complete", false);
            page.addView(Ui.button(this, item.level() + " · " + item.title() + (completed ? " ✓" : ""),
                    true, () -> chooseGoal(item)));
        }
        Ui.gap(page, 16);
        page.addView(Ui.button(this, "← Về lộ trình", false, this::finish));
    }

    private void chooseGoal(ListeningLesson.Story selected) {
        accrue();
        story = selected;
        stage = Math.max(0, Math.min(STAGES.length, progress.getInt(key() + "-stage", 0)));
        position = Math.max(0, progress.getInt(key() + "-position", 0));
        render();
    }

    private int total() {
        return stage == 1 ? story.words().size() : stage == 3 ? story.questions().size() : story.lines().size();
    }

    private void render() {
        stop();
        screen("🐬 " + story.title());
        goalStatus = Ui.text(this, "", 14, Ui.INDIGO, true);
        page.addView(goalStatus);
        updateGoal();
        if (stage == STAGES.length) {
            page.addView(Ui.text(this, "Bạn đã hoàn thành cả 5 bước.", 19, Ui.INDIGO, true));
            page.addView(Ui.button(this, "Học lại", false, () -> { stage = position = 0; save(); render(); }));
            page.addView(Ui.button(this, "Chọn bài nghe", true, this::showLibrary));
            return;
        }
        position = Math.min(position, total() - 1);
        passed = false;
        heard = false;
        recording = null;
        page.addView(Ui.text(this, (stage + 1) + "/5 · " + STAGES[stage],
                18, Ui.INDIGO, true));
        page.addView(Ui.text(this, (position + 1) + "/" + total(), 14, Ui.MUTED, false));
        ImageView scene = new ImageView(this);
        try (var input = getAssets().open("listening/" + story.image())) {
            scene.setImageBitmap(BitmapFactory.decodeStream(input));
        } catch (Exception error) { android.util.Log.w("BBDolphin", "Cannot open listening image", error); }
        scene.setContentDescription(story.title());
        scene.setAdjustViewBounds(true);
        page.addView(scene, new LinearLayout.LayoutParams(-1, Ui.dp(this, stage == 1 ? 100 : 180)));
        // Nội dung câu học giữ nguyên, tách khỏi ngôn ngữ giao diện.
        english = new TextView(this); english.setTextSize(20); english.setTextColor(Ui.INDIGO);
        vietnamese = new TextView(this); vietnamese.setTextSize(16); vietnamese.setTextColor(Ui.MUTED);
        page.addView(english);
        page.addView(vietnamese);
        controls = Ui.column(this);
        notice = Ui.text(this, "", 15, Ui.INDIGO, false);
        page.addView(notice);
        page.addView(controls);
        navigation = Ui.column(this);
        page.addView(navigation);
        if (stage == 1) vocabulary();
        else if (stage == 3) question();
        else sentence();
        page.addView(Ui.button(this, "Lưu và về danh sách bài", false, this::showLibrary));
    }

    private void sentence() {
        ListeningLesson.Line line = story.lines().get(position);
        english.setText(stage == 4 ? "Nghe câu rồi nhắc lại bằng tiếng Anh." : line.english());
        vietnamese.setText(stage == 0 ? line.vietnamese() : "");
        controls.addView(Ui.button(this, stage == 0 ? "▶ Nghe từ câu này" : "🔊 Nghe câu mẫu",
                true, () -> play("line", position, () -> {
                    heard = true;
                    if (stage == 0) {
                        passed = true;
                        if (position + 1 < total()) { position++; save(); render(); playCurrent(); }
                        else showNext();
                    }
                })));
        if (stage != 0) addMicrophone(List.of(line.english()));
        controls.addView(Ui.button(this, "■ Dừng âm thanh", false, this::stopPlayback));
    }

    private void playCurrent() {
        play("line", position, () -> {
            heard = passed = true;
            if (position + 1 < total()) { position++; save(); render(); playCurrent(); }
            else showNext();
        });
    }

    private void vocabulary() {
        ListeningLesson.Word word = story.words().get(position);
        english.setText(word.english());
        vietnamese.setText("Nghe và chọn nghĩa đúng");
        controls.addView(Ui.button(this, "🔊 Nghe từ", true, () -> play("word", position, () -> {})));
        List<ListeningLesson.Word> options = new ArrayList<>(story.words());
        options.remove(word);
        Collections.shuffle(options);
        options = new ArrayList<>(options.subList(0, Math.min(2, options.size())));
        options.add(word);
        Collections.shuffle(options);
        for (ListeningLesson.Word option : options) {
            controls.addView(Ui.button(this, option.meaning(), false, () -> {
                if (passed) return;
                if (word == option) {
                    report.word(word.english());
                    passed = true;
                    notice.setText("Đúng rồi! " + word.english() + " — " + word.meaning());
                    showNext();
                } else notice.setText("Thử lại nhé. Bấm nghe từ rồi chọn nghĩa.");
            }));
        }
    }

    private void question() {
        english.setText("Nghe câu hỏi và trả lời bằng tiếng Anh.");
        controls.addView(Ui.button(this, "🔊 Nghe câu hỏi", true,
                () -> play("question", position, () -> heard = true)));
        controls.addView(Ui.button(this, "Gợi ý nghĩa câu hỏi", false, () -> {
            vietnamese.setText(story.questions().get(position).vietnamese());
        }));
        addMicrophone(story.questions().get(position).answers());
    }

    private void addMicrophone(List<String> answers) {
        microphone = Ui.button(this, "🎙 Thu câu trả lời", true, () -> {
            if (recordingNow) { coach.stop(); microphone.setEnabled(false); return; }
            if (!heard) { notice.setText("Nghe mẫu trước rồi nói nhé."); return; }
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                permissionPending = true;
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MICROPHONE);
                return;
            }
            stopPlayback();
            recordingNow = true;
            microphone.setText("■ Dừng và kiểm tra");
            int token = generation;
            coach.start(new AudioCoach.Listener() {
                @Override public void state(String message) {
                    if (token == generation) notice.setText(message);
                }
                @Override public void result(String transcript, File file) {
                    if (token != generation) return;
                    recordingNow = false;
                    microphone.setEnabled(true);
                    microphone.setText("🎙 Thu lại");
                    recording = file;
                    int score = answers.stream().mapToInt(answer -> SpeechScore.compare(answer, transcript)).max().orElse(0);
                    if (!transcript.isBlank()) report.score(score);
                    passed = score >= 80;
                    notice.setText(transcript.isBlank() ? "Chưa nhận ra lời nói. Hãy thử lại."
                            : "Máy nghe được: " + transcript + "\nKhớp từ " + score + "%"
                            + (passed ? "\nBạn làm được rồi!" : "\nNghe lại mẫu và thử thêm nhé."));
                    if (!passed && !transcript.isBlank() && stage != 4) english.setText(answers.get(0));
                    if (passed) showNext();
                }
                @Override public void error(String message) {
                    if (token != generation) return;
                    recordingNow = false;
                    microphone.setEnabled(true);
                    microphone.setText("🎙 Thu lại");
                    notice.setText(message);
                }
            });
        });
        controls.addView(microphone);
        controls.addView(Ui.button(this, "Nghe lại bản thu", false, () -> {
            if (recording == null) { notice.setText("Thu một câu trước nhé."); return; }
            stopPlayback();
            coach.play(recording, () -> notice.setText("Chưa phát được bản thu."));
        }));
        controls.addView(Ui.button(this, "Khớp từ được tính thế nào?", false, () ->
                notice.setText("Điểm so sánh từ và thứ tự trong lời nhận dạng. Bạn cần đạt 80% để sang câu tiếp theo.")));
    }

    private void showNext() {
        navigation.removeAllViews();
        navigation.addView(Ui.button(this, "Tiếp theo →", true, () -> {
            if (!passed || recordingNow) return;
            if (++position >= total()) { position = 0; stage++; }
            save();
            render();
        }));
    }

    private void play(String kind, int index, Runnable done) {
        if (recordingNow) { notice.setText("Dừng thu âm trước khi nghe mẫu."); return; }
        stopPlayback();
        int token = activeGeneration;
        try {
            var asset = getAssets().openFd("listening/" + story.id() + "-" + kind + "-" + index + ".mp3");
            MediaPlayer sample = new MediaPlayer();
            player = sample;
            try (asset) { sample.setDataSource(asset.getFileDescriptor(), asset.getStartOffset(), asset.getLength()); }
            sample.setOnCompletionListener(media -> {
                if (token == activeGeneration) { stopPlayback(); done.run(); }
            });
            sample.setOnErrorListener((media, what, extra) -> {
                if (token == activeGeneration) { stopPlayback(); notice.setText("Chưa phát được audio. Bấm nghe để thử lại."); }
                return true;
            });
            sample.prepare();
            sample.start();
        } catch (Exception error) {
            stopPlayback();
            notice.setText("Chưa mở được audio của câu này.");
        }
    }

    private void save() {
        if (stage == STAGES.length) report.complete("listening:" + story.id());
        progress.edit().putInt(key() + "-stage", stage).putInt(key() + "-position", position)
                .putBoolean(key() + "-complete", stage == STAGES.length).apply();
    }

    private void updateGoal() {
        if (goalStatus == null || dailyGoal == null) return;
        long seconds = (dailyGoal.remaining() + 999) / 1000;
        goalStatus.setText(dailyGoal.complete()
                ? "✓ Đã hoàn thành mục tiêu " + dailyGoal.minutes() + " phút hôm nay · có thể học thêm"
                : "Mục tiêu " + dailyGoal.minutes() + " phút · còn " + seconds / 60 + " phút " + seconds % 60 + " giây");
    }

    private static String today() { return java.time.LocalDate.now().toString(); }

    private void accrue() {
        if (dailyGoal == null) return;
        long now = SystemClock.elapsedRealtime();
        // Cộng dồn qua các bài, dừng tính khi ở danh sách, cấp quyền hoặc chạy nền.
        long duration = visible && story != null && stage < STAGES.length && !permissionPending
                ? now - lastTick : 0;
        dailyGoal.add(today(), duration);
        dailyGoal.select(new LearnerSettings(this).dailyMinutes());
        if (duration > 0) report.listeningHistory(story.title(), duration);
        lastTick = now;
        storeGoal();
    }

    private void storeGoal() {
        report.listeningGoal(dailyGoal.day(), dailyGoal.minutes(), dailyGoal.elapsed());
        progress.edit().putString("goal-day", dailyGoal.day()).putInt("goal-minutes", dailyGoal.minutes())
                .putLong("goal-elapsed", dailyGoal.elapsed()).apply();
    }

    private void stopPlayback() {
        activeGeneration++;
        if (player != null) { player.release(); player = null; }
        if (coach != null) coach.stopPlayback();
    }

    private void stop() {
        generation++;
        recordingNow = false;
        if (coach != null) coach.stop();
        stopPlayback();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != MICROPHONE) return;
        permissionPending = false;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) microphone.performClick();
        else notice.setText("Cần quyền micro để luyện nghe nói.");
    }

    @Override protected void onResume() {
        super.onResume();
        visible = true;
        lastTick = SystemClock.elapsedRealtime();
        handler.post(goalTick);
    }

    @Override protected void onPause() {
        accrue();
        visible = false;
        handler.removeCallbacks(goalTick);
        if (!permissionPending) {
            stop();
            if (microphone != null) { microphone.setEnabled(true); microphone.setText("🎙 Thu câu trả lời"); }
        }
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (story != null) showLibrary(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        stop();
        handler.removeCallbacks(goalTick);
        coach.close();
        super.onDestroy();
    }
}
