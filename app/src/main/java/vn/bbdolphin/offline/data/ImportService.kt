package vn.bbdolphin.offline.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.bbdolphin.offline.MainActivity
import vn.bbdolphin.offline.domain.BookParser
import vn.bbdolphin.offline.domain.StudyLanguage
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ImportProgressState(
    val running: Boolean = false,
    val status: String = "idle", // "idle", "processing", "completed", "failed"
    val donePages: Int = 0,
    val totalPages: Int = 0,
    val bookId: Long = -1L,
    val sentencesCount: Int = 0,
    val message: String = ""
)

class ImportService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile
    private var stopping = false

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Đọc tài liệu offline", NotificationManager.IMPORTANCE_LOW)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (_state.value.running) return START_NOT_STICKY
        val uriString = intent?.getStringExtra("uri")
        if (uriString == null) {
            finishService()
            return START_NOT_STICKY
        }
        val uri = Uri.parse(uriString)
        val title = intent.getStringExtra("title") ?: "Tài liệu mới"
        val type = intent.getStringExtra("type") ?: "text/plain"
        val language = StudyLanguage.fromTag(intent.getStringExtra("language"))

        _state.value = ImportProgressState(
            running = true,
            status = "processing",
            message = "Đang chuẩn bị tài liệu…"
        )

        val notif = buildNotification("Đang chuẩn bị tài liệu…")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BBDolphin:Import").apply {
                acquire(60 * 60 * 1000L)
            }

        serviceScope.launch {
            try {
                importDocument(uri, title, type, language)
            } catch (_: Exception) {
                _state.value = ImportProgressState(
                    running = false,
                    status = "failed",
                    message = "Chưa đọc được tài liệu. Kiểm tra file và dung lượng trống rồi thử lại."
                )
            } finally {
                finishService()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun importDocument(uri: Uri, title: String, type: String, language: StudyLanguage) {
        val dir = File(filesDir, "documents").apply { mkdirs() }
        val source = File(dir, "source-${System.currentTimeMillis()}.dat")
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(source).use { output ->
                val buf = ByteArray(32768)
                var count: Int
                while (input.read(buf).also { count = it } != -1) {
                    if (stopping) throw InterruptedException()
                    output.write(buf, 0, count)
                }
            }
        } ?: throw IllegalStateException("Cannot open document stream")

        val entries = if (type == "text/plain") {
            val text = source.readText(Charsets.UTF_8)
            language.parse(text)
        } else {
            val pages = mutableListOf<String>()
            createRecognizer(language).use { recognizer ->
                if (type == "application/pdf") {
                    ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                        PdfRenderer(fd).use { renderer ->
                            val pageCount = renderer.pageCount
                            for (i in 0 until pageCount) {
                                if (stopping) throw InterruptedException()
                                renderer.openPage(i).use { page ->
                                    val scale = minOf(3f, 2200f / maxOf(page.width, page.height))
                                    val bmp = Bitmap.createBitmap(
                                        maxOf(1, (page.width * scale).toInt()),
                                        maxOf(1, (page.height * scale).toInt()),
                                        Bitmap.Config.ARGB_8888
                                    )
                                    bmp.eraseColor(Color.WHITE)
                                    try {
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        val result = Tasks.await(
                                            recognizer.process(InputImage.fromBitmap(bmp, 0)),
                                            90,
                                            TimeUnit.SECONDS
                                        )
                                        pages.add(result.text)
                                    } finally {
                                        bmp.recycle()
                                    }
                                }
                                updateProgress(i + 1, pageCount)
                            }
                        }
                    }
                } else {
                    val result = Tasks.await(
                        recognizer.process(InputImage.fromFilePath(this@ImportService, Uri.fromFile(source))),
                        90,
                        TimeUnit.SECONDS
                    )
                    pages.add(result.text)
                    updateProgress(1, 1)
                }
            }
            if (language == StudyLanguage.EN) BookParser.parsePages(pages)
            else language.parse(pages.joinToString("\n"))
        }

        if (entries.isEmpty()) throw IllegalStateException("No sentences extracted")

        val repo = LessonRepository(this)
        val bookId = repo.addBook(title, entries, source.absolutePath, language)
        _state.value = ImportProgressState(
            running = false,
            status = "completed",
            bookId = bookId,
            sentencesCount = entries.size,
            message = "Đã thêm ${entries.size} mục luyện từ tài liệu."
        )
    }

    private fun createRecognizer(language: StudyLanguage): TextRecognizer = when (language) {
        StudyLanguage.JA -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        StudyLanguage.KO -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        StudyLanguage.ZH -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        else -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private fun updateProgress(done: Int, total: Int) {
        _state.value = ImportProgressState(
            running = true,
            status = "processing",
            donePages = done,
            totalPages = total,
            message = "Đang đọc $done/$total trang. Có thể tiếp tục học."
        )
        getSystemService(NotificationManager::class.java)
            .notify(NOTIF_ID, buildNotification("Đã đọc $done/$total trang"))
    }

    private fun buildNotification(text: String): Notification {
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_upload)
            .setContentTitle("BB Dolphin · Đọc tài liệu")
            .setContentText(text)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    private fun finishService() {
        if (_state.value.running) {
            _state.value = _state.value.copy(running = false)
        }
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopping = true
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "pdf-import"
        private const val NOTIF_ID = 42

        private val _state = MutableStateFlow(ImportProgressState())
        val state: StateFlow<ImportProgressState> = _state.asStateFlow()

        fun start(context: Context, uri: Uri, title: String, mimeType: String, language: StudyLanguage) {
            val intent = Intent(context, ImportService::class.java).apply {
                putExtra("uri", uri.toString())
                putExtra("title", title)
                putExtra("type", mimeType)
                putExtra("language", language.tag)
            }
            context.startForegroundService(intent)
        }
    }
}
