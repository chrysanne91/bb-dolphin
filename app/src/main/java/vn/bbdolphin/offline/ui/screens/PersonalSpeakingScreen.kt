package vn.bbdolphin.offline.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import vn.bbdolphin.offline.R
import vn.bbdolphin.offline.data.ImportProgressState
import vn.bbdolphin.offline.domain.BookSummary
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.domain.StudySchedule
import vn.bbdolphin.offline.ui.components.AdaptiveCenteredColumn
import vn.bbdolphin.offline.ui.components.DolphinCard
import vn.bbdolphin.offline.ui.components.DolphinTopBar
import vn.bbdolphin.offline.ui.components.MascotBadge
import vn.bbdolphin.offline.ui.components.PrimaryActionButton
import vn.bbdolphin.offline.ui.components.SecondaryActionButton
import vn.bbdolphin.offline.ui.theme.DolphinColors

@Composable
fun PersonalSpeakingScreen(
    studyLanguage: StudyLanguage,
    books: List<BookSummary>,
    selectedBookId: Long,
    selectedDay: Int,
    completedStudyDays: Set<Int>,
    importState: ImportProgressState,
    translate: (String) -> String,
    onBack: () -> Unit,
    onSelectBook: (Long) -> Unit,
    onSelectStudyLanguage: (StudyLanguage) -> Unit,
    onOpenStudyDay: (Long, Int) -> Unit,
    onImportDocument: (Uri) -> Unit,
    onPasteBook: (String, String, () -> Unit, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var showDocumentsTab by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var bookMenuExpanded by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val selectedBook = books.firstOrNull { it.id == selectedBookId } ?: books.firstOrNull()
    val schedule = remember(selectedBook) {
        selectedBook?.let { StudySchedule.days(it.dayCount) } ?: emptyMap()
    }
    val finalDay = remember(schedule) { schedule.keys.maxOrNull() ?: 0 }
    val normalizedDay = remember(schedule, selectedDay) { StudySchedule.select(schedule, selectedDay) }
    var dayPage by remember(selectedBook?.id, normalizedDay) {
        mutableIntStateOf(maxOf(0, (normalizedDay - 1) / 6))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onImportDocument(uri)
            statusNotice = "Đang đọc nguyên tài liệu trên điện thoại…"
        }
    }

    Scaffold(
        topBar = {
            DolphinTopBar(
                title = translate("Cá nhân · Nói"),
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
                    Text(
                        text = translate("Nhập PDF, TXT, ảnh hoặc văn bản · tài liệu lưu trên thiết bị. Online chấm hiểu ý khi đã kết nối AI; mất mạng dùng so khớp offline, đạt từ 70/100 và giữ đúng số, phủ định."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TabToggleButton(
                            label = "🎙 ${translate("Luyện nói")}",
                            selected = !showDocumentsTab,
                            testTag = "personal_tab_speak",
                            onClick = { showDocumentsTab = false },
                            modifier = Modifier.weight(1f)
                        )
                        TabToggleButton(
                            label = "＋ ${translate("Tài liệu")}",
                            selected = showDocumentsTab,
                            testTag = "personal_tab_docs",
                            onClick = { showDocumentsTab = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!showDocumentsTab) {
                        if (selectedBook == null || finalDay == 0) {
                            DolphinCard {
                                Text(
                                    text = translate("Chọn Tài liệu để thêm PDF, TXT hoặc ảnh và luyện nói offline."),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                PrimaryActionButton(
                                    text = "＋ ${translate("Thêm tài liệu")}",
                                    onClick = { showDocumentsTab = true }
                                )
                            }
                        } else {
                            DolphinCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedBook.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${selectedBook.sentenceCount} ${translate("mục luyện")} · $finalDay ${translate("ngày")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Image(
                                        painter = painterResource(R.drawable.mascot_dolphin_path),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 76.dp, height = 52.dp)
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                val first = dayPage * 6 + 1
                                val last = minOf(first + 5, finalDay)
                                val daysSlice = (first..last).toList()

                                daysSlice.chunked(2).forEach { pair ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                    ) {
                                        pair.forEach { dayNum ->
                                            val slot = schedule[dayNum]!!
                                            val isSelected = dayNum == normalizedDay
                                            val isDone = slot.mode == "daily" && completedStudyDays.contains(slot.firstDay)
                                            val isSpecial = slot.mode != "daily"
                                            val bg = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isSpecial -> DolphinColors.WarmReviewBg
                                                else -> MaterialTheme.colorScheme.primaryContainer
                                            }
                                            val fg = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                isSpecial -> DolphinColors.WarmReviewText
                                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = bg,
                                                border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 52.dp)
                                                    .clickable { onOpenStudyDay(selectedBook.id, dayNum) }
                                                    .testTag("day_slot_$dayNum")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = StudySchedule.label(dayNum, slot) + if (isDone) " ✓" else "",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = fg,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { if (dayPage > 0) dayPage-- },
                                        enabled = first > 1,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("days_prev_page")
                                    ) { Text("←") }

                                    Text(
                                        text = "$first–$last / $finalDay",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    OutlinedButton(
                                        onClick = { if (last < finalDay) dayPage++ },
                                        enabled = last < finalDay,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("days_next_page")
                                    ) { Text("→") }
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(R.drawable.bb_dolphin_logo),
                                contentDescription = "Logo BB Dolphin",
                                modifier = Modifier.size(112.dp)
                            )
                            Text(
                                text = translate("Cá nhân · Nói · Online / Offline"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SecondaryActionButton(
                            text = "${studyLanguage.label()} ▾",
                            onClick = { showLanguageDialog = true },
                            modifier = Modifier.testTag("personal_language_picker")
                        )

                        DolphinCard {
                            Text(
                                text = translate("Tài liệu của bạn"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            PrimaryActionButton(
                                text = "＋ ${translate("Thêm nguyên PDF / TXT / ảnh")}",
                                enabled = !importState.running,
                                onClick = {
                                    documentPickerLauncher.launch(
                                        arrayOf("application/pdf", "text/plain", "image/jpeg", "image/png", "image/webp")
                                    )
                                },
                                modifier = Modifier.testTag("import_document_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            SecondaryActionButton(
                                text = "${translate("Dán văn bản")} ${studyLanguage.displayName.lowercase()}",
                                onClick = { showPasteDialog = true },
                                modifier = Modifier.testTag("paste_text_button")
                            )
                            Spacer(Modifier.height(10.dp))
                            if (importState.running) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = when {
                                    importState.message.isNotBlank() -> importState.message
                                    statusNotice != null -> statusNotice!!
                                    else -> "Sách dài được đọc tự động từng trang, không cần tách file."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (importState.status == "failed") MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (books.isNotEmpty() && selectedBook != null) {
                            DolphinCard {
                                Text(
                                    text = "Sách đang chọn",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { bookMenuExpanded = true }
                                            .testTag("book_picker")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${selectedBook.title} (${selectedBook.sentenceCount} câu)",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = bookMenuExpanded,
                                        onDismissRequest = { bookMenuExpanded = false }
                                    ) {
                                        books.forEach { b ->
                                            DropdownMenuItem(
                                                text = { Text("${b.title} (${b.sentenceCount} câu)") },
                                                onClick = {
                                                    bookMenuExpanded = false
                                                    onSelectBook(b.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Bài học, tiến độ và giọng nói nằm trên điện thoại. Điểm so khớp dựa trên lời nhận dạng, không phải đánh giá phát âm chuyên sâu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(translate("Chọn ngôn ngữ")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudyLanguage.entries.forEach { lang ->
                        val active = lang == studyLanguage
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    showLanguageDialog = false
                                    onSelectStudyLanguage(lang)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(lang.label(), modifier = Modifier.weight(1f))
                                if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showPasteDialog) {
        var titleInput by remember { mutableStateOf("") }
        var textInput by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Thêm bài học offline") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Tên bài học") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("paste_title_input")
                    )
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Dán văn bản ${studyLanguage.displayName.lowercase()}…") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("paste_body_input")
                    )
                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPasteBook(
                            titleInput,
                            textInput,
                            { showPasteDialog = false; showDocumentsTab = false },
                            { err -> errorText = err }
                        )
                    },
                    modifier = Modifier.testTag("paste_submit_button")
                ) { Text("Tạo bài") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Huỷ") }
            }
        )
    }
}

@Composable
private fun TabToggleButton(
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
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
