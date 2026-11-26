package vn.bbdolphin.offline.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.AssetDataSources
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.LearnerSettingsState
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.data.LessonRepository
import vn.bbdolphin.offline.data.SemanticGradingClient
import vn.bbdolphin.offline.domain.BookSummary
import vn.bbdolphin.offline.domain.SentenceRecord
import vn.bbdolphin.offline.domain.SpeechMatcher
import vn.bbdolphin.offline.domain.SpeedOption
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.StudySchedule
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.components.SpeedSelectorChip
import vn.bbdolphin.offline.ui.components.WordMeaningDialog
import vn.bbdolphin.offline.ui.theme.DolphinColors
import java.util.Locale

private data class StudyTask(
    val id: String,
    val phaseLabel: String,
    val kind: String, // "sentence", "flashcard", "recall-word", "recall-sentence", "open-speak"
    val target: String,
    val meaning: String = "",
    val hidePrompt: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyGameScreen(
    bookId: Long,
    day: Int,
    settings: LearnerSettingsState,
    repository: LessonRepository,
    assets: AssetDataSources,
    audioCoach: AudioCoach,
    reportStore: LearningReportStore,
    onSpeedChanged: (SpeedOption) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isListening by audioCoach.isListening.collectAsStateWithLifecycle()
    val lastRecording by audioCoach.lastRecording.collectAsStateWithLifecycle()

    var loading by remember { mutableStateOf(true) }
    var book by remember { mutableStateOf<BookSummary?>(null) }
    var tasks by remember { mutableStateOf<List<StudyTask>>(emptyList()) }
    var speed by remember { mutableStateOf(SpeedOption.fromId(settings.speedId)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var retryTasks by remember { mutableStateOf<List<StudyTask>>(emptyList()) }
    var passedCurrent by remember { mutableStateOf(false) }
    var cardFlipped by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var lastScore by remember { mutableIntStateOf(-1) }
    var recognized by remember { mutableStateOf("") }
    var showTypeBox by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }
    var wordLookup by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var totalScoreSum by remember { mutableIntStateOf(0) }
    var scoreSamples by remember { mutableIntStateOf(0) }
    var openTimerSeconds by remember { mutableIntStateOf(60) }
    var openTimerRunning by remember { mutableStateOf(false) }
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) status = "Cần quyền micro để luyện nói."
    }

    LaunchedEffect(bookId, day) {
        loading = true
        val loadedBook = repository.getBookById(bookId)
        book = loadedBook
        if (loadedBook != null) {
            val schedule = StudySchedule.days(loadedBook.dayCount)
            val safeDay = StudySchedule.select(schedule, day)
            val slot = schedule[safeDay]
            val entries: List<SentenceRecord> = if (slot != null) {
                repository.getSentencesForSlot(loadedBook.id, slot.firstDay, slot.lastDay)
            } else emptyList()

            val built = mutableListOf<StudyTask>()
            if (slot != null && slot.mode != "daily") {
                val sampleCount = minOf(10, entries.size)
                val step = maxOf(1, entries.size / maxOf(1, sampleCount))
                val picked = entries.filterIndexed { idx, _ -> idx % step == 0 }.take(10)
                picked.forEachIndexed { idx, s ->
                    built.add(StudyTask("rev_$idx", StudySchedule.label(safeDay, slot), "sentence", s.text, s.translation))
                }
                if (slot.mode == "quarter") {
                    built.add(
                        StudyTask(
                            id = "quarter_open",
                            phaseLabel = "Kiểm tra 3 tháng · Nói tự do",
                            kind = "open-speak",
                            target = "Summarize one topic or personal story you practiced during the last 90 days.",
                            meaning = "Tóm tắt một chủ đề hoặc câu chuyện bạn đã luyện trong 3 tháng qua trong 1 phút."
                        )
                    )
                }
            } else {
                entries.forEachIndexed { idx, s ->
                    built.add(StudyTask("s_$idx", "Luyện câu", "sentence", s.text, s.translation))
                }
                if (loadedBook.language.supportsDictionary) {
                    val vocabCandidates = linkedMapOf<String, String>()
                    for (s in entries) {
                        for ((w, _) in SpeechMatcher.extractWords(s.text, loadedBook.language)) {
                            val clean = w.lowercase(Locale.ROOT)
                            if (clean.length >= 4 && !vocabCandidates.containsKey(clean) && vocabCandidates.size < 5) {
                                val def = assets.lookupWordMeaning(clean)
                                if (!def.isNullOrBlank()) vocabCandidates[clean] = def
                            }
                        }
                    }
                    vocabCandidates.entries.forEachIndexed { idx, (w, def) ->
                        built.add(StudyTask("fc_$idx", "Luyện từ vựng", "flashcard", w, def))
                    }
                    vocabCandidates.entries.forEachIndexed { idx, (w, def) ->
                        built.add(StudyTask("rw_$idx", "Nhớ từ · phản xạ", "recall-word", w, def))
                    }
                }
                entries.take(4).forEachIndexed { idx, s ->
                    built.add(
                        StudyTask(
                            id = "rs_$idx",
                            phaseLabel = "Kiểm tra câu (nghe nhớ)",
                            kind = "recall-sentence",
                            target = s.text,
                            meaning = s.translation,
                            hidePrompt = true
                        )
                    )
                }
            }
            tasks = built
        }
        loading = false
    }

    LaunchedEffect(openTimerRunning) {
        while (openTimerRunning && openTimerSeconds > 0) {
            delay(1000L)
            openTimerSeconds--
        }
        if (openTimerSeconds == 0) openTimerRunning = false
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopListening()
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            val title = book?.title ?: "Luyện nói cá nhân"
            if (elapsed >= 2000L) {
                reportStore.addStudySession("$title · Ngày $day", "Cá nhân · Nói", elapsed)
            }
        }
    }

    fun evaluateAttempt(task: StudyTask, candidates: List<String>) {
        val currentBook = book ?: return
        val clean = candidates.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) {
            feedback = "Chưa nghe rõ. Hãy thử nói lại hoặc gõ câu trả lời."
            return
        }

        scope.launch {
            val bestCandidate = clean.first()
            if (settings.aiGradingEnabled && settings.semanticEndpoint.isNotBlank()) {
                status = "Đang chấm AI hiểu ý…"
                val aiRes = SemanticGradingClient.grade(
                    endpointInput = settings.semanticEndpoint,
                    token = settings.semanticToken,
                    expected = task.target,
                    spoken = bestCandidate,
                    language = currentBook.language
                )
                status = ""
                if (!aiRes.offlineFallback) {
                    recognized = bestCandidate
                    lastScore = aiRes.score
                    passedCurrent = aiRes.passed
                    totalScoreSum += aiRes.score
                    scoreSamples++
                    reportStore.recordScore(aiRes.score)
                    feedback = (if (aiRes.passed) "✓ Đạt (${aiRes.score}/100)" else "Chưa đạt (${aiRes.score}/100)") +
                        if (aiRes.feedback.isNotBlank()) " · ${aiRes.feedback}" else ""
                    if (!aiRes.passed && retryTasks.none { it.id == task.id }) {
                        retryTasks = retryTasks + task
                    }
                    return@launch
                } else {
                    status = aiRes.feedback
                }
            }

            val bestLocal = clean.map { transcript ->
                SpeechMatcher.matchWords(task.target, transcript, currentBook.language, strict = false, threshold = 70)
            }.sortedWith(compareByDescending<vn.bbdolphin.offline.domain.WordMatchResult> { it.correct }.thenByDescending { it.score }).first()

            recognized = bestLocal.transcript
            lastScore = bestLocal.score
            passedCurrent = bestLocal.correct
            totalScoreSum += bestLocal.score
            scoreSamples++
            reportStore.recordScore(bestLocal.score)
            if (bestLocal.correct) {
                feedback = "✓ Đạt ${bestLocal.score}/100! Giữ đúng từ khóa và ngữ nghĩa."
            } else {
                val missing = bestLocal.expected.firstOrNull { !it.matched }?.text
                feedback = "Khớp từ ${bestLocal.score}/100 (cần từ 70/100 và giữ đúng số, phủ định)." +
                    if (missing != null) " Thử chú ý từ “$missing”." else ""
                if (retryTasks.none { it.id == task.id }) {
                    retryTasks = retryTasks + task
                }
            }
        }
    }

    fun advanceNext() {
        audioCoach.stopPlayback()
        audioCoach.stopListening()
        val next = currentIndex + 1
        currentIndex = next
        passedCurrent = false
        cardFlipped = false
        feedback = ""
        status = ""
        lastScore = -1
        recognized = ""
        showTypeBox = false
        typedInput = ""
        if (next >= tasks.size) {
            val currentBook = book
            if (currentBook != null) {
                val schedule = StudySchedule.days(currentBook.dayCount)
                val slot = schedule[StudySchedule.select(schedule, day)]
                if (slot != null && slot.mode == "daily") {
                    scope.launch { repository.markDayCompleted(currentBook.id, slot.firstDay) }
                }
                reportStore.recordCompleted("personal:${currentBook.id}:$day")
            }
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = book?.let { "${it.title} · Ngày $day" } ?: "Luyện nói",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            AdaptiveCenteredColumn {
                when {
                    loading -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(32.dp)) {
                            CircularProgressIndicator()
                        }
                    }

                    tasks.isEmpty() -> {
                        DolphinCard {
                            Text("Không có câu luyện cho ngày này.", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            PrimaryActionButton(text = "Quay lại", onClick = onBack)
                        }
                    }

                    currentIndex >= tasks.size -> {
                        val avg = if (scoreSamples == 0) 100 else totalScoreSum / scoreSamples
                        DolphinCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.mascot_dolphin_result),
                                    contentDescription = "Cá heo chúc mừng",
                                    modifier = Modifier.size(72.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Hoàn thành Ngày $day!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Số mục đã hoàn thành: ${tasks.size} · Điểm trung bình: $avg%",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                            if (retryTasks.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(
                                    text = "Làm lại ${retryTasks.size} mục chưa đạt",
                                    onClick = {
                                        tasks = retryTasks
                                        retryTasks = emptyList()
                                        currentIndex = 0
                                        passedCurrent = false
                                        feedback = ""
                                    },
                                    modifier = Modifier.testTag("study_retry_missed")
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            SecondaryActionButton(
                                text = "Về danh sách ngày",
                                onClick = onBack,
                                modifier = Modifier.testTag("study_finish_back")
                            )
                        }
                    }

                    else -> {
                        val currentBook = book!!
                        val task = tasks[currentIndex]
                        val voiceName = settings.voiceFor(currentBook.language)

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${currentIndex + 1}/${tasks.size} · ${task.phaseLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                SpeedSelectorChip(
                                    selected = speed,
                                    onSelect = {
                                        speed = it
                                        onSpeedChanged(it)
                                    }
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (currentIndex + 1).toFloat() / tasks.size.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )

                            DolphinCard {
                                when (task.kind) {
                                    "flashcard" -> {
                                        Text("Thẻ từ vựng · Chạm để lật", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 120.dp)
                                                .clickable { cardFlipped = !cardFlipped }
                                                .testTag("flashcard_surface")
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(18.dp)) {
                                                Text(
                                                    text = if (cardFlipped) task.meaning else task.target,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        SecondaryActionButton(
                                            text = "🔊 Nghe phát âm từ",
                                            onClick = {
                                                audioCoach.speakOrPlayBundled(task.target, currentBook.language, voiceName, speed.rate)
                                            }
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        PrimaryActionButton(
                                            text = "Đã nhớ · Tiếp theo →",
                                            onClick = { advanceNext() },
                                            modifier = Modifier.testTag("flashcard_next")
                                        )
                                    }

                                    "open-speak" -> {
                                        Text(task.meaning, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Thời gian còn: ${openTimerSeconds}s",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = if (openTimerSeconds == 0) DolphinColors.SuccessGreen else MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Tiêu chí tự kiểm: (1) Nêu được bối cảnh, (2) Kể được ít nhất 3 câu mạch lạc, (3) Dùng từ vựng đã học.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        PrimaryActionButton(
                                            text = if (openTimerRunning) "⏸ Tạm dừng đồng hồ" else "▶ Bắt đầu 1 phút nói",
                                            onClick = { openTimerRunning = !openTimerRunning }
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        SecondaryActionButton(
                                            text = "Hoàn thành bài kiểm tra 3 tháng →",
                                            onClick = { advanceNext() }
                                        )
                                    }

                                    else -> {
                                        if (task.kind == "recall-word") {
                                            Text("Nghĩa tiếng Việt: ${task.meaning}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Hãy nói từ tiếng Anh tương ứng.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else if (task.hidePrompt) {
                                            Text("Nghe câu mẫu rồi nhắc lại không nhìn chữ.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                        } else {
                                            if (currentBook.language.supportsDictionary) {
                                                val words = remember(task.target) { SpeechMatcher.extractWords(task.target, currentBook.language) }
                                                Text(
                                                    text = task.target,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    words.distinctBy { it.first.lowercase(Locale.ROOT) }.take(8).forEach { (word, _) ->
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer,
                                                            modifier = Modifier.clickable {
                                                                scope.launch {
                                                                    val def = assets.lookupWordMeaning(word)
                                                                    wordLookup = word to def
                                                                }
                                                            }
                                                        ) {
                                                            Text(
                                                                text = word,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(task.target, style = MaterialTheme.typography.titleLarge)
                                            }
                                            if (task.meaning.isNotBlank()) {
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    text = task.meaning,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))
                                        SecondaryActionButton(
                                            text = "🔊 Nghe mẫu",
                                            onClick = {
                                                audioCoach.speakOrPlayBundled(
                                                    text = task.target,
                                                    language = currentBook.language,
                                                    voiceName = voiceName,
                                                    rate = speed.rate,
                                                    onError = { status = it }
                                                )
                                            },
                                            modifier = Modifier.testTag("study_listen_sample")
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        PrimaryActionButton(
                                            text = if (isListening) "■ Dừng thu" else "🎙 Nói để chấm điểm",
                                            onClick = {
                                                if (isListening) {
                                                    audioCoach.stopListening()
                                                    audioCoach.stopWavRecording()
                                                    return@PrimaryActionButton
                                                }
                                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                                    != PackageManager.PERMISSION_GRANTED
                                                ) {
                                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    return@PrimaryActionButton
                                                }
                                                audioCoach.startWavRecording { }
                                                audioCoach.startListening(
                                                    language = currentBook.language,
                                                    onStatus = { status = it },
                                                    onResult = { matches ->
                                                        audioCoach.stopWavRecording()
                                                        evaluateAttempt(task, matches)
                                                    },
                                                    onError = { err ->
                                                        audioCoach.stopWavRecording()
                                                        status = err
                                                    }
                                                )
                                            },
                                            modifier = Modifier.testTag("study_mic_button")
                                        )

                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            SecondaryActionButton(
                                                text = "▶ Nghe lại bản thu",
                                                enabled = lastRecording != null,
                                                onClick = { audioCoach.replayLastRecording(onError = { status = it }) },
                                                modifier = Modifier.weight(1f)
                                            )
                                            SecondaryActionButton(
                                                text = "⌨ Gõ câu",
                                                onClick = { showTypeBox = !showTypeBox },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        if (showTypeBox) {
                                            Spacer(Modifier.height(8.dp))
                                            OutlinedTextField(
                                                value = typedInput,
                                                onValueChange = { typedInput = it },
                                                label = { Text("Gõ câu trả lời") },
                                                modifier = Modifier.fillMaxWidth().testTag("study_type_input")
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            PrimaryActionButton(
                                                text = "Kiểm tra câu gõ",
                                                onClick = { evaluateAttempt(task, listOf(typedInput)) },
                                                modifier = Modifier.testTag("study_type_submit")
                                            )
                                        }

                                        if (recognized.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Text("Máy nghe được: $recognized", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (status.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (feedback.isNotBlank()) {
                                            Spacer(Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (passedCurrent) DolphinColors.SuccessBg else DolphinColors.ErrorBg,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = feedback,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (passedCurrent) DolphinColors.SuccessGreen else DolphinColors.ErrorRose,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        if (passedCurrent) {
                                            PrimaryActionButton(
                                                text = "Câu tiếp theo →",
                                                onClick = { advanceNext() },
                                                modifier = Modifier.testTag("study_next_button")
                                            )
                                        } else {
                                            SecondaryActionButton(
                                                text = "Bỏ qua sang mục tiếp →",
                                                onClick = {
                                                    if (retryTasks.none { it.id == task.id }) {
                                                        retryTasks = retryTasks + task
                                                    }
                                                    advanceNext()
                                                },
                                                modifier = Modifier.testTag("study_skip_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    wordLookup?.let { (word, meaning) ->
        WordMeaningDialog(
            word = word,
            meaning = meaning,
            onListen = {
                audioCoach.speakOrPlayBundled(
                    text = word,
                    language = book?.language ?: StudyLanguage.EN,
                    voiceName = settings.voiceFor(book?.language ?: StudyLanguage.EN),
                    rate = speed.rate
                )
            },
            onDismiss = { wordLookup = null }
        )
    }
}
