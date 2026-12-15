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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.CurriculumProgressStore
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.domain.CurriculumTopic
import vn.bbdolphin.offline.domain.LearningHelpers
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

private data class GuidedExercise(
    val label: String,
    val prompt: String,
    val target: String,
    val shortBlank: String? = null,
    val isWordTileBuilder: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedLessonScreen(
    topic: CurriculumTopic,
    voiceName: String,
    initialSpeed: SpeedOption,
    audioCoach: AudioCoach,
    progressStore: CurriculumProgressStore,
    reportStore: LearningReportStore,
    onSpeedChanged: (SpeedOption) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isListening by audioCoach.isListening.collectAsStateWithLifecycle()
    var speed by remember { mutableStateOf(initialSpeed) }
    var position by remember(topic.slug) {
        mutableIntStateOf(progressStore.getGuidedPosition(topic.slug).coerceIn(0, 4))
    }
    var hearts by remember(topic.slug) { mutableIntStateOf(5) }
    var sessionXp by remember(topic.slug) { mutableIntStateOf(0) }
    var awaitingNext by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var recognizedAnswer by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var correctionModel by remember { mutableStateOf("") }
    var showTypeBox by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val modelEntry = topic.entries.getOrNull(0)
    val clozeEntry = topic.entries.getOrNull(1) ?: modelEntry
    val responseEntry = topic.entries.getOrNull(2) ?: clozeEntry

    val exercises = remember(topic.slug) {
        if (clozeEntry == null || responseEntry == null) emptyList()
        else {
            val tokens = SpeechMatcher.extractWords(clozeEntry.text, StudyLanguage.EN)
            val blank = tokens.firstOrNull { it.first.equals(topic.grammarAnswer, ignoreCase = false) }
                ?: tokens.firstOrNull { it.first.equals(topic.grammarAnswer, ignoreCase = true) }
            val clozePrompt = if (blank != null) {
                clozeEntry.text.substring(0, blank.second) + "____" +
                    clozeEntry.text.substring(blank.second + blank.first.length)
            } else clozeEntry.text

            val tileEntry = modelEntry ?: clozeEntry
            val tilePromptVi = tileEntry.translation.ifBlank { topic.title }

            listOf(
                GuidedExercise(
                    label = "Ngữ pháp · Điền từ",
                    prompt = clozePrompt,
                    target = clozeEntry.text,
                    shortBlank = blank?.first ?: topic.grammarAnswer
                ),
                GuidedExercise(
                    label = "Ghép từ · Tạo câu",
                    prompt = "Sắp xếp các thẻ từ thành câu hoàn chỉnh:\n$tilePromptVi",
                    target = tileEntry.text,
                    isWordTileBuilder = true
                ),
                GuidedExercise(
                    label = "Luyện nói · Vận dụng",
                    prompt = "Diễn đạt bằng tiếng Anh: ${responseEntry.translation}",
                    target = responseEntry.text
                )
            )
        }
    }

    val currentExercise = exercises.getOrNull(position - 1)
    val tileBank = remember(position, currentExercise?.target) {
        if (currentExercise?.isWordTileBuilder == true) {
            LearningHelpers.tokenizeForTiles(currentExercise.target).shuffled()
        } else emptyList()
    }
    val selectedTileIndices = remember(position, currentExercise?.target) {
        mutableStateListOf<Int>()
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) status = "Cần quyền micro để luyện nói."
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopListening()
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            if (elapsed >= 2000L) {
                reportStore.addStudySession(topic.title, "Cambridge", elapsed)
            }
        }
    }

    fun checkCandidates(candidates: List<String>) {
        if (awaitingNext || position !in 1..exercises.size || hearts <= 0) return
        val ex = exercises[position - 1]
        val checked = candidates.map { it.trim() }.filter { it.isNotEmpty() }.map { text ->
            val fullMatch = SpeechMatcher.matchWords(ex.target, text, StudyLanguage.EN)
            val shortMatch = ex.shortBlank?.let {
                SpeechMatcher.matchWords(it, text, StudyLanguage.EN).correct
            } ?: false
            val correct = if (ex.shortBlank != null) {
                shortMatch || (fullMatch.score == 100 && fullMatch.correct)
            } else fullMatch.correct
            fullMatch.copy(correct = correct, transcript = text)
        }
        val best = checked.sortedWith(
            compareByDescending<vn.bbdolphin.offline.domain.WordMatchResult> { it.correct }
                .thenByDescending { it.score }
        ).firstOrNull() ?: return

        reportStore.recordScore(best.score)
        reportStore.recordAttemptOutcome(
            prompt = ex.prompt,
            target = ex.target,
            source = topic.title,
            score = if (best.correct) maxOf(85, best.score) else best.score
        )
        if (best.correct) {
            sessionXp += 10
            reportStore.addXp(10)
        } else {
            hearts = (hearts - 1).coerceAtLeast(0)
        }

        val missing = best.expected.firstOrNull { !it.matched }?.text
        recognizedAnswer = best.transcript
        correctionModel = ex.target
        feedback = when {
            best.correct -> "Đúng rồi! (+10 XP) Nghe lại câu hoàn chỉnh nếu bạn muốn."
            ex.isWordTileBuilder -> "Thứ tự từ chưa khớp hoàn toàn. Hãy sắp xếp lại hoặc bấm Nghe mẫu."
            ex.shortBlank != null -> "Chỗ trống cần từ “${ex.shortBlank}”. Nghe cả câu rồi thử lại."
            missing != null -> "Máy chưa nhận ra “$missing”. Nghe câu mẫu rồi thử nói hoặc gõ lại."
            else -> "Một số từ máy nghe được khác câu mẫu. Nghe lại rồi thử lần nữa."
        }
        awaitingNext = best.correct
        status = ""
        if (!best.correct) {
            audioCoach.speakOrPlayBundled(ex.target, StudyLanguage.EN, voiceName, speed.rate)
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = topic.title,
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SpeedSelectorChip(
                            selected = speed,
                            onSelect = {
                                speed = it
                                onSpeedChanged(it)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DolphinColors.ErrorBg,
                                border = BorderStroke(1.dp, DolphinColors.ErrorRose.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "❤️ $hearts/5",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DolphinColors.ErrorRose,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DolphinColors.SoftSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "⚡ +$sessionXp XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { position.toFloat() / maxOf(1, exercises.size + 1).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )

                    if (hearts <= 0 && position in 1..exercises.size) {
                        DolphinCard {
                            Text(
                                text = "Bạn đã dùng hết 5 tim lượt này",
                                style = MaterialTheme.typography.titleLarge,
                                color = DolphinColors.ErrorRose
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Nghe lại câu mẫu và hồi phục tim miễn phí để tiếp tục luyện tập.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            PrimaryActionButton(
                                text = "❤️ Hồi phục 5 tim miễn phí",
                                onClick = {
                                    hearts = 5
                                    feedback = ""
                                },
                                modifier = Modifier.testTag("guided_refill_hearts")
                            )
                        }
                    } else if (position == 0 && modelEntry != null) {
                        DolphinCard {
                            Text(
                                text = topic.grammarTitle.ifBlank { "Mẫu câu trọng tâm" },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = topic.guidance,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = modelEntry.text,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (modelEntry.translation.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = modelEntry.translation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            SecondaryActionButton(
                                text = "🔊 Nghe câu mẫu",
                                onClick = {
                                    audioCoach.speakOrPlayBundled(modelEntry.text, StudyLanguage.EN, voiceName, speed.rate)
                                },
                                modifier = Modifier.testTag("guided_listen_model")
                            )
                            Spacer(Modifier.height(8.dp))
                            PrimaryActionButton(
                                text = "Bắt đầu luyện tập →",
                                onClick = {
                                    audioCoach.stopPlayback()
                                    position = 1
                                    progressStore.setGuidedPosition(topic.slug, 1)
                                },
                                modifier = Modifier.testTag("guided_start_practice")
                            )
                        }
                    } else if (position in 1..exercises.size) {
                        val ex = exercises[position - 1]
                        DolphinCard {
                            Text(
                                text = "$position/${exercises.size} · ${ex.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = ex.prompt,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))

                            if (!awaitingNext) {
                                if (ex.isWordTileBuilder) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 64.dp)
                                            .testTag("guided_tile_tray")
                                    ) {
                                        if (selectedTileIndices.isEmpty()) {
                                            Text(
                                                text = "Chạm các thẻ từ bên dưới theo đúng thứ tự…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(10.dp)
                                            ) {
                                                selectedTileIndices.forEachIndexed { posInAnswer, bankIdx ->
                                                    val token = tileBank.getOrNull(bankIdx).orEmpty()
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 44.dp)
                                                            .clickable {
                                                                selectedTileIndices.removeAt(posInAnswer)
                                                            }
                                                            .testTag("guided_selected_tile_$posInAnswer")
                                                    ) {
                                                        Text(
                                                            text = token,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        tileBank.forEachIndexed { bankIdx, token ->
                                            val used = selectedTileIndices.contains(bankIdx)
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (used) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 44.dp)
                                                    .clickable(enabled = !used) {
                                                        selectedTileIndices.add(bankIdx)
                                                    }
                                                    .testTag("guided_bank_tile_$bankIdx")
                                            ) {
                                                Text(
                                                    text = if (used) "···" else token,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (used) MaterialTheme.colorScheme.onSurfaceVariant
                                                    else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        SecondaryActionButton(
                                            text = "Xoá chọn",
                                            enabled = selectedTileIndices.isNotEmpty(),
                                            onClick = { selectedTileIndices.clear() },
                                            modifier = Modifier.weight(1f).testTag("guided_tile_clear")
                                        )
                                        PrimaryActionButton(
                                            text = "Kiểm tra",
                                            enabled = selectedTileIndices.isNotEmpty(),
                                            onClick = {
                                                val built = LearningHelpers.normalizeTilesAnswer(
                                                    selectedTileIndices.mapNotNull { tileBank.getOrNull(it) }
                                                )
                                                checkCandidates(listOf(built))
                                            },
                                            modifier = Modifier.weight(1f).testTag("guided_tile_check")
                                        )
                                    }
                                } else {
                                    PrimaryActionButton(
                                        text = if (isListening) "■ Dừng nghe" else "🎙 Nói câu trả lời",
                                        onClick = {
                                            if (isListening) {
                                                audioCoach.stopListening()
                                                return@PrimaryActionButton
                                            }
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                                != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                return@PrimaryActionButton
                                            }
                                            audioCoach.startListening(
                                                language = StudyLanguage.EN,
                                                onStatus = { status = it },
                                                onResult = { checkCandidates(it) },
                                                onError = { status = it }
                                            )
                                        },
                                        modifier = Modifier.testTag("guided_mic_button")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    SecondaryActionButton(
                                        text = "⌨ Gõ câu trả lời",
                                        onClick = { showTypeBox = !showTypeBox },
                                        modifier = Modifier.testTag("guided_type_toggle")
                                    )
                                    if (showTypeBox) {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = typedInput,
                                            onValueChange = { typedInput = it },
                                            label = { Text("Nhập từ hoặc cả câu") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("guided_type_input")
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        PrimaryActionButton(
                                            text = "Kiểm tra",
                                            onClick = { checkCandidates(listOf(typedInput)) },
                                            modifier = Modifier.testTag("guided_type_submit")
                                        )
                                    }
                                }
                            }

                            if (status.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            if (feedback.isNotBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (awaitingNext) DolphinColors.SuccessBg else DolphinColors.ErrorBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        if (recognizedAnswer.isNotBlank()) {
                                            Text(
                                                text = "Bạn trả lời: $recognizedAnswer",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = feedback,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (awaitingNext) DolphinColors.SuccessGreen else DolphinColors.ErrorRose
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Mẫu câu: $correctionModel",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                SecondaryActionButton(
                                    text = "🔊 Nghe lại câu hoàn chỉnh",
                                    onClick = {
                                        audioCoach.speakOrPlayBundled(ex.target, StudyLanguage.EN, voiceName, speed.rate)
                                    }
                                )
                            }

                            if (awaitingNext) {
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(
                                    text = "Tiếp theo →",
                                    onClick = {
                                        audioCoach.stopPlayback()
                                        val next = position + 1
                                        position = next
                                        progressStore.setGuidedPosition(topic.slug, next)
                                        if (next > exercises.size) {
                                            progressStore.markTopicCompleted(topic.slug)
                                            reportStore.recordCompleted("cambridge:${topic.slug}")
                                            sessionXp += 20
                                            reportStore.addXp(20)
                                        }
                                        awaitingNext = false
                                        feedback = ""
                                        recognizedAnswer = ""
                                        typedInput = ""
                                        showTypeBox = false
                                        selectedTileIndices.clear()
                                    },
                                    modifier = Modifier.testTag("guided_next_button")
                                )
                            }
                        }
                    } else {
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
                                        text = "Bạn đã hoàn thành bài học!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Bạn đạt +$sessionXp XP · Tiến độ Cambridge đã được lưu.",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            PrimaryActionButton(
                                text = "Quay lại lộ trình",
                                onClick = onBack,
                                modifier = Modifier.testTag("guided_finish_back")
                            )
                            Spacer(Modifier.height(8.dp))
                            SecondaryActionButton(
                                text = "Học lại từ đầu",
                                onClick = {
                                    position = 0
                                    hearts = 5
                                    sessionXp = 0
                                    progressStore.setGuidedPosition(topic.slug, 0)
                                    awaitingNext = false
                                    feedback = ""
                                    selectedTileIndices.clear()
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
