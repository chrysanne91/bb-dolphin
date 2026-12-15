package vn.bbdolphin.offline.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.LearningReportSnapshot
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.SpeechMatcher
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.VocabCard
import vn.bbdolphin.offline.domain.WordMatchResult
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

private data class DrillPromptItem(
    val promptVi: String,
    val targetEn: String,
    val source: String
)

private data class TerminalLogEntry(
    val line: String,
    val isError: Boolean = false,
    val isSuccess: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalDrillScreen(
    initialWeakOnly: Boolean,
    chapters: List<CurriculumChapter>,
    vocabCards: List<VocabCard>,
    report: LearningReportSnapshot,
    voiceName: String,
    audioCoach: AudioCoach,
    reportStore: LearningReportStore,
    onBack: () -> Unit
) {
    var mode by remember(initialWeakOnly) {
        mutableIntStateOf(if (initialWeakOnly && report.weakPrompts.isNotEmpty()) 1 else 0)
    } // 0 = All, 1 = Weak, 2 = Vocab
    var cursor by remember(mode) { mutableIntStateOf(0) }
    var commandInput by remember { mutableStateOf("") }
    var combo by remember { mutableIntStateOf(0) }
    var sessionXp by remember { mutableIntStateOf(0) }
    var lastMatch by remember { mutableStateOf<WordMatchResult?>(null) }
    var showHint by remember { mutableStateOf(false) }
    val logs = remember {
        mutableStateListOf(
            TerminalLogEntry("bb-dolphin@drill:~$ ready -- commands: :hint :audio :skip")
        )
    }
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            if (elapsed >= 2000L) {
                reportStore.addStudySession("Terminal Drill", "Terminal", elapsed)
            }
        }
    }

    val weakItems = remember(report.weakPrompts, vocabCards) {
        val fromPrompts = report.weakPrompts.map {
            DrillPromptItem(
                promptVi = it.prompt,
                targetEn = it.target,
                source = "Điểm yếu · ${it.source}"
            )
        }
        val fromVocab = vocabCards
            .filter { it.wrongCount > 0 }
            .sortedByDescending { it.wrongCount }
            .map {
                DrillPromptItem(
                    promptVi = "Từ hay quên: ${it.meaning}",
                    targetEn = it.word,
                    source = "Kho từ yếu"
                )
            }
        (fromPrompts + fromVocab).distinctBy { it.targetEn.lowercase() }
    }

    val allItems = remember(chapters) {
        chapters.flatMap { ch ->
            ch.topics.flatMap { topic ->
                topic.entries.mapNotNull { entry ->
                    if (entry.text.isBlank()) null
                    else DrillPromptItem(
                        promptVi = entry.translation.ifBlank { topic.title },
                        targetEn = entry.text,
                        source = topic.title
                    )
                }
            }
        }.ifEmpty {
            listOf(DrillPromptItem("Xin chào, tôi là Lan.", "Hello, I am Lan.", "Cơ bản"))
        }
    }

    val vocabItems = remember(vocabCards) {
        vocabCards.map {
            DrillPromptItem(
                promptVi = "Nghĩa tiếng Việt: ${it.meaning}",
                targetEn = it.word,
                source = it.source
            )
        }
    }

    val activeDeck = remember(mode, weakItems, allItems, vocabItems) {
        when (mode) {
            1 -> weakItems.ifEmpty { allItems }
            2 -> vocabItems.ifEmpty { allItems }
            else -> allItems
        }
    }

    val currentItem = activeDeck[cursor % activeDeck.size]

    fun appendLog(text: String, isError: Boolean = false, isSuccess: Boolean = false) {
        logs.add(TerminalLogEntry(text, isError = isError, isSuccess = isSuccess))
        if (logs.size > 12) logs.removeAt(0)
    }

    fun executeInput(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        commandInput = ""

        when (cmd.lowercase()) {
            ":hint" -> {
                showHint = true
                val hintWords = currentItem.targetEn.split(Regex("\\s+")).joinToString(" ") { w ->
                    if (w.length <= 1) w else "${w.first()}${"_".repeat((w.length - 1).coerceAtMost(5))}"
                }
                appendLog("> :hint => $hintWords")
                return
            }
            ":audio" -> {
                audioCoach.speakOrPlayBundled(currentItem.targetEn, StudyLanguage.EN, voiceName, 0.9f)
                appendLog("> :audio => playing target")
                return
            }
            ":skip" -> {
                appendLog("> :skip => target was: ${currentItem.targetEn}")
                cursor = (cursor + 1) % activeDeck.size
                showHint = false
                lastMatch = null
                return
            }
        }

        val result = SpeechMatcher.matchWords(currentItem.targetEn, cmd, StudyLanguage.EN)
        lastMatch = result
        reportStore.recordScore(result.score)
        reportStore.recordAttemptOutcome(
            prompt = currentItem.promptVi,
            target = currentItem.targetEn,
            source = currentItem.source,
            score = if (result.correct) maxOf(85, result.score) else result.score
        )
        if (result.correct) {
            combo += 1
            val earned = 10 + (combo.coerceAtMost(5) * 2)
            sessionXp += earned
            reportStore.addXp(earned)
            appendLog("✓ [${result.score}%] \"$cmd\" (+$earned XP)", isSuccess = true)
            audioCoach.speakOrPlayBundled(currentItem.targetEn, StudyLanguage.EN, voiceName, 0.95f)
            cursor = (cursor + 1) % activeDeck.size
            showHint = false
        } else {
            combo = 0
            appendLog("✗ [${result.score}%] \"$cmd\" != \"${currentItem.targetEn}\"", isError = true)
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = "Terminal Drill",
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = mode == 0,
                            onClick = { mode = 0; lastMatch = null; showHint = false },
                            label = { Text("Tổng hợp") },
                            modifier = Modifier.testTag("terminal_mode_all")
                        )
                        FilterChip(
                            selected = mode == 1,
                            onClick = { mode = 1; lastMatch = null; showHint = false },
                            label = { Text("Ôn điểm yếu (${weakItems.size})") },
                            modifier = Modifier.testTag("terminal_mode_weak")
                        )
                        FilterChip(
                            selected = mode == 2,
                            onClick = { mode = 2; lastMatch = null; showHint = false },
                            label = { Text("Từ vựng") },
                            modifier = Modifier.testTag("terminal_mode_vocab")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DolphinColors.DarkCanvas,
                        border = BorderStroke(1.dp, DolphinColors.DarkOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "SESSION // ${currentItem.source}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = DolphinColors.TealBright
                                )
                                Text(
                                    text = "COMBO x$combo · +$sessionXp XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = DolphinColors.VoyageGold
                                )
                            }

                            Text(
                                text = "$ prompt: ${currentItem.promptVi}",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace,
                                color = DolphinColors.DarkOnSurface
                            )

                            if (showHint) {
                                val hintText = currentItem.targetEn.split(Regex("\\s+")).joinToString(" ") { w ->
                                    if (w.length <= 1) w else "${w.first()}${"_".repeat((w.length - 1).coerceAtMost(5))}"
                                }
                                Text(
                                    text = "hint> $hintText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = DolphinColors.VoyageGold
                                )
                            }

                            lastMatch?.let { match ->
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    match.expected.forEach { tok ->
                                        Text(
                                            text = if (tok.matched) "✓${tok.text}" else "✗${tok.text}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tok.matched) DolphinColors.TealBright else DolphinColors.ErrorRose
                                        )
                                    }
                                }
                            }

                            logs.takeLast(4).forEach { entry ->
                                Text(
                                    text = entry.line,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = when {
                                        entry.isError -> DolphinColors.ErrorRose
                                        entry.isSuccess -> DolphinColors.TealBright
                                        else -> DolphinColors.VoyageLabelMuted
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                placeholder = {
                                    Text(
                                        text = "Gõ câu tiếng Anh hoặc :hint / :audio / :skip",
                                        fontFamily = FontFamily.Monospace
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { executeInput(commandInput) }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = DolphinColors.DarkOnSurface,
                                    unfocusedTextColor = DolphinColors.DarkOnSurface,
                                    focusedBorderColor = DolphinColors.TealBright,
                                    unfocusedBorderColor = DolphinColors.DarkOutline,
                                    cursorColor = DolphinColors.TealBright
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("terminal_command_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(":hint" to "Gợi ý", ":audio" to "Nghe", ":skip" to "Bỏ qua").forEach { (cmd, label) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = DolphinColors.DarkSurfaceVariant,
                                        border = BorderStroke(1.dp, DolphinColors.DarkOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { executeInput(cmd) }
                                            .testTag("terminal_quick_${cmd.removePrefix(":")}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(8.dp)
                                        ) {
                                            Text(
                                                text = "$cmd · $label",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontFamily = FontFamily.Monospace,
                                                color = DolphinColors.DarkOnSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PrimaryActionButton(
                        text = "Kiểm tra lệnh / câu trả lời",
                        enabled = commandInput.isNotBlank(),
                        onClick = { executeInput(commandInput) },
                        modifier = Modifier.testTag("terminal_submit_button")
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
