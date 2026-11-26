package vn.bbdolphin.offline.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.CurriculumTopic
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.theme.DolphinColors
import kotlin.math.sin

@Composable
fun HomeRoadmapScreen(
    chapters: List<CurriculumChapter>,
    selectedChapterIndex: Int,
    completedSlugs: Set<String>,
    translate: (String) -> String,
    onSelectChapter: (Int) -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenPersonalSpeaking: () -> Unit,
    onOpenPilot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = selectedChapterIndex.coerceIn(0, maxOf(0, chapters.size - 1))
    val currentChapter = chapters.getOrNull(safeIndex)
    var chapterMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.ocean_map),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DolphinColors.TealDark.copy(alpha = 0.14f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            AdaptiveCenteredColumn {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Glassmorphic Header
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DolphinColors.OceanGlass.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = translate("Lộ trình tiếng Anh"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = DolphinColors.TealDark
                                    )
                                    Text(
                                        text = "Cambridge · 6 chặng · 28 bài mẫu",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DolphinColors.MutedText
                                    )
                                }
                                Image(
                                    painter = painterResource(R.drawable.mascot_dolphin_graduate),
                                    contentDescription = "Cá heo BB Dolphin",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RoadmapQuickChip(
                                    label = translate("Luyện tập"),
                                    accent = DolphinColors.TealPrimary,
                                    testTag = "roadmap_quick_practice",
                                    onClick = onOpenPractice,
                                    modifier = Modifier.weight(1f)
                                )
                                RoadmapQuickChip(
                                    label = translate("Nói"),
                                    accent = DolphinColors.SkyOcean,
                                    testTag = "roadmap_quick_speak",
                                    onClick = onOpenPersonalSpeaking,
                                    modifier = Modifier.weight(1f)
                                )
                                RoadmapQuickChip(
                                    label = "Bài mẫu",
                                    accent = DolphinColors.VioletSkill,
                                    testTag = "roadmap_quick_pilot",
                                    onClick = onOpenPilot,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (chapters.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = translate("Chưa mở được giáo trình tiếng Anh."),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    } else if (currentChapter != null) {
                        // Chapter Selector
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, DolphinColors.CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { chapterMenuOpen = true }
                                    .testTag("chapter_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${currentChapter.title} (${currentChapter.topics.size}${translate(" bài)")}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DolphinColors.InkText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Chọn chặng học",
                                        tint = DolphinColors.TealPrimary
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = chapterMenuOpen,
                                onDismissRequest = { chapterMenuOpen = false }
                            ) {
                                chapters.forEachIndexed { idx, ch ->
                                    DropdownMenuItem(
                                        text = { Text("${ch.title} (${ch.topics.size} bài)") },
                                        onClick = {
                                            chapterMenuOpen = false
                                            onSelectChapter(idx)
                                        }
                                    )
                                }
                            }
                        }

                        // Chapter Progress Bar
                        val doneCount = currentChapter.topics.count { completedSlugs.contains(it.slug) }
                        val total = currentChapter.topics.size.coerceAtLeast(1)
                        val percent = doneCount * 100 / total
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, DolphinColors.CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Tiến độ: $percent%  ·  $doneCount / ${currentChapter.topics.size} bài",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DolphinColors.TealDark
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { doneCount.toFloat() / total.toFloat() },
                                    color = DolphinColors.TealBright,
                                    trackColor = DolphinColors.SoftSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }

                        // Winding S-curve Sandy Ocean Path
                        val nextTodoIndex = currentChapter.topics.indexOfFirst { !completedSlugs.contains(it.slug) }
                            .let { if (it < 0) 0 else it }

                        RoadmapWindingPath(
                            topics = currentChapter.topics,
                            completedSlugs = completedSlugs,
                            currentTopicIndex = nextTodoIndex,
                            onOpenTopic = onOpenTopic
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoadmapQuickChip(
    label: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoadmapWindingPath(
    topics: List<CurriculumTopic>,
    completedSlugs: Set<String>,
    currentTopicIndex: Int,
    onOpenTopic: (String) -> Unit
) {
    val nodeStep = 116.dp
    val topAllowance = 44.dp
    val bubbleOuterSize = 88.dp
    val halfBubble = bubbleOuterSize / 2
    val totalHeight: Dp = topAllowance + (topics.size * 116).dp + 24.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .padding(top = 8.dp)
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val nodeStepPx = with(density) { nodeStep.toPx() }
        val topCenterYPx = with(density) { (topAllowance + halfBubble).toPx() }
        val centerOffsets = remember(topics.size, widthPx, nodeStepPx, topCenterYPx) {
            topics.indices.map { i ->
                val t = i * 1.15 + 0.5
                val xRatio = 0.5f + 0.24f * sin(t).toFloat()
                Offset(
                    x = widthPx * xRatio,
                    y = topCenterYPx + i * nodeStepPx
                )
            }
        }

        // Sandy S-Curve Path
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (centerOffsets.size >= 2) {
                val path = Path().apply {
                    moveTo(centerOffsets[0].x, centerOffsets[0].y)
                    for (i in 0 until centerOffsets.lastIndex) {
                        val p0 = centerOffsets[i]
                        val p1 = centerOffsets[i + 1]
                        val midY = (p0.y + p1.y) / 2f
                        cubicTo(p0.x, midY, p1.x, midY, p1.x, p1.y)
                    }
                }
                drawPath(
                    path = path,
                    color = DolphinColors.SandBorder.copy(alpha = 0.85f),
                    style = Stroke(width = 34.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    color = DolphinColors.SandPath,
                    style = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.7f),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 18f), 0f)
                    )
                )
            }
        }

        topics.forEachIndexed { index, topic ->
            val t = index * 1.15 + 0.5
            val xRatio = 0.5f + 0.24f * sin(t).toFloat()
            val centerX = maxWidth * xRatio
            val centerY = topAllowance + halfBubble + (index * 116).dp
            val done = completedSlugs.contains(topic.slug)
            val isCurrent = index == currentTopicIndex
            val available = topic.entries.isNotEmpty()

            if (isCurrent) {
                val badgeWidth = 152.dp
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(badgeWidth)
                        .offset(
                            x = (centerX - badgeWidth / 2).coerceIn(0.dp, (maxWidth - badgeWidth).coerceAtLeast(0.dp)),
                            y = centerY - halfBubble - 34.dp
                        )
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.mascot_dolphin_path),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 28.dp, height = 18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Học tiếp nhé!",
                                style = MaterialTheme.typography.labelMedium,
                                color = DolphinColors.TealDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(bubbleOuterSize)
                    .offset(x = centerX - halfBubble, y = centerY - halfBubble)
            ) {
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .size(bubbleOuterSize)
                            .background(DolphinColors.AmberGold.copy(alpha = 0.28f), CircleShape)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .clickable(enabled = available) { onOpenTopic(topic.slug) }
                        .testTag("roadmap_topic_${topic.slug}")
                ) {
                    val iconRes = if (!available) {
                        R.drawable.roadmap_node_locked
                    } else {
                        topicIconRes(topic.icon, done)
                    }
                    Image(
                        painter = painterResource(iconRes),
                        contentDescription = if (available) topic.title else "${topic.title} (Chưa có bài luyện)",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(76.dp)
                    )
                }
                if (done) {
                    Image(
                        painter = painterResource(R.drawable.ic_reward_star),
                        contentDescription = "Đã hoàn thành",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd)
                    )
                }
            }
        }
    }
}

private fun topicIconRes(name: String, done: Boolean): Int = when (name) {
    "book" -> R.drawable.roadmap_node_book
    "checklist" -> R.drawable.roadmap_node_checklist
    "chest" -> if (done) R.drawable.roadmap_node_chest_open else R.drawable.roadmap_node_chest
    "gift" -> R.drawable.roadmap_node_gift
    "open_book" -> R.drawable.roadmap_node_open_book
    "pearl" -> R.drawable.roadmap_node_pearl
    "play" -> R.drawable.roadmap_node_play
    "trophy" -> R.drawable.roadmap_node_trophy
    else -> R.drawable.mascot_dolphin_graduate
}
