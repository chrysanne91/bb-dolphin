package vn.bbdolphin.offline;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

public final class StudyGameActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private volatile byte[] dayPage;
    private java.util.Map<Integer, StudySchedule.Slot> schedule;
    private static final String ORIGIN = "https://" + HOST + "/study/";
    private static final String CAMBRIDGE = "https://www.cambridgeenglish.org/exams-and-tests/what-to-expect-on-exam-day/speaking-tests/";
    private static final int MICROPHONE = 20;
    private final DeviceSpeech deviceSpeech = new DeviceSpeech();
    private LessonRepository repository;
    private Lesson.Book book;
    private Curriculum.Topic topic;
    private AudioCoach audio;
    private SemanticGradingClient semanticGrading;
    private WebView browser;
    private Button returnToPath;
    private int day;
    private int activeMic = -1;
    private boolean awaitingPermission, captureOnly;
    private volatile boolean voicesLoaded;
    private volatile String voiceOptions = "[]";
    private File recording;
    private volatile int pageVersion;
    private LearningReport report;
    private long reportTick;
    private boolean reportVisible;
    private final android.os.Handler reportHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable reportTimer = new Runnable() {
        @Override public void run() { recordTime(); reportHandler.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        report = new LearningReport(this);
        try {
            String slug = getIntent().getStringExtra("topic");
            if (slug != null) {
                topic = Curriculum.read(this).stream()
                        .flatMap(chapter -> chapter.topics().stream())
                        .filter(item -> item.slug().equals(slug)).findFirst().orElseThrow();
                book = new Lesson.Book(0, topic.title(), topic.entries().size());
            } else {
                repository = new LessonRepository(this);
                long id = getIntent().getLongExtra("book", -1);
                for (Lesson.Book candidate : repository.books()) {
                    if (candidate.id() == id) {
                        book = candidate;
                        break;
                    }
                }
            }
            if (book == null) throw new IllegalStateException("Missing lesson");
            int selected = saved == null ? getIntent().getIntExtra("day", 1) : saved.getInt("day", 1);
            schedule = StudySchedule.days(book.days());
            day = StudySchedule.select(schedule, selected);
            audio = new AudioCoach(this);
            semanticGrading = new SemanticGradingClient(this);
            buildScreen();
            audio.onVoiceChange(this::updateVoices);
            loadDay();
        } catch (Exception | LinkageError error) {
            showLoadError(error);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void buildScreen() {
        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Ui.BACKGROUND);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        browser = new WebView(this);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setAllowContentAccess(false);
        browser.getSettings().setMediaPlaybackRequiresUserGesture(false);
        browser.addJavascriptInterface(new StudyBridge(), "BBDolphin");
        browser.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request.isForMainFrame() && ORIGIN.equals(request.getUrl().toString()) && dayPage != null) {
                    return new WebResourceResponse("text/html", "UTF-8", new ByteArrayInputStream(dayPage));
                }
                String url = request.getUrl().toString();
                String mascotOrigin = "https://" + HOST + "/mascot/";
                if (!request.isForMainFrame() && url.startsWith(mascotOrigin)) {
                    String name = url.substring(mascotOrigin.length());
                    if (name.matches("dolphin-(practice|result)\\.gif|dolphin-still\\.png")) {
                        try {
                            return new WebResourceResponse(name.endsWith(".gif") ? "image/gif" : "image/png",
                                    null, getAssets().open("study/mascot/" + name));
                        } catch (java.io.IOException ignored) { }
                    }
                }
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                        Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Trang có bridge chỉ nạp nội dung APK. Liên kết tham khảo mở qua trình duyệt hệ thống.
                if (request.isForMainFrame() && CAMBRIDGE.equals(request.getUrl().toString())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl())); }
                    catch (Exception ignored) { Toast.makeText(StudyGameActivity.this, "Không mở được liên kết.", Toast.LENGTH_SHORT).show(); }
                }
                return true;
            }
        });
        page.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1f));
        returnToPath = Ui.button(this, "← Về lộ trình", true, this::finish);
        returnToPath.setVisibility(android.view.View.GONE);
        page.addView(returnToPath);
        setContentView(page);
        page.requestApplyInsets();
    }

    @Override public void onBackPressed() {
        if (returnToPath == null || returnToPath.isShown()) {
            super.onBackPressed();
        } else {
            Toast.makeText(this, "Hoàn thành bài để về lộ trình.", Toast.LENGTH_SHORT).show();
        }
    }

    private String asset(String filename) throws Exception {
        try (InputStream input = getAssets().open("study/" + filename)) {
            return new String(LocalFiles.readAll(input), StandardCharsets.UTF_8);
        }
    }

    private void loadDay() {
        pageVersion++;
        semanticGrading.cancel();
        try {
            JSONArray sentences = new JSONArray();
            StudySchedule.Slot slot = schedule.get(day);
            List<Lesson.Entry> entries = topic == null
                    ? repository.range(book.id(), slot.first(), slot.last()) : topic.entries();
            for (Lesson.Entry entry : entries) {
                sentences.put(new JSONObject().put("id", entry.id()).put("text", entry.english())
                        .put("translation", entry.vietnamese()));
            }
            Object material = topic == null ? book.id() : "roadmap-en-" + topic.slug();
            JSONObject data = new JSONObject().put("material", material).put("day", day)
                    .put("title", book.title()).put("personalSpeaking",topic == null)
                    .put("slot", new JSONObject().put("mode", slot.mode()).put("first", slot.first()).put("last", slot.last()))
                    .put("language", book.language().tag).put("sentences", sentences);
            // Escape dấu mở thẻ để dữ liệu nhập từ PDF không thể đóng thẻ JSON.
            String json = data.toString().replace("<", "\\u003c");
            // WebView offline có thể chặn cả yêu cầu HTTPS đã được chặn nội bộ.
            // Nạp CSS và module đã đóng gói trực tiếp, chỉ chạy script có nonce của trang.
            String nonce = java.util.UUID.randomUUID().toString();
            String lessonScript = topic == null
                    ? asset("study-words.js") + "\n" + asset("study-grading.js") + "\n" + asset("study-game.js")
                    : asset("study-guided.js");
            String script = (asset("study-model.mjs") + "\n" + asset("study-audio.js") + "\n" + lessonScript)
                    .replaceAll("(?m)^import [^\\r\\n]+;\\r?\\n", "")
                    .replaceAll("(?m)^export ", "");
            String policy = "default-src 'none'; img-src 'self'; script-src 'nonce-" + nonce + "'; style-src 'nonce-" + nonce + "'";
            String html = "<!doctype html><html lang=\"vi\"><meta charset=\"UTF-8\">"
                    + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                    + "<meta http-equiv=\"Content-Security-Policy\" content=\"" + policy + "\">"
                    + "<style nonce=\"" + nonce + "\">" + asset("study-game.css")
                    + (topic == null ? "" : asset("study-guided.css")) + "</style>"
                    + "<body class=\"study-app\">" + asset(topic == null ? "controls.html" : "guided.html")
                    + "<script type=\"application/json\" id=\"study-data\">" + json + "</script>"
                    + "<script nonce=\"" + nonce + "\">(async () => {\n" + script + "\n})();</script></body></html>";
            setResult(RESULT_OK, new Intent().putExtra("day", day).putExtra("book", book.id()));
            dayPage = html.getBytes(StandardCharsets.UTF_8);
            browser.loadUrl(ORIGIN);
        } catch (Exception error) {
            showLoadError(error);
        }
    }

    private void showLoadError(Throwable error) {
        android.util.Log.e("BBDolphin", "Cannot open lesson", error);
        new android.app.AlertDialog.Builder(this).setTitle("Chưa mở được bài luyện")
                .setMessage("Bạn có thể quay về lộ trình và chọn lại bài.")
                .setCancelable(false).setPositiveButton("Về lộ trình", (dialog, which) -> finish()).show();
    }

    private void updateVoices() {
        JSONArray list = new JSONArray();
        try {
            for (android.speech.tts.Voice voice : audio.voices(book.language())) {
                list.put(new JSONObject().put("name", voice.getName()).put("voiceURI", voice.getName())
                        .put("lang", voice.getLocale().toLanguageTag()).put("localService", true));
            }
        } catch (Exception ignored) {}
        voiceOptions = list.toString();
        voicesLoaded = true;
        send("window.bbStudyVoicesChanged?.()");
    }

    private void send(String script) {
        if (browser != null && !isFinishing() && !isDestroyed()) browser.evaluateJavascript(script, null);
    }

    private void micEvent(int id, List<String> candidates, String message, boolean finished) {
        if (id != activeMic) return;
        if (finished) activeMic = -1;
        send("window.bbStudyMic?.(" + id + "," + new JSONArray(candidates) + ","
                + JSONObject.quote(message) + "," + finished + ")");
    }

    private void beginCapture(int id) {
        if (id != activeMic) return;
        if (!captureOnly && book.language() != StudyLanguage.EN) {
            deviceSpeech.start(this, book.language(), (candidates, message) -> micEvent(id, candidates, message, true));
            return;
        }
        AudioCoach.Listener listener = new AudioCoach.Listener() {
            @Override public void state(String message) { micEvent(id, Collections.emptyList(), message, false); }
            @Override public void result(String transcript, File file) {
                if (activeMic != id) return;
                recording = file;
                if (captureOnly) {
                    micEvent(id, Collections.emptyList(), "Đã ghi bài nói.", true);
                    return;
                }
                micEvent(id, transcript.isEmpty() ? Collections.emptyList() : Collections.singletonList(transcript),
                        transcript.isEmpty() ? "Chưa nghe được lời nói. Bạn thử lại nhé." : "", true);
            }
            @Override public void error(String message) { micEvent(id, Collections.emptyList(), message, true); }
        };
        if (captureOnly) audio.startReview(listener);
        else audio.start(listener);
    }

    private void cancelCapture() {
        activeMic = -1;
        awaitingPermission = false;
        if (audio != null) audio.stop();
        deviceSpeech.cancel();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != MICROPHONE) return;
        awaitingPermission = false;
        if (activeMic < 0) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) beginCapture(activeMic);
        else micEvent(activeMic, Collections.emptyList(), "Hãy cấp quyền micro để luyện nói.", true);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("day", day);
        super.onSaveInstanceState(state);
    }

    private void recordTime() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (reportVisible && book != null && dayPage != null && !awaitingPermission)
            report.time(topic == null ? "Cá nhân" : "Cambridge", book.title() + " · Bài " + day, now - reportTick);
        reportTick = now;
    }
    @Override protected void onResume() {
        super.onResume(); reportVisible = true;
        reportTick = android.os.SystemClock.elapsedRealtime(); reportHandler.post(reportTimer);
    }
    @Override protected void onPause() {
        recordTime(); reportVisible = false; reportHandler.removeCallbacks(reportTimer);
        if (!awaitingPermission) {
            if (activeMic >= 0) micEvent(activeMic, Collections.emptyList(), "Đã dừng micro.", true);
            cancelCapture();
        }
        if (audio != null) audio.stopPlayback();
        super.onPause();
    }

    @Override protected void onDestroy() {
        reportHandler.removeCallbacks(reportTimer);
        cancelCapture();
        if (audio != null) audio.close();
        if (browser != null) {
            browser.removeJavascriptInterface("BBDolphin");
            browser.destroy();
            browser = null;
        }
        if (repository != null) repository.close();
        if (semanticGrading != null) semanticGrading.close();
        super.onDestroy();
    }

    private final class StudyBridge {
        @JavascriptInterface public void showLessonResult(boolean complete) {
            runOnUiThread(() -> returnToPath.setVisibility(complete ? android.view.View.VISIBLE : android.view.View.GONE));
        }
        @JavascriptInterface public boolean aiConfigured() { return semanticGrading.configured(); }
        @JavascriptInterface public void configureAi() {
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) semanticGrading.configure(StudyGameActivity.this,
                        () -> send("window.bbStudyAiConfigured?.()"));
            });
        }
        @JavascriptInterface public void grade(String payload, int id) {
            int version = pageVersion;
            semanticGrading.grade(payload, result -> runOnUiThread(() -> {
                if (version == pageVersion) send("window.bbStudyGrade?.(" + id + "," + result + ")");
            }));
        }
        @JavascriptInterface public void cancelGrade() { semanticGrading.cancel(); }
        private JSONObject dictionary;
        @JavascriptInterface public synchronized String meaning(String word) {
            try {
                if (dictionary == null) dictionary = new JSONObject(asset("dictionaries/en-vi.json"));
                return dictionary.optString(word, "Chưa tìm thấy nghĩa của từ này trong từ điển offline.");
            } catch (Exception exception) {
                return "Chưa mở được từ điển offline.";
            }
        }
        @JavascriptInterface public boolean voicesReady() { return voicesLoaded; }
        @JavascriptInterface public String voices() { return voiceOptions; }
        @JavascriptInterface public String preferredVoice() { return new LearnerSettings(StudyGameActivity.this).voice(book.language()); }
        @JavascriptInterface public void selectVoice(String name) {
            runOnUiThread(() -> {
                if(name.isEmpty() || audio.voices(book.language()).stream().anyMatch(voice -> voice.getName().equals(name)))
                    new LearnerSettings(StudyGameActivity.this).voice(book.language(),name);
            });
        }
        @JavascriptInterface public void speak(String text, float rate, String voice, int token) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Runnable success = () -> send("window.bbStudyAudio?.(" + token + ",null)");
                Runnable failure = () -> send("window.bbStudyAudio?.(" + token + ","
                        + JSONObject.quote("Chưa phát được giọng đã chọn. Mở phần cài đặt giọng để thử lại.") + ")");
                float speed = Math.max(0.8f, Math.min(rate, 1f));
                if (topic != null && voice.isEmpty()) {
                    audio.stopPlayback();
                    if (audio.playBundledSample(text, speed, success)) return;
                }
                if (!audio.speak(text, speed, book.language(), voice, success, failure)) failure.run();
            });
        }
        @JavascriptInterface public void stopPlayback() { runOnUiThread(audio::stopPlayback); }
        @JavascriptInterface public void listen(int id) { requestCapture(id, false); }
        @JavascriptInterface public void recordSolo(int id) { requestCapture(id, true); }
        private void requestCapture(int id, boolean solo) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                cancelCapture();
                activeMic = id;
                captureOnly = solo;
                recording = null;
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) beginCapture(id);
                else {
                    awaitingPermission = true;
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MICROPHONE);
                }
            });
        }
        @JavascriptInterface public void finishListen(int id) {
            runOnUiThread(() -> {
                if (id != activeMic) return;
                if (captureOnly || book.language() == StudyLanguage.EN) audio.stop();
                else deviceSpeech.stop();
            });
        }
        @JavascriptInterface public void cancelListen(int id) {
            runOnUiThread(() -> { if (id == activeMic) cancelCapture(); });
        }
        @JavascriptInterface public void installVoice() {
            runOnUiThread(() -> {
                try { startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); }
                catch (Exception ignored) { Toast.makeText(StudyGameActivity.this, "Mở cài đặt Android để cài giọng offline.", Toast.LENGTH_LONG).show(); }
            });
        }
        @JavascriptInterface public void replayRecording() {
            runOnUiThread(() -> {
                if (recording != null) audio.play(recording, () -> Toast.makeText(StudyGameActivity.this, "Chưa phát được bản ghi.", Toast.LENGTH_SHORT).show());
                else Toast.makeText(StudyGameActivity.this, "Chưa có bản ghi trong lượt này.", Toast.LENGTH_SHORT).show();
            });
        }
        @JavascriptInterface public void completeDay(int completedDay) {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || completedDay != day) return;
                report.complete((topic == null ? "personal:" + book.id() : "cambridge:" + topic.slug()) + ":" + completedDay);
                if (topic == null) {
                    repository.complete(book.id(), completedDay);
                } else {
                    getSharedPreferences("selection", MODE_PRIVATE).edit()
                            .putBoolean(Curriculum.completedKey(topic.slug()), true).apply();
                }
            });
        }
    }
}
