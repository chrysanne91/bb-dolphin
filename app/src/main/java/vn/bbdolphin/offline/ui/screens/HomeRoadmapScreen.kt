package vn.bbdolphin.offline.ui.screens

import androidx.annotation.DrawableRes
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.CurriculumTopic
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.theme.DolphinColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeRoadmapScreen(
    chapters: List<CurriculumChapter>,
    selectedChapterIndex: Int,
    completedSlugs: Set<String>,
    streakDays: Int,
    translate: (String) -> String,
    onSelectChapter: (Int) -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenPersonalSpeaking: () -> Unit,
    onOpenPilot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = if (chapters.isEmpty()) 0 else selectedChapterIndex.coerceIn(0, chapters.lastIndex)
    val activeChapter = chapters.getOrNull(safeIndex)
    val scrollState = rememberScrollState()
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var mapTopInColumnPx by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                viewportHeightPx = coords.size.height
            }
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AdaptiveCenteredColumn {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CambridgeHeaderCard(
                    translate = translate,
                    onOpenPractice = onOpenPractice,
                    onOpenPersonalSpeaking = onOpenPersonalSpeaking,
                    onOpenPilot = onOpenPilot
                )

                if (chapters.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = translate("Chưa mở được giáo trình tiếng Anh."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else if (activeChapter != null) {
                    ChapterDropdownSelector(
                        chapters = chapters,
                        selectedIndex = safeIndex,
                        onSelectChapter = onSelectChapter
                    )

                    ChapterProgressCard(
                        chapter = activeChapter,
                        completedSlugs = completedSlugs
                    )

                    OceanRoadmapTrack(
                        chapter = activeChapter,
                        completedSlugs = completedSlugs,
                        translate = translate,
                        scrollOffsetPx = scrollState.value.toFloat(),
                        mapTopInParentPx = mapTopInColumnPx,
                        viewportHeightPx = viewportHeightPx.toFloat(),
                        onMapPositioned = { topPx -> mapTopInColumnPx = topPx },
                        onOpenTopic = onOpenTopic
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun CambridgeHeaderCard(
    translate: (String) -> String,
    onOpenPractice: () -> Unit,
    onOpenPersonalSpeaking: () -> Unit,
    onOpenPilot: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DolphinColors.OceanGlass,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF0F8FA),
                            DolphinColors.OceanGlass
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = translate("Lộ trình Cambridge"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = DolphinColors.InkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(R.drawable.mascot_dolphin_practice),
                    contentDescription = "Cá heo BB Dolphin",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(52.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeaderActionButton(
                    label = translate("Luyện tập"),
                    filled = false,
                    testTag = "open_practice_shortcut",
                    onClick = onOpenPractice,
                    modifier = Modifier.weight(1f)
                )
                HeaderActionButton(
                    label = "Nói",
                    filled = true,
                    testTag = "open_speaking_shortcut",
                    onClick = onOpenPersonalSpeaking,
                    modifier = Modifier.weight(1f)
                )
                HeaderActionButton(
                    label = "Bài mẫu",
                    filled = false,
                    testTag = "open_pilot_shortcut",
                    onClick = onOpenPilot,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeaderActionButton(
    label: String,
    filled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (filled) DolphinColors.TealPrimary else Color(0xFFF4FBF8)
    val textColor = if (filled) Color.White else DolphinColors.TealPrimary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        shadowElevation = if (filled) 1.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChapterDropdownSelector(
    chapters: List<CurriculumChapter>,
    selectedIndex: Int,
    onSelectChapter: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedChapter = chapters[selectedIndex]

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .testTag("chapter_dropdown")
        ) {
            Text(
                text = "${selectedChapter.title} (${selectedChapter.topics.size} bài)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = DolphinColors.InkText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Chọn chặng học",
                tint = DolphinColors.MutedText
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            chapters.forEachIndexed { index, chapter ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${chapter.title} (${chapter.topics.size} bài)",
                            fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (index == selectedIndex) DolphinColors.TealPrimary else DolphinColors.InkText
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectChapter(index)
                    }
                )
            }
        }
    }
}

@Composable
private fun ChapterProgressCard(
    chapter: CurriculumChapter,
    completedSlugs: Set<String>
) {
    val totalCount = chapter.topics.size
    val doneCount = remember(chapter, completedSlugs) {
        chapter.topics.count { it.entries.isNotEmpty() && completedSlugs.contains(it.slug) }
    }
    val percent = if (totalCount > 0) ((doneCount * 100f) / totalCount).roundToInt() else 0
    val fraction = if (totalCount > 0) (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DolphinColors.CardSurface,
        border = BorderStroke(1.dp, DolphinColors.CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Tiến độ: $percent% · $doneCount / $totalCount bài",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = DolphinColors.InkText
            )
            LinearProgressIndicator(
                progress = { fraction },
                color = DolphinColors.TealPrimary,
                trackColor = Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun OceanRoadmapTrack(
    chapter: CurriculumChapter,
    completedSlugs: Set<String>,
    translate: (String) -> String,
    scrollOffsetPx: Float,
    mapTopInParentPx: Float,
    viewportHeightPx: Float,
    onMapPositioned: (Float) -> Unit,
    onOpenTopic: (String) -> Unit
) {
    val activeSlug = remember(chapter, completedSlugs) {
        chapter.topics.firstOrNull { it.entries.isNotEmpty() && !completedSlugs.contains(it.slug) }?.slug
    }

    val rowSpacing: Dp = 152.dp
    val topPadding: Dp = 68.dp
    val bottomPadding: Dp = 84.dp
    val bubbleSize: Dp = 84.dp
    val trackHeight: Dp = if (chapter.topics.isEmpty()) {
        260.dp
    } else {
        topPadding + rowSpacing * (chapter.topics.size - 1) + bottomPadding
    }

    val density = LocalDensity.current
    val trackHeightPx = with(density) { trackHeight.toPx() }
    val bgHeightDp = if (viewportHeightPx > 0f) {
        with(density) { viewportHeightPx.coerceAtMost(trackHeightPx).toDp() }
    } else {
        trackHeight
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
            .onGloballyPositioned { coords ->
                onMapPositioned(coords.positionInParent().y)
            }
            .clip(RoundedCornerShape(22.dp))
            .background(DolphinColors.OceanVoyageMid)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val rowSpacingPx = with(density) { rowSpacing.toPx() }
        val topPaddingPx = with(density) { topPadding.toPx() }
        val bubbleSizePx = with(density) { bubbleSize.toPx() }

        val maxImageTravelPx = (trackHeightPx - with(density) { bgHeightDp.toPx() }).coerceAtLeast(0f)
        val pinnedTranslationY = (scrollOffsetPx - mapTopInParentPx).coerceIn(0f, maxImageTravelPx)

        // Anchor the ocean illustration to the visible viewport while scrolling long chapters
        Image(
            painter = painterResource(R.drawable.ocean_map),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(bgHeightDp)
                .graphicsLayer { translationY = pinnedTranslationY }
        )

        val centerX = widthPx / 2f
        val waveAmplitude = (widthPx * 0.24f).coerceAtMost(with(density) { 105.dp.toPx() })
        val nodeCenters = remember(chapter.topics.size, centerX, topPaddingPx, rowSpacingPx) {
            chapter.topics.indices.map { index ->
                Offset(
                    x = centerX,
                    y = topPaddingPx + index * rowSpacingPx
                )
            }
        }

        // Smooth S-curve sand path weaving left and right through each centered node
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (nodeCenters.size >= 2) {
                val startY = nodeCenters.first().y
                val endY = nodeCenters.last().y
                val path = Path().apply {
                    moveTo(centerX, startY)
                    val totalSpan = endY - startY
                    val steps = (chapter.topics.size - 1) * 24
                    for (step in 1..steps) {
                        val t = step.toFloat() / steps.toFloat()
                        val y = startY + t * totalSpan
                        val phase = (y - startY) / rowSpacingPx
                        val x = centerX - waveAmplitude * sin(PI.toFloat() * phase)
                        lineTo(x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(0x78F4EBD0),
                    style = Stroke(
                        width = 28.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.50f),
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    )
                )
            }
        }

        chapter.topics.forEachIndexed { index, topic ->
            val center = nodeCenters[index]
            val isPlayable = topic.entries.isNotEmpty()
            val isCompleted = isPlayable && completedSlugs.contains(topic.slug)
            val isCurrent = isPlayable && topic.slug == activeSlug
            val nodeDrawSize = if (isCurrent) 94.dp else bubbleSize
            val nodeDrawSizePx = with(density) { nodeDrawSize.toPx() }

            // Centered node bubble + status pill underneath
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (center.y - nodeDrawSizePx / 2f).roundToInt()
                        )
                    }
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(nodeDrawSize)
                        .semantics { contentDescription = topic.title }
                        .clip(CircleShape)
                        .clickable { onOpenTopic(topic.slug) }
                        .testTag("topic_bubble_${topic.slug}")
                ) {
                    if (isCurrent) {
                        Surface(
                            shape = CircleShape,
                            color = DolphinColors.VoyageGold.copy(alpha = 0.32f),
                            border = BorderStroke(3.dp, DolphinColors.VoyageCream),
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFFEE9C),
                                                DolphinColors.VoyageGold
                                            )
                                        )
                                    )
                            )
                        }
                        Image(
                            painter = painterResource(R.drawable.mascot_dolphin_practice),
                            contentDescription = topic.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(nodeDrawSize)
                        )
                    } else if (!isPlayable) {
                        Image(
                            painter = painterResource(R.drawable.roadmap_node_locked),
                            contentDescription = topic.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(nodeDrawSize)
                                .alpha(0.94f)
                        )
                    } else if (topic.icon == "book") {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF0F8FF),
                            border = BorderStroke(3.dp, Color(0xFFFDF2DA)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(nodeDrawSize - 6.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.roadmap_node_book),
                                    contentDescription = topic.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(nodeDrawSize * 0.62f)
                                )
                            }
                        }
                    } else if (topic.icon == "play" || topic.icon == "dolphin") {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1D9BF0),
                            border = BorderStroke(3.dp, Color(0xFFFDF2DA)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(nodeDrawSize - 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0xFF3CB8FF), Color(0xFF0A7AD1))
                                        )
                                    )
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.roadmap_play),
                                    contentDescription = topic.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(nodeDrawSize * 0.78f)
                                )
                            }
                        }
                    } else {
                        Image(
                            painter = painterResource(topicNodeRes(topic.icon)),
                            contentDescription = topic.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(nodeDrawSize)
                        )
                    }

                    if (isCompleted) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1E9E63),
                            border = BorderStroke(2.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Đã hoàn thành",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                val statusLabel = when {
                    !isPlayable -> translate("Chưa có bài luyện")
                    isCompleted -> "Đã hoàn thành"
                    isCurrent -> "Học tiếp"
                    else -> "Mở bài"
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenTopic(topic.slug) }
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !isPlayable -> DolphinColors.MutedText
                            isCompleted || isCurrent -> DolphinColors.TealDark
                            else -> DolphinColors.InkText
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            // Floating callout pill to the right of the current active node
            if (isCurrent) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset {
                            IntOffset(
                                x = with(density) { (-14).dp.roundToPx() },
                                y = (center.y - with(density) { 14.dp.toPx() }).roundToInt()
                            )
                        }
                        .clickable { onOpenTopic(topic.slug) }
                ) {
                    Text(
                        text = "Học tiếp nhé!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DolphinColors.TealDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@DrawableRes
private fun topicNodeRes(icon: String): Int = when (icon) {
    "dolphin" -> R.drawable.roadmap_node_play
    "pearl" -> R.drawable.roadmap_node_pearl
    "chest" -> R.drawable.roadmap_node_chest
    "book" -> R.drawable.roadmap_node_book
    "gift" -> R.drawable.roadmap_node_gift
    "play" -> R.drawable.roadmap_node_play
    "checklist" -> R.drawable.roadmap_node_checklist
    "open_book" -> R.drawable.roadmap_node_open_book
    "trophy" -> R.drawable.roadmap_node_trophy
    else -> R.drawable.roadmap_node_play
}
