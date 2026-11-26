package vn.bbdolphin.offline.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.bbdolphin.offline.domain.StudyLanguage
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

class AudioCoach(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var audioRecord: AudioRecord? = null
    private var recordingThread: Thread? = null
    private var recordingFile: File? = null
    private var onTtsDone: (() -> Unit)? = null
    private var onTtsError: (() -> Unit)? = null

    private val _availableVoices = MutableStateFlow<List<Voice>>(emptyList())
    val availableVoices: StateFlow<List<Voice>> = _availableVoices.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _lastRecording = MutableStateFlow<File?>(null)
    val lastRecording: StateFlow<File?> = _lastRecording.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                refreshVoices()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            val cb = onTtsDone
                            onTtsDone = null
                            onTtsError = null
                            cb?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            val cb = onTtsError
                            onTtsDone = null
                            onTtsError = null
                            cb?.invoke()
                        }
                    }
                })
            }
        }
    }

    fun refreshVoices() {
        val engine = tts ?: return
        if (!ttsReady) return
        val list = runCatching {
            engine.voices?.filter { !it.isNetworkConnectionRequired }
                ?.sortedBy { it.locale.displayName + it.name }
                ?: emptyList()
        }.getOrDefault(emptyList())
        _availableVoices.value = list
    }

    fun voicesFor(language: StudyLanguage): List<Voice> {
        val targetLang = language.locale.language
        return _availableVoices.value.filter { it.locale.language.equals(targetLang, ignoreCase = true) }
    }

    fun speakOrPlayBundled(
        text: String,
        language: StudyLanguage = StudyLanguage.EN,
        voiceName: String = "",
        rate: Float = 0.88f,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stopPlayback()
        if (voiceName.isBlank() && language == StudyLanguage.EN && tryPlayBundledWav(text, rate, onDone)) {
            return
        }
        val engine = tts
        if (engine == null || !ttsReady) {
            onError("Giọng đọc thiết bị đang khởi tạo, thử lại sau giây lát.")
            return
        }
        val chosenVoice = if (voiceName.isNotBlank()) {
            voicesFor(language).firstOrNull { it.name == voiceName }
        } else null
        if (chosenVoice != null) {
            engine.voice = chosenVoice
        } else {
            val res = engine.setLanguage(language.locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                onError("Thiết bị chưa có giọng đọc ${language.displayName}. Mở Hồ sơ để cài thêm giọng Android.")
                return
            }
        }
        engine.setSpeechRate(rate.coerceIn(0.5f, 1.3f))
        onTtsDone = onDone
        onTtsError = { onError("Chưa phát được giọng đọc trên thiết bị.") }
        val params = Bundle()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
    }

    fun playListeningAsset(
        assetPath: String,
        rate: Float = 1.0f,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stopPlayback()
        try {
            val afd = appContext.assets.openFd(assetPath)
            val player = MediaPlayer()
            mediaPlayer = player
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnCompletionListener {
                stopPlayback()
                onDone()
            }
            player.setOnErrorListener { _, _, _ ->
                stopPlayback()
                onError("Chưa phát được file audio bài nghe.")
                true
            }
            player.prepare()
            if (Build.VERSION.SDK_INT >= 23 && rate != 1.0f) {
                runCatching { player.playbackParams = PlaybackParams().setSpeed(rate) }
            }
            player.start()
        } catch (_: Exception) {
            stopPlayback()
            onError("Chưa mở được audio của câu này.")
        }
    }

    private fun tryPlayBundledWav(text: String, rate: Float, onDone: () -> Unit): Boolean {
        val hash = sha256(text)
        val path = "audio/$hash.wav"
        return try {
            val afd = appContext.assets.openFd(path)
            val player = MediaPlayer()
            mediaPlayer = player
            afd.use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnCompletionListener {
                stopPlayback()
                onDone()
            }
            player.setOnErrorListener { _, _, _ ->
                stopPlayback()
                false
            }
            player.prepare()
            if (Build.VERSION.SDK_INT >= 23 && rate != 1.0f) {
                runCatching { player.playbackParams = PlaybackParams().setSpeed(rate) }
            }
            player.start()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun replayLastRecording(onDone: () -> Unit = {}, onError: (String) -> Unit = {}) {
        val file = _lastRecording.value
        if (file == null || !file.exists()) {
            onError("Thu một câu trước nhé.")
            return
        }
        stopPlayback()
        try {
            val player = MediaPlayer()
            mediaPlayer = player
            player.setDataSource(file.absolutePath)
            player.setOnCompletionListener {
                stopPlayback()
                onDone()
            }
            player.setOnErrorListener { _, _, _ ->
                stopPlayback()
                onError("Chưa phát được bản thu.")
                true
            }
            player.prepare()
            player.start()
        } catch (_: Exception) {
            stopPlayback()
            onError("Chưa phát được bản thu.")
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening(
        language: StudyLanguage,
        onStatus: (String) -> Unit,
        onResult: (List<String>) -> Unit,
        onError: (String) -> Unit
    ) {
        stopListening()
        stopPlayback()

        val recognizer = createBestRecognizer()
        if (recognizer == null) {
            onError("Thiết bị chưa hỗ trợ nhận dạng giọng nói. Hãy dùng nút Gõ câu trả lời.")
            return
        }
        speechRecognizer = recognizer
        _isListening.value = true
        onStatus("Đang nghe… Hãy nói rõ ràng.")

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStatus("Đang lắng nghe…")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                onStatus("Đang xử lý lời nói…")
            }

            override fun onError(error: Int) {
                _isListening.value = false
                cleanupRecognizer()
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Chưa nghe rõ câu nói. Hãy thử lại hoặc gõ câu trả lời."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Cần cấp quyền micro để luyện nói."
                    else -> "Nhận dạng giọng nói chưa khả dụng (mã $error). Bạn có thể gõ câu trả lời."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.toList().orEmpty()
                cleanupRecognizer()
                onResult(matches)
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.tag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            _isListening.value = false
            cleanupRecognizer()
            onError("Không khởi động được micro nhận dạng giọng nói.")
        }
    }

    @SuppressLint("MissingPermission")
    fun startWavRecording(onError: (String) -> Unit) {
        stopWavRecording(save = false)
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        }.getOrNull()
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            onError("Không mở được micro ghi âm.")
            return
        }
        val outFile = File(appContext.cacheDir, "rec_${System.currentTimeMillis()}.wav")
        recordingFile = outFile
        audioRecord = recorder
        recorder.startRecording()
        recordingThread = Thread {
            runCatching {
                FileOutputStream(outFile).use { fos ->
                    fos.write(ByteArray(44))
                    val buf = ByteArray(minBuf)
                    var totalAudioBytes = 0L
                    while (audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        val read = recorder.read(buf, 0, buf.size)
                        if (read > 0) {
                            fos.write(buf, 0, read)
                            totalAudioBytes += read
                        }
                    }
                    writeWavHeader(outFile, totalAudioBytes, sampleRate)
                }
                _lastRecording.value = outFile
            }
        }.apply { start() }
    }

    fun stopWavRecording(save: Boolean = true) {
        val recorder = audioRecord
        audioRecord = null
        runCatching {
            if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
            recorder?.release()
        }
        runCatching { recordingThread?.join(500) }
        recordingThread = null
        if (!save) {
            recordingFile?.delete()
            recordingFile = null
        }
    }

    fun stopListening() {
        _isListening.value = false
        runCatching { speechRecognizer?.stopListening() }
        cleanupRecognizer()
    }

    private fun cleanupRecognizer() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun stopPlayback() {
        onTtsDone = null
        onTtsError = null
        runCatching { tts?.stop() }
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
    }

    fun close() {
        stopListening()
        stopWavRecording(save = false)
        stopPlayback()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun createBestRecognizer(): SpeechRecognizer? {
        if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)) {
            runCatching { return SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext) }
        }
        return if (SpeechRecognizer.isRecognitionAvailable(appContext)) {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        } else null
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun writeWavHeader(file: File, totalAudioLen: Long, sampleRate: Int) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * 2L
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalDataLen.toInt())
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(byteRate.toInt())
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(totalAudioLen.toInt())
        }.array()
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header)
        }
    }
}
