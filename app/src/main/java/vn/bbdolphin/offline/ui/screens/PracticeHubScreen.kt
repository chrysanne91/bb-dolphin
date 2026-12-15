package vn.bbdolphin.offline.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

@Composable
fun PracticeHubScreen(
    translate: (String) -> String,
    dueVocabCount: Int = 0,
    weakPromptCount: Int = 0,
    onOpenPersonalSpeaking: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenAiCoach: (Int) -> Unit = {},
    onOpenVocabulary: () -> Unit = {},
    onOpenTerminalDrill: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        AdaptiveCenteredColumn {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = translate("Luyện tập"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Chọn kỹ năng bạn muốn luyện hôm nay.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.mascot_dolphin_practice),
                        contentDescription = "Cá heo luyện tập",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                }

                if (dueVocabCount > 0 || weakPromptCount > 0) {
                    DolphinCard {
                        Text(
                            text = "🎯 Gợi ý ôn tập thông minh",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                if (dueVocabCount > 0) append("$dueVocabCount thẻ từ vựng đến hạn ôn")
                                if (dueVocabCount > 0 && weakPromptCount > 0) append(" · ")
                                if (weakPromptCount > 0) append("$weakPromptCount câu cần luyện lại")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (dueVocabCount > 0) {
                                PrimaryActionButton(
                                    text = "Ôn Flashcard",
                                    onClick = onOpenVocabulary,
                                    modifier = Modifier.weight(1f).testTag("hub_quick_vocab")
                                )
                            }
                            if (weakPromptCount > 0) {
                                SecondaryActionButton(
                                    text = "Ôn câu yếu",
                                    onClick = { onOpenTerminalDrill(true) },
                                    modifier = Modifier.weight(1f).testTag("hub_quick_weak")
                                )
                            }
                        }
                    }
                }

                SkillPathCard(
                    icon = Icons.Rounded.AutoAwesome,
                    accent = DolphinColors.TealPrimary,
                    title = "Gia sư AI · Hội thoại",
                    subtitle = "Luyện nói & hỏi đáp trực tiếp cùng Gemini AI",
                    description = "Đóng vai theo chủ đề (Giao tiếp, Du lịch, Phỏng vấn, Cambridge A1–A2), nói qua micro và nghe sửa lỗi tức thì.",
                    testTag = "open_ai_tutor",
                    onClick = { onOpenAiCoach(0) }
                )

                SkillPathCard(
                    icon = Icons.Rounded.Spellcheck,
                    accent = DolphinColors.FeedbackTeal,
                    title = "Sửa ngữ pháp & Diễn đạt",
                    subtitle = "Phân tích lỗi sai và gợi ý câu tự nhiên",
                    description = "Nhập hoặc đọc câu tiếng Anh để nhận điểm, giải thích lỗi ngữ pháp tiếng Việt và lưu thống kê vào Tiến trình.",
                    testTag = "open_grammar_polisher",
                    onClick = { onOpenAiCoach(1) }
                )

                SkillPathCard(
                    icon = Icons.Rounded.Style,
                    accent = DolphinColors.AmberGold,
                    title = "Kho từ vựng · Flashcard SRS",
                    subtitle = "Lật thẻ, trắc nghiệm & tra từ điển Anh–Việt",
                    description = "Lặp lại ngắt quãng thông minh (SRS), tìm trong từ điển Anh–Việt offline và lưu từ trực tiếp từ bài đọc.",
                    testTag = "open_vocabulary",
                    onClick = onOpenVocabulary
                )

                SkillPathCard(
                    icon = Icons.Rounded.Terminal,
                    accent = DolphinColors.DarkSurface,
                    title = "Terminal Drill · Phản xạ nhanh",
                    subtitle = "Luyện gõ câu tốc độ cao & ôn điểm yếu",
                    description = "Chế độ gõ phản xạ kèm lệnh :hint, :audio, :skip và chấm khớp từng từ để xóa dần các câu hay sai.",
                    testTag = "open_terminal_drill",
                    onClick = { onOpenTerminalDrill(false) }
                )

                SkillPathCard(
                    icon = Icons.Rounded.Mic,
                    accent = DolphinColors.TealPrimary,
                    title = translate("Cá nhân · Nói"),
                    subtitle = "Luyện nói từ tài liệu của bạn",
                    description = "Nhập PDF, TXT, ảnh hoặc văn bản; tài liệu giữ trên thiết bị. Online chấm hiểu ý hoặc so khớp offline.",
                    testTag = "open_personal_speaking",
                    onClick = onOpenPersonalSpeaking
                )

                SkillPathCard(
                    icon = Icons.Rounded.Headphones,
                    accent = DolphinColors.SkyOcean,
                    title = translate("Nghe"),
                    subtitle = "Nghe, ghi nhớ và nói lại",
                    description = "MP3 và ảnh minh họa · phụ đề Anh–Việt, game từ vựng, hỏi–đáp và luyện từng câu qua 5 bước.",
                    testTag = "open_listening",
                    onClick = onOpenListening
                )

                SkillPathCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    accent = DolphinColors.VioletSkill,
                    title = "Reading · Đọc",
                    subtitle = "Đọc truyện & bài phát biểu song ngữ",
                    description = "Chạm từ/cụm gạch chân để xem giải nghĩa nhanh, lưu vào Kho từ vựng và nghe phát âm.",
                    testTag = "open_reading",
                    onClick = onOpenReading
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SkillPathCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    description: String,
    testTag: String,
    onClick: () -> Unit
) {
    DolphinCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(DolphinColors.OceanGlass, RoundedCornerShape(16.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = accent)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        PrimaryActionButton(
            text = "Mở lộ trình →",
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        )
    }
}
