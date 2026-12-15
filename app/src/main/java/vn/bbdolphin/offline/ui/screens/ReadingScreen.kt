package vn.bbdolphin.offline.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.domain.ReadingEntry
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingScreen(
    entries: List<ReadingEntry>,
    voiceName: String,
    audioCoach: AudioCoach,
    onSaveWord: (String, String, String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit
) {
    var selectedTabSpeech by remember { mutableStateOf(false) }
    var activeEntry by remember { mutableStateOf<ReadingEntry?>(null) }
    var showVietnamese by remember { mutableStateOf(true) }
    var glossaryPopup by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var savedFeedback by remember { mutableStateOf(false) }
    var activeLineIdx by remember { mutableStateOf(-1) }

    DisposableEffect(Unit) {
        onDispose { audioCoach.stopPlayback() }
    }

    val visibleList = remember(entries, selectedTabSpeech) {
        entries.filter { it.isSpeech == selectedTabSpeech }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = activeEntry?.title ?: "Reading · Đọc",
                onBack = {
                    if (activeEntry != null) {
                        audioCoach.stopPlayback()
                        activeLineIdx = -1
                        activeEntry = null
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
                val entry = activeEntry
                if (entry == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Đọc truyện ngắn và bài phát biểu song ngữ Anh – Việt.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            ReadingFilterButton(
                                label = "📖 Truyện ngắn",
                                selected = !selectedTabSpeech,
                                testTag = "reading_tab_stories",
                                onClick = { selectedTabSpeech = false },
                                modifier = Modifier.weight(1f)
                            )
                            ReadingFilterButton(
                                label = "🎤 Bài phát biểu",
                                selected = selectedTabSpeech,
                                testTag = "reading_tab_speeches",
                                onClick = { selectedTabSpeech = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        visibleList.forEach { item ->
                            DolphinCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.level} · ${item.title}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = DolphinColors.VioletSkill
                                        )
                                        Text(
                                            text = "${item.lines.size} đoạn · Chạm để đọc & nghe",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                PrimaryActionButton(
                                    text = "Đọc bài này →",
                                    onClick = { activeEntry = item },
                                    modifier = Modifier.testTag("reading_open_${item.id}")
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DolphinCard(contentPadding = 12.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hiện nghĩa tiếng Việt",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = showVietnamese,
                                    onCheckedChange = { showVietnamese = it },
                                    modifier = Modifier.testTag("reading_toggle_vi")
                                )
                            }
                        }

                        entry.lines.forEachIndexed { idx, line ->
                            val isPlaying = activeLineIdx == idx
                            DolphinCard {
                                Text(
                                    text = line.english,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (showVietnamese) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = line.vietnamese,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (line.glossary.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        line.glossary.forEach { (phrase, meaning) ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 36.dp)
                                                    .clickable {
                                                        savedFeedback = false
                                                        glossaryPopup = Triple(phrase, meaning, line.english)
                                                    }
                                            ) {
                                                Text(
                                                    text = phrase,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                SecondaryActionButton(
                                    text = if (isPlaying) "🔊 Đang phát…" else "🔊 Nghe đoạn này",
                                    onClick = {
                                        activeLineIdx = idx
                                        audioCoach.speakOrPlayBundled(
                                            text = line.english,
                                            language = StudyLanguage.EN,
                                            voiceName = voiceName,
                                            rate = 0.9f,
                                            onDone = { if (activeLineIdx == idx) activeLineIdx = -1 },
                                            onError = { activeLineIdx = -1 }
                                        )
                                    },
                                    modifier = Modifier.testTag("reading_play_line_$idx")
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    glossaryPopup?.let { (phrase, meaning, exampleLine) ->
        AlertDialog(
            onDismissRequest = { glossaryPopup = null },
            title = { Text(phrase, color = MaterialTheme.colorScheme.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(meaning, style = MaterialTheme.typography.bodyLarge)
                    TextButton(
                        enabled = !savedFeedback,
                        onClick = {
                            onSaveWord(phrase, meaning, exampleLine)
                            savedFeedback = true
                        },
                        modifier = Modifier.testTag("reading_save_vocab")
                    ) {
                        Text(if (savedFeedback) "✓ Đã lưu vào Kho từ" else "💾 Lưu vào Kho từ vựng")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    audioCoach.speakOrPlayBundled(phrase, StudyLanguage.EN, voiceName, 0.9f)
                }) { Text("🔊 Nghe") }
            },
            dismissButton = {
                TextButton(onClick = { glossaryPopup = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun ReadingFilterButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = if (selected) ButtonDefaults.buttonColors()
        else ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Text(label)
    }
}
