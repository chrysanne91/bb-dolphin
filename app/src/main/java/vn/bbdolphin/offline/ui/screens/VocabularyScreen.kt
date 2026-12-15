package vn.bbdolphin.offline.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.bbdolphin.offline.data.AssetDataSources
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.data.VocabularyStore
import vn.bbdolphin.offline.domain.SrsReviewRating
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.VocabCard
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

@Composable
fun VocabularyScreen(
    voiceName: String,
    assets: AssetDataSources,
    audioCoach: AudioCoach,
    vocabularyStore: VocabularyStore,
    reportStore: LearningReportStore,
    onBack: () -> Unit
) {
    val cards by vocabularyStore.cards.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    val sessionStartedAt = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.stopPlayback()
            val elapsed = (SystemClock.elapsedRealtime() - sessionStartedAt.longValue).coerceAtLeast(0L)
            if (elapsed >= 2000L) {
                reportStore.addStudySession("Kho từ vựng · Flashcard", "Từ vựng", elapsed)
            }
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = "Kho từ vựng · SRS",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vocab_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Thêm từ mới")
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            AdaptiveCenteredColumn {
                Column(modifier = Modifier.fillMaxSize()) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Flashcard", "Trắc nghiệm", "Kho từ").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                                modifier = Modifier.testTag("vocab_tab_$idx")
                            ) {
                                Text(label)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when (selectedTab) {
                        0 -> FlashcardDeckPane(
                            cards = cards,
                            onSpeak = { word -> audioCoach.speakOrPlayBundled(word, StudyLanguage.EN, voiceName, 0.9f) },
                            onRate = { word, rating ->
                                vocabularyStore.recordReview(word, rating, reportStore)
                            }
                        )
                        1 -> VocabQuizPane(
                            cards = cards,
                            onSpeak = { word -> audioCoach.speakOrPlayBundled(word, StudyLanguage.EN, voiceName, 0.9f) },
                            onAnswer = { card, isCorrect ->
                                val rating = if (isCorrect) SrsReviewRating.MASTERED else SrsReviewRating.FORGOT
                                vocabularyStore.recordReview(card.word, rating, reportStore)
                            }
                        )
                        else -> WordbookPane(
                            cards = cards,
                            assets = assets,
                            onSpeak = { word -> audioCoach.speakOrPlayBundled(word, StudyLanguage.EN, voiceName, 0.9f) },
                            onSaveWord = { word, meaning ->
                                vocabularyStore.addOrUpdateWord(word, meaning, source = "Từ điển Anh–Việt")
                            },
                            onRemoveWord = { word -> vocabularyStore.removeWord(word) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var newWord by remember { mutableStateOf("") }
        var newMeaning by remember { mutableStateOf("") }
        var newExample by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Thêm từ vào sổ tay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newWord,
                        onValueChange = { newWord = it },
                        label = { Text("Từ hoặc cụm tiếng Anh") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vocab_dialog_word")
                    )
                    OutlinedTextField(
                        value = newMeaning,
                        onValueChange = { newMeaning = it },
                        label = { Text("Nghĩa tiếng Việt") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vocab_dialog_meaning")
                    )
                    OutlinedTextField(
                        value = newExample,
                        onValueChange = { newExample = it },
                        label = { Text("Câu ví dụ (tùy chọn)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newWord.isNotBlank() && newMeaning.isNotBlank(),
                    onClick = {
                        vocabularyStore.addOrUpdateWord(newWord, newMeaning, newExample, "Tự thêm")
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("vocab_dialog_save")
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun FlashcardDeckPane(
    cards: List<VocabCard>,
    onSpeak: (String) -> Unit,
    onRate: (String, SrsReviewRating) -> Unit
) {
    val now = remember(cards) { System.currentTimeMillis() }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = Due, 1 = Weak, 2 = All
    val deck = remember(cards, filterMode, now) {
        when (filterMode) {
            0 -> cards.filter { it.isDue(now) }.sortedByDescending { it.priorityScore(now) }
            1 -> cards.filter { it.wrongCount > 0 || it.boxLevel == 0 }.sortedByDescending { it.priorityScore(now) }
            else -> cards
        }
    }

    var cursor by remember(filterMode, deck.size) { mutableIntStateOf(0) }
    var flipped by remember(cursor, filterMode) { mutableStateOf(false) }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "card_flip"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val dueCount = remember(cards, now) { cards.count { it.isDue(now) } }
        val weakCount = remember(cards) { cards.count { it.wrongCount > 0 || it.boxLevel == 0 } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = filterMode == 0,
                onClick = { filterMode = 0 },
                label = { Text("Cần ôn ($dueCount)") }
            )
            FilterChip(
                selected = filterMode == 1,
                onClick = { filterMode = 1 },
                label = { Text("Hay sai ($weakCount)") }
            )
            FilterChip(
                selected = filterMode == 2,
                onClick = { filterMode = 2 },
                label = { Text("Tất cả (${cards.size})") }
            )
        }

        if (deck.isEmpty()) {
            DolphinCard {
                Text(
                    text = if (filterMode == 0) "Tuyệt vời! Bạn đã ôn hết các thẻ đến hạn hôm nay."
                    else "Chưa có thẻ từ vựng trong mục này.",
                    style = MaterialTheme.typography.titleMedium,
                    color = DolphinColors.SuccessGreen
                )
                Spacer(Modifier.height(8.dp))
                SecondaryActionButton(
                    text = "Xem tất cả ${cards.size} thẻ",
                    onClick = { filterMode = 2 }
                )
            }
            return@Column
        }

        val card = deck[cursor % deck.size]
        Text(
            text = "Thẻ ${(cursor % deck.size) + 1}/${deck.size} · Cấp độ SRS ${card.boxLevel + 1}/5",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (rotation > 90f) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 230.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable { flipped = !flipped }
                .testTag("flashcard_surface")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .graphicsLayer {
                        if (rotation > 90f) rotationY = 180f
                    }
            ) {
                if (rotation <= 90f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = card.source,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = card.word,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        SecondaryActionButton(
                            text = "🔊 Nghe phát âm",
                            onClick = { onSpeak(card.word) },
                            modifier = Modifier.testTag("flashcard_listen")
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Chạm thẻ để lật xem nghĩa",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = card.meaning,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (card.example.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "“${card.example}”",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Chạm thẻ để quay lại mặt trước",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    onRate(card.word, SrsReviewRating.FORGOT)
                    flipped = false
                    cursor = (cursor + 1) % maxOf(1, deck.size)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DolphinColors.ErrorRose),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("srs_forgot")
            ) {
                Text("Chưa nhớ")
            }
            Button(
                onClick = {
                    onRate(card.word, SrsReviewRating.HARD)
                    flipped = false
                    cursor = (cursor + 1) % maxOf(1, deck.size)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DolphinColors.AmberGold),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("srs_hard")
            ) {
                Text("Tạm nhớ")
            }
            Button(
                onClick = {
                    onRate(card.word, SrsReviewRating.MASTERED)
                    flipped = false
                    cursor = (cursor + 1) % maxOf(1, deck.size)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DolphinColors.SuccessGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("srs_mastered")
            ) {
                Text("Thành thạo")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun VocabQuizPane(
    cards: List<VocabCard>,
    onSpeak: (String) -> Unit,
    onAnswer: (VocabCard, Boolean) -> Unit
) {
    if (cards.size < 4) {
        DolphinCard {
            Text(
                text = "Cần ít nhất 4 từ trong Kho từ để mở Trắc nghiệm nhanh.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    var questionIdx by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var selectedMeaning by remember(questionIdx) { mutableStateOf<String?>(null) }

    val target = cards[questionIdx % cards.size]
    val options = remember(questionIdx, cards.size) {
        val distractors = cards
            .filter { !it.word.equals(target.word, ignoreCase = true) }
            .shuffled()
            .take(3)
            .map { it.meaning }
        (distractors + target.meaning).shuffled()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        DolphinCard {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Chọn nghĩa đúng (+10 XP)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "🔥 Chuỗi: $streak",
                    style = MaterialTheme.typography.labelLarge,
                    color = DolphinColors.AmberGold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = target.word,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            SecondaryActionButton(
                text = "🔊 Nghe từ này",
                onClick = { onSpeak(target.word) }
            )
        }

        options.forEachIndexed { idx, option ->
            val answered = selectedMeaning != null
            val isChosen = selectedMeaning == option
            val isCorrectOption = option == target.meaning
            val bg = when {
                !answered -> MaterialTheme.colorScheme.surface
                isCorrectOption -> DolphinColors.SuccessBg
                isChosen -> DolphinColors.ErrorBg
                else -> MaterialTheme.colorScheme.surface
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(
                    1.dp,
                    when {
                        answered && isCorrectOption -> DolphinColors.SuccessGreen
                        answered && isChosen -> DolphinColors.ErrorRose
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(enabled = !answered) {
                        selectedMeaning = option
                        val correct = option == target.meaning
                        streak = if (correct) streak + 1 else 0
                        onAnswer(target, correct)
                    }
                    .testTag("vocab_quiz_option_$idx")
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (selectedMeaning != null) {
            PrimaryActionButton(
                text = "Câu tiếp theo →",
                onClick = { questionIdx = (questionIdx + 1) % cards.size },
                modifier = Modifier.testTag("vocab_quiz_next")
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WordbookPane(
    cards: List<VocabCard>,
    assets: AssetDataSources,
    onSpeak: (String) -> Unit,
    onSaveWord: (String, String) -> Unit,
    onRemoveWord: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var dictResults by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(query) {
        dictResults = if (query.trim().length >= 2) assets.searchDictionary(query, limit = 20) else emptyList()
    }

    val filteredSaved = remember(cards, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) cards
        else cards.filter {
            it.word.lowercase().contains(q) || it.meaning.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Tìm trong kho từ & từ điển Anh–Việt…") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wordbook_search")
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (dictResults.isNotEmpty()) {
                item(key = "dict_header") {
                    Text(
                        text = "Kết quả từ điển Anh–Việt",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(dictResults, key = { "dict_${it.first}" }) { (word, meaning) ->
                    val alreadySaved = cards.any { it.word.equals(word, ignoreCase = true) }
                    DolphinCard(contentPadding = 12.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { onSpeak(word) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Nghe $word")
                            }
                            TextButton(
                                enabled = !alreadySaved,
                                onClick = { onSaveWord(word, meaning) }
                            ) {
                                Text(if (alreadySaved) "Đã lưu" else "+ Lưu")
                            }
                        }
                    }
                }
            }

            item(key = "saved_header") {
                Text(
                    text = "Sổ tay của bạn (${filteredSaved.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(filteredSaved, key = { "saved_${it.word}" }) { card ->
                DolphinCard(contentPadding = 12.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${card.word}  ·  Hộp ${card.boxLevel + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = card.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onSpeak(card.word) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Nghe ${card.word}")
                        }
                        IconButton(
                            onClick = { onRemoveWord(card.word) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa ${card.word}")
                        }
                    }
                }
            }
        }
    }
}
