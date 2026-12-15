package vn.bbdolphin.offline.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.LearningReportSnapshot
import vn.bbdolphin.offline.domain.ListeningStory
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(
    report: LearningReportSnapshot,
    listeningStories: List<ListeningStory>,
    cambridgeCompletedCount: Int,
    listeningCompletedCount: Int,
    dueVocabCount: Int = 0,
    translate: (String) -> String,
    onOpenGrammarPolisher: () -> Unit = {},
    onOpenWeakDrill: () -> Unit = {},
    onOpenVocabulary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAllHistory by remember { mutableStateOf(false) }

    val totalListeningWords = remember(listeningStories) {
        listeningStories.flatMap { it.words }.map { it.english.lowercase(Locale.ROOT) }.toSet()
    }
    val learnedCount = remember(totalListeningWords, report.learnedWords) {
        totalListeningWords.count { report.learnedWords.contains(it) }
    }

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
                            text = translate("Tiến trình học tập"),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = translate("Báo cáo trên thiết bị này · cập nhật sau mỗi lượt học"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.mascot_dolphin_result),
                        contentDescription = "Cá heo chúc mừng",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(72.dp)
                    )
                }

                // Feedback Center
                Text(
                    text = translate("Trung tâm phản hồi"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FeedbackStatCard(
                        title = "📚 ${translate("Lỗi ngữ pháp")}",
                        value = if (report.grammarErrorsCount == 0 && report.recentFeedback.isEmpty()) {
                            translate("Chưa có dữ liệu")
                        } else {
                            "${report.grammarErrorsCount} lỗi đã sửa"
                        },
                        color = DolphinColors.FeedbackTeal,
                        modifier = Modifier.weight(1f)
                    )
                    FeedbackStatCard(
                        title = "💡 ${translate("Gợi ý diễn đạt")}",
                        value = if (report.expressionSuggestionsCount == 0 && report.recentFeedback.isEmpty()) {
                            translate("Chưa có dữ liệu")
                        } else {
                            "${report.expressionSuggestionsCount} gợi ý"
                        },
                        color = DolphinColors.FeedbackOlive,
                        modifier = Modifier.weight(1f)
                    )
                }
                FeedbackStatCard(
                    title = "🎙 ${translate("Luyện nói cần thử lại")}",
                    value = "${report.retries} ${translate("lượt")}",
                    color = DolphinColors.FeedbackIndigo,
                    modifier = Modifier.fillMaxWidth()
                )
                if (report.recentFeedback.isNotEmpty()) {
                    val latest = report.recentFeedback.first()
                    DolphinCard {
                        Text(
                            text = "Phản hồi AI gần nhất",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Gốc: ${latest.inputSentence}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Gợi ý: ${latest.correctedSentence}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = DolphinColors.SuccessGreen
                        )
                        if (latest.tipVi.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(latest.tipVi, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                SecondaryActionButton(
                    text = "✨ Mở Sửa ngữ pháp AI →",
                    onClick = onOpenGrammarPolisher,
                    modifier = Modifier.testTag("progress_open_polisher")
                )
                Text(
                    text = translate("Dựa trên độ khớp từ dưới 80%; chưa phải điểm phát âm hoặc đánh giá ngữ pháp."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Weak-Point Smart Review
                Text(
                    text = "Phân tích điểm yếu & Ôn tập",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    Text(
                        text = "⚡ Điểm XP tích lũy: ${report.xpPoints} XP\n" +
                            "🗂 Thẻ từ vựng đến hạn ôn: $dueVocabCount thẻ\n" +
                            "🎯 Câu luyện chưa đạt (>=85%): ${report.weakPrompts.size} câu",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (report.weakPrompts.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Ưu tiên ôn lại:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        report.weakPrompts.take(3).forEach { weak ->
                            Text(
                                text = "• ${weak.target} (${weak.lastScore}% · sai ${weak.failures} lần)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PrimaryActionButton(
                            text = "Ôn câu yếu",
                            onClick = onOpenWeakDrill,
                            modifier = Modifier.weight(1f).testTag("progress_open_weak_drill")
                        )
                        SecondaryActionButton(
                            text = "Ôn từ vựng",
                            onClick = onOpenVocabulary,
                            modifier = Modifier.weight(1f).testTag("progress_open_vocab")
                        )
                    }
                }

                // Vocabulary Mastery
                Text(
                    text = translate("Luyện từ vựng"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    val maxWords = maxOf(1, totalListeningWords.size)
                    LinearProgressIndicator(
                        progress = { learnedCount.toFloat() / maxWords.toFloat() },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${translate("Đã trả lời đúng:")} $learnedCount từ\n${translate("Từ sắp học:")} ${maxOf(0, totalListeningWords.size - learnedCount)} từ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = translate("Thống kê từ game từ vựng trong lộ trình Nghe."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Streak
                Text(
                    text = translate("Số ngày liên tục của bạn"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_streak_flame),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${translate("Chuỗi hiện tại:")} ${report.currentStreak} ${translate("ngày")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_trophy_outline),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${translate("Chuỗi dài nhất:")} ${report.longestStreak} ${translate("ngày")}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        report.last7Days.forEach { dayInfo ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = dayShortLabel(dayInfo.date),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                if (dayInfo.achieved) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_streak_flame),
                                        contentDescription = "Đạt mục tiêu",
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = "○",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = translate("Đủ thời lượng mục tiêu ngày mới tính vào chuỗi. Mặc định 5 phút."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Study Time Chart (Canvas)
                Text(
                    text = translate("Thời gian học"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    Text(
                        text = "${translate("Tổng:")} ${formatDuration(report.totalDurationMillis)}\n" +
                            "${translate("TB ngày (7 ngày):")} ${formatDuration(report.weekDurationMillis / 7)}\n" +
                            "${translate("Hôm nay:")} ${formatDuration(report.todayDurationMillis)} / ${report.todayGoalMinutes} ${translate("phút")}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(14.dp))
                    val maxVal = maxOf(60_000L, report.last7Days.maxOfOrNull { it.durationMillis } ?: 60_000L)
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.primaryContainer
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        report.last7Days.forEach { dayInfo ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = (dayInfo.durationMillis / 60_000L).toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    contentAlignment = Alignment.BottomCenter,
                                    modifier = Modifier.height(88.dp)
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth(0.45f)
                                            .height(88.dp)
                                    ) {
                                        drawRoundRect(
                                            color = trackColor,
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                        val ratio = (dayInfo.durationMillis.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
                                        val h = size.height * ratio
                                        drawRoundRect(
                                            color = barColor,
                                            topLeft = Offset(0f, size.height - h),
                                            size = Size(size.width, h),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = dayShortLabel(dayInfo.date),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = translate("7 ngày gần nhất · đơn vị phút"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Results Summary
                Text(
                    text = translate("Kết quả học tập"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_reward_star),
                            contentDescription = null,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Cambridge: $cambridgeCompletedCount ${translate("bài hoàn thành")}\n" +
                                "${translate("Nghe")}: $listeningCompletedCount ${translate("bài hoàn thành")}\n" +
                                "${translate("Lượt hoàn thành mới ghi nhận:")} ${report.completedCount}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (report.attempts == 0) translate("Chưa có điểm luyện nói.")
                        else "${translate("Khớp từ trung bình:")} ${report.averageScore}% · ${report.attempts} ${translate("lượt")} nói",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // History
                Text(
                    text = translate("Bài học gần đây"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DolphinCard {
                    if (report.history.isEmpty()) {
                        Text(
                            text = translate("Chưa có lịch sử. Bắt đầu một bài học để ghi nhận tiến trình."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val formatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
                        val items = if (showAllHistory) report.history else report.history.take(5)
                        items.forEachIndexed { idx, item ->
                            if (idx > 0) Spacer(Modifier.height(10.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${item.path} · ${formatDuration(item.timeMillis)}\n${translate("Gần nhất:")} ${formatter.format(Date(item.timestampMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!showAllHistory && report.history.size > 5) {
                            Spacer(Modifier.height(10.dp))
                            SecondaryActionButton(
                                text = translate("Xem tất cả"),
                                onClick = { showAllHistory = true },
                                modifier = Modifier.testTag("history_view_all")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = translate("Thời gian và lịch sử chi tiết được ghi từ bản cập nhật này; dữ liệu cũ không có ngày học sẽ không được suy đoán."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FeedbackStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = color,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
    }
}

private fun dayShortLabel(date: LocalDate): String =
    if (date.dayOfWeek.value == 7) "CN" else "T${date.dayOfWeek.value + 1}"

private fun formatDuration(millis: Long): String {
    val totalSec = millis / 1000L
    return "${totalSec / 60} phút ${totalSec % 60} giây"
}
