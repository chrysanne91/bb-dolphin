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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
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
import vn.bbdolphin.offline.ui.theme.DolphinColors

@Composable
fun PracticeHubScreen(
    translate: (String) -> String,
    onOpenPersonalSpeaking: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenReading: () -> Unit,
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
                    description = "Chạm từ/cụm gạch chân để xem giải nghĩa nhanh, bật/tắt nghĩa tiếng Việt và nghe phát âm.",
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
