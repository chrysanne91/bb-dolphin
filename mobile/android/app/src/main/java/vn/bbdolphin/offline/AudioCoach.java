package vn.bbdolphin.offline;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.speech.tts.UtteranceProgressListener;
import java.util.List;
import java.util.stream.Collectors;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AudioCoach {
    public interface Listener {
        void state(String message);
        void result(String transcript, File recording);
        void error(String message);
    }
    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextToSpeech tts;
    private boolean voiceReady;
    private Runnable voiceChange = () -> {};
    private Runnable speechEnd;
    private Runnable speechError;
    private String utteranceId;
    private long speechSequence;
    private Model model;
    private volatile boolean recording;
    private volatile boolean capturing;
    private volatile boolean closed;
    private MediaPlayer player;

    public AudioCoach(Context context) {
        this.context = context.getApplicationContext();
        tts = new TextToSpeech(context, status -> main.post(() -> {
            if (closed) return;
            voiceReady = status == TextToSpeech.SUCCESS;
            if (voiceReady) {
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { main.post(() -> finishSpeech(id, false)); }
                    @Override public void onError(String id) { main.post(() -> finishSpeech(id, true)); }
                });
            }
            voiceChange.run();
        }));
    }

    void onVoiceChange(Runnable listener) {
        voiceChange = listener;
        if (voiceReady) listener.run();
    }

    List<Voice> voices(StudyLanguage language) {
        if (!voiceReady || tts.getVoices() == null) return java.util.Collections.emptyList();
        Locale locale = language.locale();
        return tts.getVoices().stream()
                .filter(voice -> voice.getLocale().getLanguage().equals(locale.getLanguage()))
                .filter(voice -> !voice.isNetworkConnectionRequired())
                .filter(voice -> !voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))
                .sorted(java.util.Comparator.comparingInt(Voice::getQuality).reversed()
                        .thenComparing(voice -> !voice.getLocale().getCountry().equals(locale.getCountry())))
                .collect(Collectors.toList());
    }

    private void finishSpeech(String id, boolean failed) {
        if (!id.equals(utteranceId)) return;
        Runnable callback = failed ? speechError : speechEnd;
        utteranceId = null;
        speechEnd = speechError = null;
        if (callback != null) callback.run();
    }

    public boolean speak(String text, float speed, StudyLanguage language) {
        return speak(text, speed, language, "", () -> {}, () -> {});
    }

    boolean speak(String text, float speed, StudyLanguage language, String voiceName,
                  Runnable onEnd, Runnable onError) {
        stopPlayback();
        for (Voice voice : voices(language)) {
            if (!voiceName.isEmpty() && !voice.getName().equals(voiceName)) continue;
            if (tts.setVoice(voice) != TextToSpeech.SUCCESS) continue;
            tts.setSpeechRate(speed);
            utteranceId = "lesson-" + (++speechSequence);
            speechEnd = onEnd;
            speechError = onError;
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) == TextToSpeech.SUCCESS) {
                return true;
            }
            stopPlayback();
        }
        // Nếu đã chọn đích danh một giọng, báo lỗi thay vì đổi sang giọng khác.
        return voiceName.isEmpty() && language == StudyLanguage.EN && playBundledSample(text, speed, onEnd);
    }

    boolean playBundledSample(String text, float speed, Runnable onEnd) {
        // Sách đóng sẵn dùng audio kèm APK, không phụ thuộc giọng TTS của điện thoại.
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder name = new StringBuilder();
            for (byte value : digest) name.append(String.format(Locale.ROOT, "%02x", value & 255));
            File sample = new File(context.getCacheDir(), name + ".wav");
            if (!sample.exists()) {
                try (var input = context.getAssets().open("audio/" + name + ".wav");
                     FileOutputStream output = new FileOutputStream(sample)) {
                    byte[] buffer = new byte[16384]; int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                }
            }
            if (playAtSpeed(sample, speed, onEnd)) return true;
        } catch (Exception ignored) {}
        return false;
    }
    public boolean isRecording() { return recording; }
    public void start(Listener listener) { start(StudyLanguage.EN, listener); }
    void start(StudyLanguage language, Listener listener) {
        capture(language == StudyLanguage.EN, 30000, listener);
    }
    void startReview(Listener listener) {
        capture(false, 60000, listener);
    }
    private void capture(boolean recognize, long maxDuration, Listener listener) {
        if (closed) return;
        if (capturing) {
            listener.error("Bản ghi trước đang được xử lý. Hãy thử lại.");
            return;
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            listener.error("Cần cho phép micro để luyện nói."); return;
        }
        stopPlayback();
        capturing = recording = true;
        listener.state("Đang chuẩn bị micro…");
        executor.execute(() -> {
            AudioRecord recorder = null;
            File wav = new File(context.getCacheDir(), "practice-" + System.nanoTime() + ".wav");
            try {
                if (recognize && model == null) model = OfflineSpeechModel.open(context);
                if (!recording || closed) return;
                int bufferSize = Math.max(4096, AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT));
                recorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize);
                if (recorder.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("Micro unavailable");
                try (Recognizer recognizer = recognize ? new Recognizer(model, 16000f) : null;
                     FileOutputStream output = new FileOutputStream(wav)) {
                    output.write(new byte[44]);
                    recorder.startRecording();
                    main.post(() -> {
                        if (!closed && recording) listener.state(recognize
                                ? "Đang nghe… Sẽ tự chấm khi bạn nói xong."
                                : "Đang ghi… Bấm Dừng khi đọc xong.");
                    });
                    byte[] buffer = new byte[bufferSize];
                    StringBuilder words = new StringBuilder();
                    long deadline = System.currentTimeMillis() + maxDuration;
                    while (recording && !closed && System.currentTimeMillis() < deadline) {
                        int count = recorder.read(buffer, 0, buffer.length);
                        if (count <= 0) throw new IllegalStateException("Micro read failed");
                        output.write(buffer, 0, count);
                        if (recognizer != null && recognizer.acceptWaveForm(buffer, count)) {
                            String segment = new JSONObject(recognizer.getResult()).optString("text").trim();
                            // Vosk báo hết lượt nói sau khoảng lặng. Bỏ các đoạn im lặng trước khi nói.
                            if (!segment.isEmpty()) {
                                words.append(segment);
                                break;
                            }
                        }
                    }
                    if (recognizer != null && words.length() == 0) {
                        words.append(new JSONObject(recognizer.getFinalResult()).optString("text"));
                    }
                    output.flush();
                    writeWavHeader(wav);
                    String transcript = words.toString().trim();
                    main.post(() -> { if (!closed) listener.result(transcript, wav); });
                }
            } catch (Exception exception) {
                main.post(() -> { if (!closed) listener.error("Không thu được giọng nói. Kiểm tra quyền micro và thử lại."); });
            } finally {
                recording = false;
                capturing = false;
                if (recorder != null) {
                    try { recorder.stop(); } catch (Exception ignored) {}
                    recorder.release();
                }
            }
        });
    }
    private static void writeWavHeader(File file) throws Exception {
        try (RandomAccessFile wav = new RandomAccessFile(file, "rw")) {
            long size = wav.length() - 44;
            wav.seek(0); wav.writeBytes("RIFF"); little(wav, size + 36, 4);
            wav.writeBytes("WAVEfmt "); little(wav, 16, 4); little(wav, 1, 2); little(wav, 1, 2);
            little(wav, 16000, 4); little(wav, 32000, 4); little(wav, 2, 2); little(wav, 16, 2);
            wav.writeBytes("data"); little(wav, size, 4);
        }
    }
    private static void little(RandomAccessFile output, long value, int bytes) throws Exception {
        for (int i = 0; i < bytes; i++) output.write((int) (value >> (8 * i)) & 255);
    }
    public void stop() { recording = false; }
    public void play(File file, Runnable onError) {
        if (!playAtSpeed(file, 1f, () -> {})) onError.run();
    }
    private boolean playAtSpeed(File file, float speed, Runnable onEnd) {
        stopPlayback();
        try {
            player = new MediaPlayer(); player.setDataSource(file.getAbsolutePath());
            player.setOnCompletionListener(p -> {
                stopPlayback();
                onEnd.run();
            });
            player.prepare();
            player.setPlaybackParams(player.getPlaybackParams().setSpeed(speed).setPitch(1f)); player.start();
            return true;
        } catch (Exception exception) { stopPlayback(); return false; }
    }
    public void stopPlayback() {
        utteranceId = null;
        speechEnd = speechError = null;
        if (tts != null) tts.stop();
        if (player != null) { player.release(); player = null; }
    }
    public void close() {
        closed = true; stop(); stopPlayback();
        if (tts != null) tts.shutdown();
        executor.execute(() -> { if (model != null) { model.close(); model = null; } });
        executor.shutdown();
    }
}
