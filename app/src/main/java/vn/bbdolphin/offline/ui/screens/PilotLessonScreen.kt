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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.CurriculumProgressStore
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.domain.PilotLesson
import vn.bbdolphin.offline.domain.PilotState
import vn.bbdolphin.offline.domain.SpeechMatcher
import vn.bbdolphin.offline.domain.SpeedOption
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.components.SpeedSelectorChip
import vn.bbdolphin.offline.ui.theme.DolphinColors
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@Composable
fun PilotLessonScreen(
    lesson: PilotLesson,
    voiceName: String,
    initialSpeed: SpeedOption,
    audioCoach: AudioCoach,
    progressStore: CurriculumProgressStore,
    reportStore: LearningReportStore,
    onSpeedChanged: (SpeedOption) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isListening by audioCoach.isListening.collectAsStateWithLifecycle()
    val lastRecording by audioCoach.lastRecording.collectAsStateWithLifecycle()

    var pilotState by remember(lesson.id) { mutableStateOf(progressStore.getPilotState(lesson.id)) }
    var nameInput by remember(pilotState.name) { mutableStateOf(pilotState.name) }
    var colourInput by remember(pilotState.colour) { mutableStateOf(pilotState.colour) }
    var speed by remember { mutableStateOf(initialSpeed) }

    var passed by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf(false) }
    var activeDialogueIndex by remember { mutableIntStateOf(-1) }
    var feedback by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf("") }
    var hintModel by remember { mutableStateOf("") }
    var typedInput by remember { mutableStateOf("") }
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) status = "Cần quyền micro để nói câu trả lời."
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopListening()
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            if (elapsed >= 2000L) {
                reportStore.addStudySession(lesson.title, "Bài mẫu", elapsed)
            }
        }
    }

    fun resetStepUi() {
        passed = false
        heard = false
        activeDialogueIndex = -1
        feedback = ""
        status = ""
        transcript = ""
        hintModel = ""
        typedInput = ""
    }

    fun playDialogueSequentially(unlockOnEnd: Boolean) {
        scope.launch {
            for (idx in lesson.dialogue.indices) {
                activeDialogueIndex = idx
                val ok = suspendCoroutine<Boolean> { cont ->
                    audioCoach.speakOrPlayBundled(
                        text = lesson.dialogue[idx].text,
                        language = StudyLanguage.EN,
                        voiceName = voiceName,
                        rate = speed.rate,
                        onDone = { cont.resume(true) },
                        onError = { err ->
                            status = err
                            cont.resume(false)
                        }
                    )
                }
                if (!ok) {
                    activeDialogueIndex = -1
                    return@launch
                }
            }
            activeDialogueIndex = -1
            heard = true
            if (unlockOnEnd) {
                passed = true
                feedback = "✓ Đã nghe trọn hội thoại. Cùng kiểm tra điều bạn nghe được nhé."
            }
        }
    }

    fun checkSpoken(candidates: List<String>) {
        val step = lesson.steps.getOrNull(pilotState.stage) ?: return
        if (passed) return
        val best = SpeechMatcher.pilotCheck(step, pilotState, candidates)
        if (best == null) {
            feedback = "Chưa nghe rõ. Thử lại hoặc gõ câu trả lời nhé."
            return
        }
        transcript = "Câu trả lời: ${best.transcript}"
        reportStore.recordScore(best.score)
        if (best.correct) {
            passed = true
            feedback = "✓ Đã dùng đúng mẫu và thông tin của lượt luyện này."
        } else {
            feedback = "Khớp từ ${best.score}/100. ${step.hint} Nếu tên bị nhận sai, bạn có thể gõ lại."
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(title = lesson.title, onBack = onBack)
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
                    Text(
                        text = lesson.objective,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SpeedSelectorChip(
                        selected = speed,
                        onSelect = {
                            speed = it
                            onSpeedChanged(it)
                        }
                    )

                    val stage = pilotState.stage
                    val step = lesson.steps.getOrNull(stage)
                    val finished = stage >= lesson.steps.size

                    LinearProgressIndicator(
                        progress = { maxOf(0, stage).toFloat() / maxOf(1, lesson.steps.size).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )

                    when {
                        stage < 0 -> {
                            DolphinCard {
                                Text(
                                    text = "Chọn thẻ và tên gọi của bạn",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Bạn đang đến quầy nhận thẻ ở một xưởng sáng tạo. Chọn thẻ, rồi nghe hai người bạn làm quen.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Tên gọi (1–30 chữ)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("pilot_name_input")
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Chọn màu thẻ của bạn:", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    PilotColourCard(
                                        label = "Thẻ cam",
                                        colour = Color(0xFFEA7C2B),
                                        selected = colourInput == "orange",
                                        testTag = "pilot_card_orange",
                                        onClick = { colourInput = "orange" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PilotColourCard(
                                        label = "Thẻ xanh lá",
                                        colour = Color(0xFF1F9D68),
                                        selected = colourInput == "green",
                                        testTag = "pilot_card_green",
                                        onClick = { colourInput = "green" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (status.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(status, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(14.dp))
                                PrimaryActionButton(
                                    text = "Bắt đầu bài mẫu →",
                                    onClick = {
                                        val clean = nameInput.trim()
                                        if (!SpeechMatcher.isValidPilotName(clean)) {
                                            status = "Tên gọi từ 1–30 chữ, có thể dùng Mai hoặc Leo để thử."
                                            return@PrimaryActionButton
                                        }
                                        val next = PilotState(clean, colourInput, 0)
                                        pilotState = next
                                        progressStore.savePilotState(lesson.id, next)
                                        resetStepUi()
                                    },
                                    modifier = Modifier.testTag("pilot_start_button")
                                )
                            }
                        }

                        finished -> {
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
                                            text = "Hoàn thành bài mẫu!",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Bạn đã tự giới thiệu tên (${pilotState.name}) và nói được về chiếc thẻ của mình rồi.",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                PrimaryActionButton(
                                    text = "Quay lại lộ trình",
                                    onClick = onBack,
                                    modifier = Modifier.testTag("pilot_done_back")
                                )
                                Spacer(Modifier.height(8.dp))
                                SecondaryActionButton(
                                    text = "Học lại bài mẫu",
                                    onClick = {
                                        val reset = pilotState.copy(stage = -1)
                                        pilotState = reset
                                        progressStore.savePilotState(lesson.id, reset)
                                        resetStepUi()
                                    }
                                )
                            }
                        }

                        step != null -> {
                            DolphinCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${stage + 1}/${lesson.steps.size} · ${step.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(step.coach, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(8.dp))

                                val badgeColor = if (pilotState.colour == "green") Color(0xFF1F9D68) else Color(0xFFEA7C2B)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = badgeColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, badgeColor)
                                ) {
                                    Text(
                                        text = "Thẻ của ${pilotState.name} · ${if (pilotState.colour == "green") "Xanh lá" else "Cam"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                if (step.kind == "dialogue") {
                                    Spacer(Modifier.height(10.dp))
                                    lesson.dialogue.forEachIndexed { idx, line ->
                                        val active = idx == activeDialogueIndex
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.background,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "${line.speaker}: ${line.text}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = line.meaning,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                val listenLabel = when {
                                    step.kind == "dialogue" || step.id == "gist" -> "🔊 Nghe hội thoại"
                                    step.question != null -> "🔊 Nghe câu hỏi"
                                    else -> "🔊 Nghe mẫu"
                                }
                                PrimaryActionButton(
                                    text = listenLabel,
                                    onClick = {
                                        if (step.kind == "dialogue" || step.id == "gist") {
                                            playDialogueSequentially(step.kind == "dialogue")
                                        } else {
                                            val text = step.question ?: step.audio ?: "I'm Mai."
                                            audioCoach.speakOrPlayBundled(
                                                text = text,
                                                language = StudyLanguage.EN,
                                                voiceName = voiceName,
                                                rate = speed.rate,
                                                onDone = { heard = true },
                                                onError = { status = it }
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("pilot_listen_button")
                                )

                                if (step.choices.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    step.choices.forEachIndexed { idx, choice ->
                                        SecondaryActionButton(
                                            text = choice,
                                            enabled = !passed,
                                            onClick = {
                                                if (step.audio != null && !heard) {
                                                    feedback = "Nghe mẫu trước rồi chọn nhé."
                                                    return@SecondaryActionButton
                                                }
                                                if (choice == step.correct) {
                                                    passed = true
                                                    feedback = "✓ Đúng rồi! ${step.audio ?: step.correct}"
                                                } else {
                                                    feedback = "Thử lại nhé. ${step.hint}"
                                                }
                                            },
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .testTag("pilot_choice_$idx")
                                        )
                                    }
                                }

                                if (step.kind in listOf("speech", "intro", "apply", "recall")) {
                                    Spacer(Modifier.height(10.dp))
                                    PrimaryActionButton(
                                        text = if (isListening) "■ Dừng thu" else "🎙 Thu câu trả lời",
                                        onClick = {
                                            if (isListening) {
                                                audioCoach.stopListening()
                                                audioCoach.stopWavRecording()
                                                return@PrimaryActionButton
                                            }
                                            if (!heard) {
                                                feedback = "Nghe mẫu hoặc câu hỏi trước rồi nói nhé."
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
                                                onStatus = { status = it },
                                                onResult = { matches ->
                                                    audioCoach.stopWavRecording()
                                                    checkSpoken(matches)
                                                },
                                                onError = { err ->
                                                    audioCoach.stopWavRecording()
                                                    status = err
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("pilot_mic_button")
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
                                            text = "💡 Gợi ý mẫu",
                                            onClick = {
                                                hintModel = SpeechMatcher.pilotAnswers(step, pilotState).firstOrNull() ?: step.hint
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (hintModel.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text("Mẫu gợi ý: $hintModel", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = typedInput,
                                        onValueChange = { typedInput = it },
                                        label = { Text("Hoặc gõ câu trả lời tiếng Anh") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("pilot_type_input")
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    SecondaryActionButton(
                                        text = "Kiểm tra câu gõ",
                                        onClick = {
                                            if (!heard) {
                                                feedback = "Nghe trước rồi thử trả lời nhé."
                                            } else {
                                                checkSpoken(listOf(typedInput))
                                            }
                                        },
                                        modifier = Modifier.testTag("pilot_type_submit")
                                    )
                                }

                                if (transcript.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(transcript, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                                if (status.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (feedback.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (passed) DolphinColors.SuccessBg else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = feedback,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (passed) DolphinColors.SuccessGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (stage > 0) {
                                        SecondaryActionButton(
                                            text = "← Bước trước",
                                            onClick = {
                                                audioCoach.stopPlayback()
                                                val prev = pilotState.copy(stage = maxOf(0, stage - 1))
                                                pilotState = prev
                                                progressStore.savePilotState(lesson.id, prev)
                                                resetStepUi()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (passed) {
                                        PrimaryActionButton(
                                            text = "Tiếp theo →",
                                            onClick = {
                                                audioCoach.stopPlayback()
                                                val nextStage = stage + 1
                                                val next = pilotState.copy(stage = nextStage)
                                                pilotState = next
                                                progressStore.savePilotState(lesson.id, next)
                                                if (nextStage >= lesson.steps.size) {
                                                    reportStore.recordCompleted("pilot:${lesson.id}")
                                                }
                                                resetStepUi()
                                            },
                                            modifier = Modifier.weight(1f).testTag("pilot_next_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = lesson.audioNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PilotColourCard(
    label: String,
    colour: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colour.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colour else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
            Text(
                text = (if (selected) "✓ " else "") + label,
                style = MaterialTheme.typography.titleMedium,
                color = colour
            )
        }
    }
}
