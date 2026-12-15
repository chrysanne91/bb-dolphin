package vn.bbdolphin.offline.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.AiCoachViewModel
import vn.bbdolphin.offline.ui.ChatTurn
import vn.bbdolphin.offline.ui.GrammarPolishResult
import vn.bbdolphin.offline.ui.PolisherUiState
import vn.bbdolphin.offline.ui.TutorScenario
import vn.bbdolphin.offline.ui.TutorStatus
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

@Composable
fun AiCoachScreen(
    initialTab: Int,
    voiceName: String,
    audioCoach: AudioCoach,
    reportStore: LearningReportStore,
    onBack: () -> Unit,
    aiVm: AiCoachViewModel = viewModel()
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val isListening by audioCoach.isListening.collectAsStateWithLifecycle()
    var speechStatus by remember { mutableStateOf("") }
    var micTargetTab by remember { mutableIntStateOf(0) }
    var chatDraft by remember { mutableStateOf("") }
    var polishDraft by remember { mutableStateOf("") }

    val scenario by aiVm.scenario.collectAsStateWithLifecycle()
    val messages by aiVm.messages.collectAsStateWithLifecycle()
    val tutorStatus by aiVm.tutorStatus.collectAsStateWithLifecycle()
    val polisherState by aiVm.polisherState.collectAsStateWithLifecycle()
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            speechStatus = "Cần cấp quyền micro để nhập giọng nói."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopListening()
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            if (elapsed >= 2000L) {
                reportStore.addStudySession("Gia sư AI & Ngữ pháp", "Gia sư AI", elapsed)
            }
        }
    }

    fun toggleSpeechForTab(tabIdx: Int) {
        if (isListening) {
            audioCoach.stopListening()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        micTargetTab = tabIdx
        audioCoach.startListening(
            language = StudyLanguage.EN,
            onStatus = { speechStatus = it },
            onResult = { candidates ->
                val text = candidates.firstOrNull().orEmpty().trim()
                if (text.isNotEmpty()) {
                    if (micTargetTab == 0) chatDraft = text else polishDraft = text
                }
                speechStatus = ""
            },
            onError = { speechStatus = it }
        )
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = "Gia sư AI & Ngữ pháp",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            AdaptiveCenteredColumn {
                Column(modifier = Modifier.fillMaxSize()) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("ai_tab_tutor")
                        ) {
                            Text("Gia sư AI")
                        }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("ai_tab_polisher")
                        ) {
                            Text("Sửa ngữ pháp")
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (selectedTab == 0) {
                        TutorChatPane(
                            scenario = scenario,
                            messages = messages,
                            tutorStatus = tutorStatus,
                            chatDraft = chatDraft,
                            isListening = isListening && micTargetTab == 0,
                            speechStatus = if (micTargetTab == 0) speechStatus else "",
                            onDraftChange = { chatDraft = it },
                            onSelectScenario = aiVm::selectScenario,
                            onSpeakText = { text ->
                                audioCoach.speakOrPlayBundled(text, StudyLanguage.EN, voiceName, 0.92f)
                            },
                            onToggleMic = { toggleSpeechForTab(0) },
                            onSend = {
                                val text = chatDraft.trim()
                                if (text.isNotEmpty()) {
                                    chatDraft = ""
                                    aiVm.sendTutorMessage(text) {
                                        reportStore.addXp(5)
                                    }
                                }
                            }
                        )
                    } else {
                        GrammarPolisherPane(
                            input = polishDraft,
                            polisherState = polisherState,
                            isListening = isListening && micTargetTab == 1,
                            speechStatus = if (micTargetTab == 1) speechStatus else "",
                            onInputChange = { polishDraft = it },
                            onToggleMic = { toggleSpeechForTab(1) },
                            onSpeakText = { text ->
                                audioCoach.speakOrPlayBundled(text, StudyLanguage.EN, voiceName, 0.9f)
                            },
                            onAnalyze = {
                                aiVm.polishGrammar(polishDraft) { result ->
                                    reportStore.recordAiGrammarFeedback(
                                        inputSentence = result.originalInput,
                                        correctedSentence = result.correctedText,
                                        errorCount = result.grammarErrors.size,
                                        suggestionCount = result.expressionSuggestions.size,
                                        tipVi = result.overallTipVi
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorChatPane(
    scenario: TutorScenario,
    messages: List<ChatTurn>,
    tutorStatus: TutorStatus,
    chatDraft: String,
    isListening: Boolean,
    speechStatus: String,
    onDraftChange: (String) -> Unit,
    onSelectScenario: (TutorScenario) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleMic: () -> Unit,
    onSend: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, tutorStatus) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            TutorScenario.entries.forEach { item ->
                FilterChip(
                    selected = scenario == item,
                    onClick = { onSelectScenario(item) },
                    label = { Text(item.titleVi) },
                    modifier = Modifier.testTag("scenario_${item.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(messages, key = { it.id }) { turn ->
                ChatBubble(turn = turn, onSpeak = { onSpeakText(turn.englishText) })
            }

            if (tutorStatus is TutorStatus.Loading) {
                item(key = "loading") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Gia sư đang suy nghĩ…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (tutorStatus is TutorStatus.Streaming) {
                item(key = "streaming") {
                    ChatBubble(
                        turn = ChatTurn(id = -1L, isUser = false, englishText = tutorStatus.text),
                        onSpeak = {}
                    )
                }
            }

            if (tutorStatus is TutorStatus.Error) {
                item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DolphinColors.ErrorBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Lỗi",
                                tint = DolphinColors.ErrorRose
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tutorStatus.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DolphinColors.ErrorRose
                            )
                        }
                    }
                }
            }
        }

        if (speechStatus.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(speechStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onToggleMic,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tutor_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Dừng ghi âm" else "Nói bằng tiếng Anh",
                    tint = if (isListening) DolphinColors.ErrorRose else MaterialTheme.colorScheme.primary
                )
            }
            OutlinedTextField(
                value = chatDraft,
                onValueChange = onDraftChange,
                placeholder = { Text("Nhập câu tiếng Anh của bạn…") },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("tutor_chat_input")
            )
            val busy = tutorStatus is TutorStatus.Loading || tutorStatus is TutorStatus.Streaming
            Button(
                onClick = onSend,
                enabled = chatDraft.isNotBlank() && !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("tutor_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gửi tin nhắn")
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ChatBubble(turn: ChatTurn, onSpeak: () -> Unit) {
    Row(
        horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (turn.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (turn.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = turn.englishText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (turn.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (turn.coachNoteVi.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = turn.coachNoteVi,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!turn.isUser) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clickable(onClick = onSpeak)
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Nghe phát âm",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Nghe mẫu",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarPolisherPane(
    input: String,
    polisherState: PolisherUiState,
    isListening: Boolean,
    speechStatus: String,
    onInputChange: (String) -> Unit,
    onToggleMic: () -> Unit,
    onSpeakText: (String) -> Unit,
    onAnalyze: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        DolphinCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Spellcheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Kiểm tra ngữ pháp & nâng cấp diễn đạt",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Nhập hoặc đọc câu tiếng Anh cần sửa") },
                placeholder = { Text("Ví dụ: Yesterday I go to school and I very happy.") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("polisher_input")
            )
            if (speechStatus.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(speechStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("polisher_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Dừng ghi âm" else "Nói câu cần sửa",
                        tint = if (isListening) DolphinColors.ErrorRose else MaterialTheme.colorScheme.primary
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    PrimaryActionButton(
                        text = if (polisherState is PolisherUiState.Loading) "Đang phân tích…" else "Phân tích & Sửa câu",
                        enabled = input.isNotBlank() && polisherState !is PolisherUiState.Loading,
                        onClick = onAnalyze,
                        modifier = Modifier.testTag("polisher_analyze_button")
                    )
                }
            }
        }

        when (polisherState) {
            is PolisherUiState.Idle -> {
                DolphinCard {
                    Text(
                        text = "Kết quả sửa lỗi ngữ pháp và gợi ý diễn đạt sẽ được lưu vào Trung tâm phản hồi ở tab Tiến trình.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is PolisherUiState.Loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    CircularProgressIndicator()
                }
            }
            is PolisherUiState.Error -> {
                DolphinCard {
                    Text(
                        text = polisherState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DolphinColors.ErrorRose
                    )
                }
            }
            is PolisherUiState.Success -> {
                PolishResultSection(result = polisherState.result, onSpeak = onSpeakText)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PolishResultSection(
    result: GrammarPolishResult,
    onSpeak: (String) -> Unit
) {
    DolphinCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Câu gợi ý chuẩn tự nhiên",
                style = MaterialTheme.typography.titleMedium,
                color = DolphinColors.SuccessGreen
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DolphinColors.SuccessBg
            ) {
                Text(
                    text = "${result.score}/100",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DolphinColors.SuccessGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = result.correctedText,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clickable { onSpeak(result.correctedText) }
                .padding(vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Nghe câu đã sửa",
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text("Nghe câu đã sửa", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        if (result.overallTipVi.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = result.overallTipVi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (result.grammarErrors.isNotEmpty()) {
        DolphinCard {
            Text(
                text = "Lỗi ngữ pháp (${result.grammarErrors.size})",
                style = MaterialTheme.typography.titleMedium,
                color = DolphinColors.FeedbackTeal
            )
            Spacer(Modifier.height(8.dp))
            result.grammarErrors.forEach { err ->
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = DolphinColors.FeedbackTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${err.wrong} → ${err.fix}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (err.explanationVi.isNotBlank()) {
                            Text(
                                text = err.explanationVi,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (result.expressionSuggestions.isNotEmpty()) {
        DolphinCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = DolphinColors.FeedbackOlive
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Gợi ý diễn đạt tự nhiên (${result.expressionSuggestions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DolphinColors.FeedbackOlive
                )
            }
            Spacer(Modifier.height(8.dp))
            result.expressionSuggestions.forEach { sugg ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = if (sugg.original.isNotBlank()) "${sugg.original} → ${sugg.natural}" else sugg.natural,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (sugg.explanationVi.isNotBlank()) {
                        Text(
                            text = sugg.explanationVi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
