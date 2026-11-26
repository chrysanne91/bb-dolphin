package vn.bbdolphin.offline.ui.screens

import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.LearnerSettingsState
import vn.bbdolphin.offline.domain.DailyStudyGoal
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    settings: LearnerSettingsState,
    availableVoices: List<Voice>,
    audioCoach: AudioCoach,
    translate: (String) -> String,
    onDisplayLanguageChange: (String) -> Unit,
    onStudyLanguageChange: (StudyLanguage) -> Unit,
    onDailyMinutesChange: (Int) -> Unit,
    onVoiceSelected: (StudyLanguage, String) -> Unit,
    onSaveSemanticConfig: (String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showTutorPicker by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AdaptiveCenteredColumn {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DolphinCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.bb_dolphin_emblem),
                            contentDescription = "Logo BB Dolphin",
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "BB Dolphin",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = translate("Hồ sơ học tập"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                DolphinCard {
                    DropdownSettingRow(
                        title = translate("Ngôn ngữ hiển thị"),
                        selectedLabel = if (settings.displayLanguage == "en") "English" else "Tiếng Việt",
                        options = listOf("Tiếng Việt" to "vi", "English" to "en"),
                        testTag = "profile_display_language",
                        onSelect = onDisplayLanguageChange
                    )

                    Spacer(Modifier.height(14.dp))

                    DropdownSettingRow(
                        title = translate("Ngôn ngữ học"),
                        selectedLabel = translate(settings.studyLanguage.displayName) + " · " + settings.studyLanguage.nativeLabel,
                        options = StudyLanguage.entries.map { lang ->
                            "${translate(lang.displayName)} · ${lang.nativeLabel}" to lang
                        },
                        testTag = "profile_study_language",
                        onSelect = onStudyLanguageChange
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = translate("Ngôn ngữ học áp dụng cho tài liệu và luyện nói Cá nhân. Cambridge và Nghe hiện là tiếng Anh."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(14.dp))

                    DropdownSettingRow(
                        title = translate("Mục tiêu mỗi ngày"),
                        selectedLabel = "${settings.dailyMinutes} ${translate("phút/ngày")}",
                        options = DailyStudyGoal.OPTIONS.map { mins -> "$mins ${translate("phút/ngày")}" to mins },
                        testTag = "profile_daily_goal",
                        onSelect = onDailyMinutesChange
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = translate("Mặc định 5 phút. Lựa chọn được giữ cho các ngày sau; đủ mục tiêu mới hoàn thành ngày, có thể học thêm."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SecondaryActionButton(
                    text = "👥 ${translate("Chọn gia sư · Giọng đọc")}",
                    onClick = {
                        audioCoach.refreshVoices()
                        showTutorPicker = true
                    },
                    modifier = Modifier.testTag("profile_tutor_picker_button")
                )

                SecondaryActionButton(
                    text = "🌐 Cấu hình chấm AI hiểu ý (tùy chọn)",
                    onClick = { showAiDialog = true },
                    modifier = Modifier.testTag("profile_ai_config_button")
                )

                Text(
                    text = translate("Cài đặt được lưu trên thiết bị này."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showTutorPicker) {
        val voicesForLang = remember(availableVoices, settings.studyLanguage) {
            val langCode = settings.studyLanguage.locale.language
            availableVoices.filter { it.locale.language.equals(langCode, ignoreCase = true) }
        }
        var pendingVoice by remember(settings.studyLanguage) {
            mutableStateOf(settings.voiceFor(settings.studyLanguage))
        }
        var previewStatus by remember {
            mutableStateOf(translate("Chọn giọng, nghe thử rồi bấm Tiếp tục. Giọng online chưa được kết nối."))
        }

        LaunchedEffect(Unit) { audioCoach.refreshVoices() }

        ModalBottomSheet(
            onDismissRequest = {
                audioCoach.stopPlayback()
                showTutorPicker = false
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = translate("Chọn gia sư · Giọng đọc"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${settings.studyLanguage.label()} — $previewStatus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                VoiceOptionCard(
                    title = "🐬 ${translate("BB Dolphin · Tự động")}",
                    subtitle = translate("Ưu tiên audio có sẵn trong bài học, hoặc giọng hệ thống phù hợp."),
                    selected = pendingVoice.isBlank(),
                    translate = translate,
                    onClick = {
                        pendingVoice = ""
                        audioCoach.stopPlayback()
                    }
                )

                voicesForLang.forEach { voice ->
                    VoiceOptionCard(
                        title = "🐬 ${voice.locale.displayName}",
                        subtitle = "${voice.name} · TTS offline",
                        selected = pendingVoice == voice.name,
                        translate = translate,
                        onClick = {
                            pendingVoice = voice.name
                            audioCoach.stopPlayback()
                        }
                    )
                }

                PrimaryActionButton(
                    text = "🔊 ${translate("Nghe thử giọng đang chọn")}",
                    onClick = {
                        val sample = sampleGreeting(settings.studyLanguage)
                        audioCoach.speakOrPlayBundled(
                            text = sample,
                            language = settings.studyLanguage,
                            voiceName = pendingVoice,
                            rate = 0.9f,
                            onError = { msg -> previewStatus = msg }
                        )
                    },
                    modifier = Modifier.testTag("tutor_preview_button")
                )

                if (voicesForLang.isEmpty()) {
                    SecondaryActionButton(
                        text = translate("Cài thêm giọng đọc Android"),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
                            }.onFailure {
                                previewStatus = translate("Mở cài đặt Android để cài giọng đọc.")
                            }
                        }
                    )
                }

                PrimaryActionButton(
                    text = translate("Tiếp tục với giọng đã chọn"),
                    onClick = {
                        audioCoach.stopPlayback()
                        onVoiceSelected(settings.studyLanguage, pendingVoice)
                        showTutorPicker = false
                    },
                    modifier = Modifier.testTag("tutor_confirm_button")
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAiDialog) {
        var endpoint by remember { mutableStateOf(settings.semanticEndpoint) }
        var token by remember { mutableStateOf(settings.semanticToken) }
        var enabled by remember { mutableStateOf(settings.aiGradingEnabled) }

        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text("Chấm AI hiểu ý (HTTPS)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Nếu bạn có server chấm ngữ nghĩa (/api/speech-grade), nhập địa chỉ HTTPS. Khi mất mạng máy tự chuyển sang chấm offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Bật chấm AI online", modifier = Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = { endpoint = it },
                        label = { Text("HTTPS Endpoint") },
                        placeholder = { Text("https://example.com/api/speech-grade") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Bearer Token (tùy chọn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSemanticConfig(endpoint, token, enabled)
                    showAiDialog = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAiDialog = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun <T> DropdownSettingRow(
    title: String,
    selectedLabel: String,
    options: List<Pair<String, T>>,
    testTag: String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(text = selectedLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun VoiceOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    translate: (String) -> String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = translate("Đang chọn"), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun sampleGreeting(language: StudyLanguage): String = when (language) {
    StudyLanguage.EN -> "Good morning! My name is Linh."
    StudyLanguage.JA -> "こんにちは。一緒に勉強しましょう。"
    StudyLanguage.KO -> "안녕하세요. 함께 공부해요."
    StudyLanguage.ZH -> "你好。我们一起学习吧。"
    StudyLanguage.FR -> "Bonjour. Apprenons ensemble."
    StudyLanguage.DE -> "Hallo. Lernen wir zusammen."
    StudyLanguage.ES -> "Hola. Vamos a aprender juntos."
}
