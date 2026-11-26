package vn.bbdolphin.offline.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.CurriculumProgressStore
import vn.bbdolphin.offline.data.LearnerSettingsStore
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.domain.DailyStudyGoal
import vn.bbdolphin.offline.domain.ListeningStory
import vn.bbdolphin.offline.domain.ListeningWord
import vn.bbdolphin.offline.domain.SpeechMatcher
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors
import java.time.LocalDate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

private val LISTENING_STAGES = listOf(
    "Nghe có phụ đề Anh – Việt",
    "Game từ vựng",
    "Nghe và nhắc lại",
    "Nghe câu hỏi và trả lời",
    "Nghe không phụ đề và nhắc lại"
)

@Composable
fun ListeningScreen(
    stories: List<ListeningStory>,
    completedStories: Set<String>,
    dailyGoalMinutes: Int,
    audioCoach: AudioCoach,
    progressStore: CurriculumProgressStore,
    settingsStore: LearnerSettingsStore,
    reportStore: LearningReportStore,
    translate: (String) -> String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isListeningMic by audioCoach.isListening.collectAsStateWithLifecycle()
    val lastRecording by audioCoach.lastRecording.collectAsStateWithLifecycle()

    var selectedStory by remember { mutableStateOf<ListeningStory?>(null) }
    var stage by remember { mutableIntStateOf(0) }
    var position by remember { mutableIntStateOf(0) }
    var heard by remember { mutableStateOf(false) }
    var passed by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var showQuestionMeaning by remember { mutableStateOf(false) }
    var showTypeFallback by remember { mutableStateOf(false) }
    var typedAnswer by remember { mutableStateOf("") }
    var goalMenuOpen by remember { mutableStateOf(false) }

    val initialGoal = remember { progressStore.getListeningGoalSnapshot() }
    val goalTracker = remember {
        DailyStudyGoal(initialGoal.first, dailyGoalMinutes, initialGoal.third).apply {
            add(LocalDate.now().toString(), 0L)
            select(dailyGoalMinutes)
        }
    }
    var remainingMillis by remember { mutableLongStateOf(goalTracker.remainingMillis()) }
    var goalComplete by remember { mutableStateOf(goalTracker.isComplete()) }
    var goalMinsState by remember { mutableIntStateOf(goalTracker.minutes) }

    // Timer ticks only when a story is open and active
    LaunchedEffect(selectedStory, stage) {
        var lastTick = SystemClock.elapsedRealtime()
        while (selectedStory != null && stage < LISTENING_STAGES.size) {
            delay(1000L)
            val now = SystemClock.elapsedRealtime()
            val delta = now - lastTick
            lastTick = now
            val today = LocalDate.now().toString()
            goalTracker.add(today, delta)
            progressStore.saveListeningGoalSnapshot(goalTracker.day, goalTracker.minutes, goalTracker.elapsedMillis)
            reportStore.syncListeningGoal(goalTracker.day, goalTracker.minutes, goalTracker.elapsedMillis)
            selectedStory?.let { reportStore.recordListeningHistory(it.title, delta) }
            remainingMillis = goalTracker.remainingMillis()
            goalComplete = goalTracker.isComplete()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopListening()
            audioCoach.stopPlayback()
        }
    }

    fun openStory(story: ListeningStory) {
        audioCoach.stopPlayback()
        audioCoach.stopListening()
        selectedStory = story
        stage = progressStore.getListeningStage(story.id).coerceIn(0, LISTENING_STAGES.size)
        position = progressStore.getListeningPosition(story.id).coerceAtLeast(0)
        heard = false
        passed = false
        notice = ""
        showQuestionMeaning = false
        showTypeFallback = false
        typedAnswer = ""
    }

    fun evaluateSpeech(answers: List<String>, candidates: List<String>) {
        val clean = candidates.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) {
            notice = "Chưa nhận ra lời nói. Hãy thử lại."
            return
        }
        val bestTranscript = clean.maxByOrNull { t ->
            answers.maxOfOrNull { a -> SpeechMatcher.compareListeningScore(a, t) } ?: 0
        }.orEmpty()
        val score = answers.maxOfOrNull { a -> SpeechMatcher.compareListeningScore(a, bestTranscript) } ?: 0
        reportStore.recordScore(score)
        passed = score >= 80
        notice = "${translate("Máy nghe được:")} $bestTranscript\n${translate("Khớp từ")} $score%\n" +
            if (passed) translate("Bạn làm được rồi!") else translate("Nghe lại mẫu và thử thêm nhé.")
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            notice = "Cần quyền micro để luyện nghe nói."
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = selectedStory?.title ?: translate("Lộ trình luyện nghe"),
                onBack = {
                    if (selectedStory != null) {
                        audioCoach.stopPlayback()
                        audioCoach.stopListening()
                        selectedStory = null
                    } else {
                        onBack()
                    }
                }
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Goal Banner
                    val remSec = (remainingMillis + 999L) / 1000L
                    DolphinCard(contentPadding = 12.dp) {
                        Text(
                            text = if (goalComplete) {
                                "✓ ${translate("Đã hoàn thành mục tiêu")} $goalMinsState ${translate("phút")} ${translate("hôm nay · có thể học thêm")}"
                            } else {
                                "${translate("Mục tiêu")} $goalMinsState ${translate("phút")}${translate(" · còn ")}${remSec / 60} ${translate("phút")} ${remSec % 60} ${translate("giây")}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val story = selectedStory
                    if (story == null) {
                        Text(
                            text = translate("MP3 và ảnh · học qua 5 bước"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = translate("Bài mẫu tự biên soạn · Giọng đọc tổng hợp"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        DolphinCard {
                            Text(
                                text = translate("Mục tiêu học mỗi ngày"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { goalMenuOpen = true }
                                        .testTag("listening_goal_selector")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text("$goalMinsState ${translate("phút")}", modifier = Modifier.weight(1f))
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(expanded = goalMenuOpen, onDismissRequest = { goalMenuOpen = false }) {
                                    DailyStudyGoal.OPTIONS.forEach { mins ->
                                        DropdownMenuItem(
                                            text = { Text("$mins ${translate("phút")}") },
                                            onClick = {
                                                goalMenuOpen = false
                                                goalTracker.select(mins)
                                                goalMinsState = mins
                                                remainingMillis = goalTracker.remainingMillis()
                                                goalComplete = goalTracker.isComplete()
                                                settingsStore.setDailyMinutes(mins)
                                                progressStore.saveListeningGoalSnapshot(
                                                    goalTracker.day,
                                                    mins,
                                                    goalTracker.elapsedMillis
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        stories.forEach { item ->
                            val done = completedStories.contains(item.id)
                            PrimaryActionButton(
                                text = "${item.level} · ${item.title}" + if (done) " ✓" else "",
                                onClick = { openStory(item) },
                                modifier = Modifier.testTag("listening_story_${item.id}")
                            )
                        }
                    } else if (stage >= LISTENING_STAGES.size) {
                        DolphinCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.mascot_dolphin_result),
                                    contentDescription = "Cá heo chúc mừng",
                                    modifier = Modifier.size(68.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = translate("Bạn đã hoàn thành cả 5 bước."),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            SecondaryActionButton(
                                text = translate("Học lại"),
                                onClick = {
                                    stage = 0
                                    position = 0
                                    heard = false
                                    passed = false
                                    notice = ""
                                    progressStore.saveListeningProgress(story.id, 0, 0, false)
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            PrimaryActionButton(
                                text = translate("Chọn bài nghe"),
                                onClick = { selectedStory = null }
                            )
                        }
                    } else {
                        val totalItems = when (stage) {
                            1 -> story.words.size
                            3 -> story.questions.size
                            else -> story.lines.size
                        }.coerceAtLeast(1)
                        val safePos = position.coerceIn(0, totalItems - 1)

                        Text(
                            text = "${stage + 1}/5 · ${translate(LISTENING_STAGES[stage])}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${safePos + 1}/$totalItems",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Story Illustration
                        val bmp = remember(story.image) {
                            runCatching {
                                context.assets.open("listening/${story.image}").use { BitmapFactory.decodeStream(it) }
                            }.getOrNull()
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = story.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (stage == 1) 110.dp else 170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        DolphinCard {
                            when (stage) {
                                1 -> {
                                    val word = story.words[safePos]
                                    val options = remember(story.id, safePos) {
                                        val others = story.words.filter { it != word }.shuffled().take(2)
                                        (others + word).shuffled()
                                    }
                                    Text(
                                        text = word.english,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = translate("Nghe và chọn nghĩa đúng"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    PrimaryActionButton(
                                        text = "🔊 ${translate("Nghe từ")}",
                                        onClick = {
                                            audioCoach.playListeningAsset("listening/${story.id}-word-$safePos.mp3")
                                        },
                                        modifier = Modifier.testTag("listening_play_word")
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    options.forEachIndexed { idx, opt: ListeningWord ->
                                        SecondaryActionButton(
                                            text = opt.meaning,
                                            onClick = {
                                                if (!passed) {
                                                    if (opt == word) {
                                                        reportStore.recordLearnedWord(word.english)
                                                        passed = true
                                                        notice = "${translate("Đúng rồi!")} ${word.english} — ${word.meaning}"
                                                    } else {
                                                        notice = translate("Thử lại nhé. Bấm nghe từ rồi chọn nghĩa.")
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .padding(bottom = 8.dp)
                                                .testTag("listening_vocab_opt_$idx")
                                        )
                                    }
                                }

                                3 -> {
                                    val q = story.questions[safePos]
                                    Text(
                                        text = translate("Nghe câu hỏi và trả lời bằng tiếng Anh."),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (showQuestionMeaning) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = q.vietnamese,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    PrimaryActionButton(
                                        text = "🔊 ${translate("Nghe câu hỏi")}",
                                        onClick = {
                                            audioCoach.playListeningAsset(
                                                "listening/${story.id}-question-$safePos.mp3",
                                                onDone = { heard = true },
                                                onError = { msg -> notice = msg }
                                            )
                                        },
                                        modifier = Modifier.testTag("listening_play_question")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    SecondaryActionButton(
                                        text = translate("Gợi ý nghĩa câu hỏi"),
                                        onClick = { showQuestionMeaning = true }
                                    )
                                }

                                else -> {
                                    val line = story.lines[safePos]
                                    Text(
                                        text = if (stage == 4) translate("Nghe câu rồi nhắc lại bằng tiếng Anh.") else line.english,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (stage == 0) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = line.vietnamese,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    PrimaryActionButton(
                                        text = if (stage == 0) "▶ ${translate("Nghe từ câu này")}" else "🔊 ${translate("Nghe câu mẫu")}",
                                        onClick = {
                                            audioCoach.playListeningAsset(
                                                "listening/${story.id}-line-$safePos.mp3",
                                                onDone = {
                                                    heard = true
                                                    if (stage == 0) passed = true
                                                },
                                                onError = { msg -> notice = msg }
                                            )
                                        },
                                        modifier = Modifier.testTag("listening_play_line")
                                    )
                                }
                            }

                            if (stage == 2 || stage == 3 || stage == 4) {
                                val targetAnswers = if (stage == 3) story.questions[safePos].answers
                                else listOf(story.lines[safePos].english)

                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(
                                    text = if (isListeningMic) "■ ${translate("Dừng và kiểm tra")}" else "🎙 ${translate("Thu câu trả lời")}",
                                    onClick = {
                                        if (isListeningMic) {
                                            audioCoach.stopListening()
                                            audioCoach.stopWavRecording()
                                            return@PrimaryActionButton
                                        }
                                        if (!heard) {
                                            notice = translate("Nghe mẫu trước rồi nói nhé.")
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
                                            language = StudyLanguage.EN,
                                            onStatus = { msg -> notice = msg },
                                            onResult = { matches ->
                                                audioCoach.stopWavRecording()
                                                evaluateSpeech(targetAnswers, matches)
                                            },
                                            onError = { err ->
                                                audioCoach.stopWavRecording()
                                                notice = err
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("listening_mic_button")
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    SecondaryActionButton(
                                        text = "▶ ${translate("Nghe lại bản thu")}",
                                        enabled = lastRecording != null,
                                        onClick = {
                                            audioCoach.replayLastRecording(onError = { msg -> notice = msg })
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryActionButton(
                                        text = "⌨ Gõ câu trả lời",
                                        onClick = { showTypeFallback = !showTypeFallback },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (showTypeFallback) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = typedAnswer,
                                        onValueChange = { typedAnswer = it },
                                        label = { Text("Gõ câu tiếng Anh") },
                                        modifier = Modifier.fillMaxWidth().testTag("listening_type_input")
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    PrimaryActionButton(
                                        text = "Kiểm tra",
                                        onClick = { evaluateSpeech(targetAnswers, listOf(typedAnswer)) },
                                        modifier = Modifier.testTag("listening_type_submit")
                                    )
                                }
                            }

                            if (stage != 1 && stage != 3) {
                                Spacer(Modifier.height(8.dp))
                                SecondaryActionButton(
                                    text = "■ ${translate("Dừng âm thanh")}",
                                    onClick = { audioCoach.stopPlayback() }
                                )
                            }

                            if (notice.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (passed) DolphinColors.SuccessBg else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = notice,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (passed) DolphinColors.SuccessGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        if (passed) {
                            PrimaryActionButton(
                                text = "${translate("Tiếp theo")} →",
                                onClick = {
                                    var nextPos = safePos + 1
                                    var nextStage = stage
                                    if (nextPos >= totalItems) {
                                        nextPos = 0
                                        nextStage++
                                    }
                                    val doneAll = nextStage >= LISTENING_STAGES.size
                                    if (doneAll) reportStore.recordCompleted("listening:${story.id}")
                                    progressStore.saveListeningProgress(story.id, nextStage, nextPos, doneAll)
                                    stage = nextStage
                                    position = nextPos
                                    heard = false
                                    passed = false
                                    notice = ""
                                    showQuestionMeaning = false
                                    showTypeFallback = false
                                    typedAnswer = ""
                                },
                                modifier = Modifier.testTag("listening_next_button")
                            )
                        }

                        SecondaryActionButton(
                            text = translate("Lưu và về danh sách bài"),
                            onClick = {
                                audioCoach.stopPlayback()
                                audioCoach.stopListening()
                                selectedStory = null
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
