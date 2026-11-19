package vn.bbdolphin.offline;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class ImportService extends Service {
    private static volatile boolean running;
    public static boolean isRunning() { return running; }
    private PowerManager.WakeLock wakeLock;
    private SharedPreferences preferences;
    private boolean stopping;

    @Override public void onCreate() {
        super.onCreate();
        preferences = getSharedPreferences("import", MODE_PRIVATE);
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel("pdf-import", "Đọc tài liệu offline", NotificationManager.IMPORTANCE_LOW));
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (running) return START_NOT_STICKY;
        running = true;
        startForeground(42, notification("Đang chuẩn bị tài liệu…"));
        if (intent == null || intent.getStringExtra("uri") == null) { finish(); return START_NOT_STICKY; }
        Uri uri = Uri.parse(intent.getStringExtra("uri"));
        String title = intent.getStringExtra("title");
        String type = intent.getStringExtra("type");
        StudyLanguage language = StudyLanguage.fromTag(intent.getStringExtra("language"));
        preferences.edit().putString("status", "processing").putInt("done", 0).putInt("total", 0).putString("title", title).apply();
        wakeLock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BBDolphin:Import");
        wakeLock.acquire(60 * 60 * 1000L);
        var executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try { importDocument(uri, title, type, language); }
            catch (Exception exception) {
                preferences.edit().putString("status", "failed").putString("message", "Chưa đọc được tài liệu. Kiểm tra file và dung lượng trống rồi thử lại.").apply();
            } finally { finish(); executor.shutdown(); }
        });
        return START_NOT_STICKY;
    }
    private void importDocument(Uri uri, String title, String type, StudyLanguage language) throws Exception {
        File directory = new File(getFilesDir(), "documents");
        if (!directory.exists() && !directory.mkdirs()) throw new IllegalStateException("No storage");
        File source = new File(directory, "source-" + System.currentTimeMillis() + ".dat");
        try (InputStream input = getContentResolver().openInputStream(uri); FileOutputStream output = new FileOutputStream(source)) {
            if (input == null) throw new IllegalStateException("No document");
            byte[] buffer = new byte[32768]; int count;
            while ((count = input.read(buffer)) != -1) { if (stopping) throw new InterruptedException(); output.write(buffer, 0, count); }
        }
        List<Lesson.Entry> entries;
        if ("text/plain".equals(type)) {
            try (FileInputStream input = new FileInputStream(source)) {
                entries = language.parse(new String(LocalFiles.readAll(input), StandardCharsets.UTF_8));
            }
        } else {
            List<String> pages = new ArrayList<>();
            try (TextRecognizer recognizer = recognizerFor(language)) {
                if ("application/pdf".equals(type)) {
                    try (ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY);
                         PdfRenderer renderer = new PdfRenderer(descriptor)) {
                        for (int i = 0; i < renderer.getPageCount(); i++) {
                            if (stopping) throw new InterruptedException();
                            try (PdfRenderer.Page page = renderer.openPage(i)) {
                                float scale = Math.min(3f, 2200f / Math.max(page.getWidth(), page.getHeight()));
                                Bitmap bitmap = Bitmap.createBitmap(Math.max(1, (int) (page.getWidth() * scale)), Math.max(1, (int) (page.getHeight() * scale)), Bitmap.Config.ARGB_8888);
                                bitmap.eraseColor(Color.WHITE);
                                try {
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                                    pages.add(Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)), 90, TimeUnit.SECONDS).getText());
                                } finally { bitmap.recycle(); }
                            }
                            progress(i + 1, renderer.getPageCount());
                        }
                    }
                } else {
                    pages.add(Tasks.await(recognizer.process(InputImage.fromFilePath(this, Uri.fromFile(source))), 90, TimeUnit.SECONDS).getText());
                    progress(1, 1);
                }
            }
            entries = language == StudyLanguage.EN ? BookParser.parsePages(pages) : language.parse(String.join("\n", pages));
        }
        if (entries.isEmpty()) throw new IllegalStateException("No lesson sentences");
        try (LessonRepository repository = new LessonRepository(this)) {
            long id = repository.addBook(title, entries, source.getAbsolutePath(), language);
            preferences.edit().putString("status", "completed").putLong("book", id).putInt("sentences", entries.size()).apply();
        }
    }
    private TextRecognizer recognizerFor(StudyLanguage language) {
        switch (language) {
            case JA: return TextRecognition.getClient(new com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions.Builder().build());
            case KO: return TextRecognition.getClient(new com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions.Builder().build());
            case ZH: return TextRecognition.getClient(new com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions.Builder().build());
            default: return TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        }
    }
    private void progress(int done, int total) {
        preferences.edit().putInt("done", done).putInt("total", total).apply();
        getSystemService(NotificationManager.class).notify(42, notification("Đã đọc " + done + "/" + total + " trang"));
    }
    private Notification notification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, "pdf-import").setSmallIcon(android.R.drawable.ic_menu_upload)
                .setContentTitle("BB Dolphin · Đọc tài liệu").setContentText(text).setContentIntent(open).setOngoing(true).build();
    }
    private void finish() {
        running = false;
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf();
    }
    @Override public void onDestroy() { stopping = true; super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
