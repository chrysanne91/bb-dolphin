package vn.bbdolphin.offline;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.net.Uri;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.vosk.Model;
import org.vosk.Recognizer;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class OfflineDeviceTest {
    private Context context() { return InstrumentationRegistry.getInstrumentation().getTargetContext(); }

    @Test public void apkHasNoInternetPermissionAndSeedsLessons() throws Exception {
        Context context = context();
        assertEquals(PackageManager.PERMISSION_DENIED, context.checkSelfPermission("android.permission.INTERNET"));
        try (LessonRepository repository = new LessonRepository(context)) {
            repository.seed();
            Lesson.Book book = repository.books().stream().filter(b -> b.count() == 688).findFirst().orElseThrow();
            assertEquals(69, book.days()); assertEquals(10, repository.day(book.id(), 1).size());
            assertEquals(8, repository.day(book.id(), 69).size());
            repository.complete(book.id(), 3); assertTrue(repository.completed(book.id()).contains(3));
        }
    }
    @Test public void bundledAudioCanPlayWithoutPhoneVoiceOrNetwork() throws Exception {
        byte[] audio;
        try (var input = context().getAssets().open("audio/" + sampleName())) { audio = LocalFiles.readAll(input); }
        File file = new File(context().getCacheDir(), "audio-test.wav");
        try (FileOutputStream output = new FileOutputStream(file)) { output.write(audio); }
        MediaPlayer player = new MediaPlayer();
        try { player.setDataSource(file.getAbsolutePath()); player.prepare(); assertTrue(player.getDuration() > 500); }
        finally { player.release(); }
    }
    @Test public void offlineModelRecognizesBundledSpeech() throws Exception {
        byte[] wav;
        try (var input = context().getAssets().open("audio/" + sampleName())) { wav = LocalFiles.readAll(input); }
        int offset = 12, start = 0, length = 0;
        while (offset + 8 <= wav.length) {
            String type = new String(wav, offset, 4, StandardCharsets.US_ASCII);
            int size = (wav[offset+4]&255) | ((wav[offset+5]&255)<<8) | ((wav[offset+6]&255)<<16) | ((wav[offset+7]&255)<<24);
            if (type.equals("data")) { start = offset + 8; length = size; break; }
            offset += 8 + size + (size % 2);
        }
        assertTrue(length > 0);
        byte[] pcm16 = new byte[length * 2];
        for (int i = 0; i < length; i++) { int value = ((wav[start+i]&255) - 128) << 8; pcm16[i*2]=(byte)value; pcm16[i*2+1]=(byte)(value>>8); }
        try (Model model = OfflineSpeechModel.open(context()); Recognizer recognizer = new Recognizer(model,16000f)) {
            recognizer.acceptWaveForm(pcm16, pcm16.length);
            String text = new JSONObject(recognizer.getFinalResult()).optString("text");
            assertFalse("No offline transcript", text.isEmpty());
        }
    }
    @Test public void userPdfIsReadByBundledOcrOnDevice() throws Exception {
        Context target = context(); Context tests = InstrumentationRegistry.getInstrumentation().getContext();
        File file = new File(target.getCacheDir(), "user-scan.pdf");
        try (var input = tests.getAssets().open("scan-page.pdf"); FileOutputStream output = new FileOutputStream(file)) { output.write(LocalFiles.readAll(input)); }
        SharedPreferences state = target.getSharedPreferences("import",Context.MODE_PRIVATE);
        state.edit().clear().commit();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> activity.startForegroundService(new Intent(activity,ImportService.class)
                    .putExtra("uri",Uri.fromFile(file).toString()).putExtra("title","Device OCR verification").putExtra("type","application/pdf")));
            long deadline = System.currentTimeMillis() + 90000;
            while (System.currentTimeMillis() < deadline && !state.getString("status","").equals("completed") && !state.getString("status","").equals("failed")) Thread.sleep(250);
            assertEquals(state.getString("message","OCR failed"), "completed", state.getString("status",""));
            assertEquals(1,state.getInt("done",0));
            assertTrue(state.getInt("sentences",0) >= 4);
        }
    }
    @Test public void microphoneProducesPlayableLocalRecording() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<File> recording = new AtomicReference<>();
        AtomicReference<String> failure = new AtomicReference<>();
        AtomicReference<AudioCoach> coach = new AtomicReference<>();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                AudioCoach audio = new AudioCoach(activity); coach.set(audio);
                audio.start(new AudioCoach.Listener() {
                    @Override public void state(String message) {
                        if (message.startsWith("Đang nghe")) new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(audio::stop, 1200);
                    }
                    @Override public void result(String transcript, File file) { recording.set(file); finished.countDown(); }
                    @Override public void error(String message) { failure.set(message); finished.countDown(); }
                });
            });
            assertTrue("Recording timed out", finished.await(35, TimeUnit.SECONDS));
            assertNull(failure.get());
            assertNotNull(recording.get());
            assertTrue(recording.get().length() > 44);
            MediaPlayer playback = new MediaPlayer();
            try { playback.setDataSource(recording.get().getAbsolutePath()); playback.prepare(); assertTrue(playback.getDuration() > 100); }
            finally { playback.release(); }
        } finally {
            if (coach.get() != null) InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> coach.get().close());
        }
    }
    @Test public void reopeningAppKeepsSelectedDayAfterAnEarlierImport() throws Exception {
        Context target = context(); long bookId;
        try (LessonRepository repository = new LessonRepository(target)) {
            repository.seed();
            bookId = repository.books().stream().filter(b -> b.count() == 688).findFirst().orElseThrow().id();
        }
        target.getSharedPreferences("import",Context.MODE_PRIVATE).edit().putString("status","completed").putLong("book",bookId).commit();
        SharedPreferences selection = target.getSharedPreferences("selection",Context.MODE_PRIVATE);
        selection.edit().putLong("book",bookId).putInt("day",3).putInt("sentence",0).putLong("handledImportBook",bookId).commit();
        AtomicBoolean shown = new AtomicBoolean(false);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            for (int i = 0; i < 30 && !shown.get(); i++) {
                Thread.sleep(100);
                scenario.onActivity(activity -> shown.set(containsText(activity.getWindow().getDecorView(), "DAY 3")));
            }
            assertTrue("Saved day not shown", shown.get());
            assertEquals(3,selection.getInt("day",0));
        }
    }
    private boolean containsText(android.view.View view, String text) {
        if (view instanceof android.widget.TextView && ((android.widget.TextView)view).getText().toString().contains(text)) return true;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup)view;
            for (int i=0;i<group.getChildCount();i++) if (containsText(group.getChildAt(i),text)) return true;
        }
        return false;
    }
    private String sampleName() throws Exception {
        return context().getAssets().list("audio")[0];
    }
}
