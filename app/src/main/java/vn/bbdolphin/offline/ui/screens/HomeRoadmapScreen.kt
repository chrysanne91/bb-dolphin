package vn.bbdolphin.offline.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
    streakDays: Int = 0,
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
    val allTopics = remember(chapters) { chapters.flatMap { it.topics } }
    val totalTopicsCount = allTopics.size.coerceAtLeast(1)
    val totalDoneCount = remember(allTopics, completedSlugs) {
        allTopics.count { completedSlugs.contains(it.slug) }
    }
    val nextActiveTopic = remember(currentChapter, completedSlugs) {
        currentChapter?.topics?.firstOrNull { !completedSlugs.contains(it.slug) && it.entries.isNotEmpty() }
            ?: currentChapter?.topics?.firstOrNull { it.entries.isNotEmpty() }
    }

    var chapterMenuOpen by remember { mutableStateOf(false) }
    var openedIslandIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val openedChapter = openedIslandIndex?.let { chapters.getOrNull(it) }
    if (openedIslandIndex != null && openedChapter != null) {
        BackHandler { openedIslandIndex = null }
        IslandInteriorRoadmapView(
            chapterIndex = openedIslandIndex!!,
            chapter = openedChapter,
            completedSlugs = completedSlugs,
            onBack = { openedIslandIndex = null },
            onOpenTopic = onOpenTopic,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DolphinColors.OceanVoyageTop,
                        DolphinColors.OceanVoyageMid,
                        DolphinColors.OceanVoyageBottom
                    )
                )
            )
    ) {
        // Subtle calm ocean wave arcs and sea sparkles across the canvas
        OceanVoyageBackdrop(modifier = Modifier.fillMaxSize())

        // Scrollable 6-Island Voyage Map
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            AdaptiveCenteredColumn {
                Spacer(Modifier.height(104.dp))

                if (chapters.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DolphinColors.VoyageCream,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                    ) {
                        Text(
                            text = translate("Chưa mở được giáo trình tiếng Anh."),
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = DolphinColors.InkText
                        )
                    }
                } else {
                    IslandArchipelagoMap(
                        chapters = chapters,
                        activeChapterIndex = safeIndex,
                        completedSlugs = completedSlugs,
                        onIslandClick = { idx ->
                            onSelectChapter(idx)
                            openedIslandIndex = idx
                        }
                    )
                }

                // Clearance for the floating bottom bar and mascot
                Spacer(Modifier.height(148.dp))
            }
        }

        // Top Floating HUD (Left stage pill + Right streak/stars + quick practice buttons)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            AdaptiveCenteredColumn {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Left Stage Selector Pill
                    Box {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = DolphinColors.VoyageCream,
                            border = BorderStroke(1.5.dp, DolphinColors.VoyageGoldBorder),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { chapterMenuOpen = true }
                                .testTag("chapter_selector")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.bb_dolphin_emblem),
                                    contentDescription = "BB Dolphin",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Cambridge",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DolphinColors.InkText
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DolphinColors.VoyageCoral
                                ) {
                                    Text(
                                        text = "$totalDoneCount/$totalTopicsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Chọn đảo",
                                    tint = DolphinColors.InkText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = chapterMenuOpen,
                            onDismissRequest = { chapterMenuOpen = false }
                        ) {
                            chapters.forEachIndexed { idx, ch ->
                                val done = ch.topics.count { completedSlugs.contains(it.slug) }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Đảo ${idx + 1} · ${ch.title} ($done/${ch.topics.size})",
                                            fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        chapterMenuOpen = false
                                        onSelectChapter(idx)
                                        openedIslandIndex = idx
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(translate("Luyện tập")) },
                                onClick = {
                                    chapterMenuOpen = false
                                    onOpenPractice()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(translate("Nói")) },
                                onClick = {
                                    chapterMenuOpen = false
                                    onOpenPersonalSpeaking()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bài mẫu A1") },
                                onClick = {
                                    chapterMenuOpen = false
                                    onOpenPilot()
                                }
                            )
                        }
                    }

                    // Right HUD: Streak + Stars + Quick circular tools
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HudStatPill(
                                iconRes = R.drawable.ic_streak_flame,
                                contentDescription = "Chuỗi ngày học",
                                count = streakDays,
                                testTag = "hud_streak_pill"
                            )
                            HudStatPill(
                                iconRes = R.drawable.ic_reward_star,
                                contentDescription = "Bài đã hoàn thành",
                                count = completedSlugs.size,
                                testTag = "hud_completed_pill"
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = DolphinColors.VoyageHudDark,
                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.28f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(onClick = onOpenPersonalSpeaking)
                                    .testTag("roadmap_quick_speak")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = translate("Nói"),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = DolphinColors.VoyageCream,
                                border = BorderStroke(1.5.dp, DolphinColors.VoyageGoldBorder),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(onClick = onOpenPractice)
                                    .testTag("roadmap_quick_practice")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(R.drawable.mascot_dolphin_practice),
                                        contentDescription = translate("Luyện tập"),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Mascot + "Vào học ngay" Bar
        if (currentChapter != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                AdaptiveCenteredColumn {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Floating Dolphin Mascot with "Xin chào" chip
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(end = 4.dp, bottom = 6.dp)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenPilot)
                                .testTag("roadmap_quick_pilot")
                        ) {
                            Image(
                                painter = painterResource(R.drawable.mascot_dolphin_graduate),
                                contentDescription = "Mở bài mẫu chào hỏi A1",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(64.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DolphinColors.VoyageGold,
                                border = BorderStroke(1.dp, DolphinColors.VoyageGoldBorder),
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = "Xin chào",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DolphinColors.InkText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Dark Sleek Bottom Action Bar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DolphinColors.VoyageBarDark,
                            border = BorderStroke(1.4.dp, DolphinColors.VoyageGoldBorder.copy(alpha = 0.85f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 60.dp)
                                .clickable {
                                    if (nextActiveTopic != null) {
                                        onOpenTopic(nextActiveTopic.slug)
                                    } else {
                                        openedIslandIndex = safeIndex
                                    }
                                }
                                .testTag("roadmap_start_now_bar")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.1f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Image(
                                            painter = painterResource(R.drawable.img_sailboat_marker),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Vào học ngay",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DolphinColors.VoyageGold
                                    )
                                    val subLabel = nextActiveTopic?.let {
                                        "Chặng ${safeIndex + 1} · ${it.title}"
                                    } ?: "Chặng ${safeIndex + 1} · ${currentChapter.title}"
                                    Text(
                                        text = subLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DolphinColors.VoyageCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Bắt đầu học",
                                    tint = DolphinColors.VoyageCream,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStatPill(
    iconRes: Int,
    contentDescription: String,
    count: Int,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DolphinColors.VoyageHudDark,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun OceanVoyageBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val waveColor = Color.White.copy(alpha = 0.11f)
        val dotColor = Color.White.copy(alpha = 0.16f)

        val rows = 10
        val cols = 3
        for (r in 0 until rows) {
            val baseY = h * (0.08f + r * 0.095f)
            for (c in 0 until cols) {
                val shift = if (r % 2 == 0) 0.10f else 0.22f
                val startX = w * (shift + c * 0.34f)
                if (startX + 64f < w) {
                    val path = Path().apply {
                        moveTo(startX, baseY)
                        quadraticTo(startX + 26f, baseY - 7f, startX + 54f, baseY)
                    }
                    drawPath(
                        path = path,
                        color = waveColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            // Subtle ocean sparkle dots
            val dotX = w * (((r * 37 + 19) % 88) / 100f + 0.06f)
            drawCircle(
                color = dotColor,
                radius = 2.2.dp.toPx(),
                center = Offset(dotX, baseY + 18f)
            )
        }
    }
}

@Composable
private fun IslandArchipelagoMap(
    chapters: List<CurriculumChapter>,
    activeChapterIndex: Int,
    completedSlugs: Set<String>,
    onIslandClick: (Int) -> Unit
) {
    val islandStepDp = 216.dp
    val firstIslandTopDp = 82.dp
    val islandWidth = 176.dp
    val islandHeight = 148.dp
    val totalHeight: Dp = firstIslandTopDp + (chapters.size * 216).dp + 16.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val stepPx = with(density) { islandStepDp.toPx() }
        val firstCenterYPx = with(density) { (firstIslandTopDp + islandHeight / 2f).toPx() }
        val maxBoxWidthDp = maxWidth

        val centerRatios = remember(chapters.size) {
            chapters.indices.map { idx ->
                when (idx % 2) {
                    0 -> 0.34f
                    else -> 0.67f
                }
            }
        }

        val islandCenters = remember(chapters.size, widthPx, stepPx, firstCenterYPx) {
            chapters.indices.map { idx ->
                Offset(
                    x = widthPx * centerRatios[idx],
                    y = firstCenterYPx + idx * stepPx
                )
            }
        }

        // Dotted sea route & calm water halo behind islands
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (islandCenters.size >= 2) {
                val seaPath = Path().apply {
                    moveTo(islandCenters[0].x, islandCenters[0].y + 18.dp.toPx())
                    for (i in 0 until islandCenters.lastIndex) {
                        val p0 = Offset(islandCenters[i].x, islandCenters[i].y + 22.dp.toPx())
                        val p1 = Offset(islandCenters[i + 1].x, islandCenters[i + 1].y - 12.dp.toPx())
                        val midY = (p0.y + p1.y) / 2f
                        cubicTo(p0.x, midY, p1.x, midY, p1.x, p1.y)
                    }
                }
                drawPath(
                    path = seaPath,
                    color = Color.White.copy(alpha = 0.56f),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 20f), 0f)
                    )
                )
            }

            // Soft sunlit halo under the active island
            islandCenters.getOrNull(activeChapterIndex)?.let { activeCenter ->
                drawOval(
                    color = DolphinColors.VoyageGold.copy(alpha = 0.16f),
                    topLeft = Offset(activeCenter.x - 98.dp.toPx(), activeCenter.y + 8.dp.toPx()),
                    size = Size(196.dp.toPx(), 74.dp.toPx())
                )
            }
        }

        chapters.forEachIndexed { idx, chapter ->
            val centerX = maxBoxWidthDp * centerRatios[idx]
            val islandTopY = firstIslandTopDp + (islandStepDp * idx)
            val doneCount = chapter.topics.count { completedSlugs.contains(it.slug) }
            val totalCount = chapter.topics.size
            val isCompleted = totalCount > 0 && doneCount >= totalCount
            val isActive = idx == activeChapterIndex
            val isUpcoming = idx > activeChapterIndex && doneCount == 0
            val isUnauthored = chapter.topics.all { it.entries.isEmpty() }

            val nodeSlotWidth = 224.dp
            val slotX = (centerX - nodeSlotWidth / 2)
                .coerceIn(4.dp, (maxBoxWidthDp - nodeSlotWidth - 4.dp).coerceAtLeast(4.dp))

            // Callout Bubble + Sailboat anchored above the active island
            if (isActive) {
                val calloutLabel = when {
                    isCompleted -> "ÔN TẬP"
                    doneCount > 0 -> "HỌC TIẾP"
                    else -> "BẮT ĐẦU"
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(nodeSlotWidth)
                        .offset(x = slotX, y = islandTopY - 82.dp)
                ) {
                    StartCalloutBubble(text = calloutLabel)
                    Spacer(Modifier.height(4.dp))
                    Image(
                        painter = painterResource(R.drawable.img_sailboat_marker),
                        contentDescription = "Thuyền đang ở chặng ${idx + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            // Island Card (Sprite + Status Badge + Label)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(nodeSlotWidth)
                    .offset(x = slotX, y = islandTopY)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onIslandClick(idx) }
                    .padding(vertical = 4.dp)
                    .testTag("roadmap_island_${idx + 1}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = islandWidth, height = islandHeight)
                ) {
                    // Drifting clouds over upcoming islands
                    if (isUpcoming) {
                        Canvas(
                            modifier = Modifier
                                .size(width = 72.dp, height = 34.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = (-6).dp, y = 14.dp)
                        ) {
                            drawPuffyCloud()
                        }
                    }

                    Image(
                        painter = painterResource(
                            if (isUpcoming && !isActive) R.drawable.img_island_upcoming
                            else R.drawable.img_island_active
                        ),
                        contentDescription = "Đảo ${idx + 1}: ${chapter.title}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Status badge on island shoulder
                    when {
                        isCompleted -> {
                            Image(
                                painter = painterResource(R.drawable.ic_reward_star),
                                contentDescription = "Đã hoàn thành chặng",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.TopStart)
                                    .offset(x = 12.dp, y = 12.dp)
                            )
                        }
                        isUnauthored -> {
                            Surface(
                                shape = CircleShape,
                                color = DolphinColors.VoyageHudDark,
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.TopStart)
                                    .offset(x = 12.dp, y = 12.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_lock_badge),
                                        contentDescription = "Sắp mở",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        !isActive -> {
                            Surface(
                                shape = CircleShape,
                                color = DolphinColors.VoyageHudDark,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.TopStart)
                                    .offset(x = 14.dp, y = 14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Chặng ${idx + 1} · ${chapter.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive || isCompleted) DolphinColors.VoyageCream else DolphinColors.VoyageLabelMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$doneCount/$totalCount bài",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = if (isActive) 0.92f else 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun StartCalloutBubble(text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = DolphinColors.VoyageGold,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
            shadowElevation = 4.dp
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = DolphinColors.InkText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        Canvas(modifier = Modifier.size(width = 16.dp, height = 8.dp)) {
            val pointer = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = pointer, color = DolphinColors.VoyageGold)
        }
    }
}

private fun DrawScope.drawPuffyCloud() {
    val cloudColor = Color.White.copy(alpha = 0.72f)
    drawRoundRect(
        color = cloudColor,
        topLeft = Offset(size.width * 0.12f, size.height * 0.42f),
        size = Size(size.width * 0.76f, size.height * 0.48f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawCircle(
        color = cloudColor,
        radius = size.height * 0.34f,
        center = Offset(size.width * 0.38f, size.height * 0.45f)
    )
    drawCircle(
        color = cloudColor,
        radius = size.height * 0.28f,
        center = Offset(size.width * 0.63f, size.height * 0.48f)
    )
}

@Composable
private fun IslandInteriorRoadmapView(
    chapterIndex: Int,
    chapter: CurriculumChapter,
    completedSlugs: Set<String>,
    onBack: () -> Unit,
    onOpenTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val doneCount = chapter.topics.count { completedSlugs.contains(it.slug) }
    val total = chapter.topics.size.coerceAtLeast(1)
    val percent = doneCount * 100 / total
    val nextTodoIndex = chapter.topics.indexOfFirst { !completedSlugs.contains(it.slug) }
        .let { if (it < 0) 0 else it }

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
                    // Island Header with Back Button
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DolphinColors.OceanGlass.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("island_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Quay lại bản đồ đảo",
                                    tint = DolphinColors.TealDark
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Chặng ${chapterIndex + 1} · ${chapter.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DolphinColors.TealDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${chapter.topics.size} bài học trên đảo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DolphinColors.MutedText
                                )
                            }
                            Image(
                                painter = painterResource(R.drawable.img_island_active),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(52.dp)
                                    .padding(end = 4.dp)
                            )
                        }
                    }

                    // Chapter Progress Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, DolphinColors.CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Tiến độ: $percent%  ·  $doneCount / ${chapter.topics.size} bài",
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

                    // Old Winding S-Curve Sandy Icon-Only Roadmap
                    IslandWindingTopicPath(
                        topics = chapter.topics,
                        completedSlugs = completedSlugs,
                        currentTopicIndex = nextTodoIndex,
                        onOpenTopic = onOpenTopic
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun IslandWindingTopicPath(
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
        val density = LocalDensity.current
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
