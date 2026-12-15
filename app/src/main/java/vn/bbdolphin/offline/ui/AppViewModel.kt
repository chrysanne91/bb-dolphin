package vn.bbdolphin.offline.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.bbdolphin.offline.data.AssetDataSources
import vn.bbdolphin.offline.data.AudioCoach
import vn.bbdolphin.offline.data.CurriculumProgressStore
import vn.bbdolphin.offline.data.ImportProgressState
import vn.bbdolphin.offline.data.ImportService
import vn.bbdolphin.offline.data.LearnerSettingsState
import vn.bbdolphin.offline.data.LearnerSettingsStore
import vn.bbdolphin.offline.data.LearningReportSnapshot
import vn.bbdolphin.offline.data.LearningReportStore
import vn.bbdolphin.offline.data.LessonRepository
import vn.bbdolphin.offline.data.VocabularyStore
import vn.bbdolphin.offline.domain.BookSummary
import vn.bbdolphin.offline.domain.CurriculumChapter
import vn.bbdolphin.offline.domain.ListeningStory
import vn.bbdolphin.offline.domain.PilotLesson
import vn.bbdolphin.offline.domain.ReadingEntry
import vn.bbdolphin.offline.domain.SentenceInput
import vn.bbdolphin.offline.domain.StudyLanguage
import java.util.Locale

data class AppDataUiState(
    val ready: Boolean = false,
    val error: String? = null,
    val chapters: List<CurriculumChapter> = emptyList(),
    val pilotLesson: PilotLesson? = null,
    val listeningStories: List<ListeningStory> = emptyList(),
    val readingEntries: List<ReadingEntry> = emptyList(),
    val books: List<BookSummary> = emptyList(),
    val selectedBookId: Long = -1L,
    val selectedDay: Int = 1
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    val repository = LessonRepository(application)
    val settingsStore = LearnerSettingsStore(application)
    val reportStore = LearningReportStore(application)
    val progressStore = CurriculumProgressStore(application)
    val assets = AssetDataSources(application)
    val audioCoach = AudioCoach(application)
    val vocabularyStore = VocabularyStore(application)

    val settings: StateFlow<LearnerSettingsState> = settingsStore.state
    val report: StateFlow<LearningReportSnapshot> = reportStore.snapshot
    val completedTopics: StateFlow<Set<String>> = progressStore.completedTopics
    val completedListening: StateFlow<Set<String>> = progressStore.completedListening
    val selectedChapter: StateFlow<Int> = progressStore.selectedChapter
    val importState: StateFlow<ImportProgressState> = ImportService.state
    val vocabCards = vocabularyStore.cards

    private val _data = MutableStateFlow(AppDataUiState())
    val data: StateFlow<AppDataUiState> = _data.asStateFlow()

    private val _selectedBookByLang = MutableStateFlow<Pair<Long, Int>>(-1L to 1)

    val booksForCurrentLanguage: StateFlow<List<BookSummary>> = combine(
        repository.observeBooks(),
        settings
    ) { allBooks, currentSettings ->
        allBooks.filter { it.language == currentSettings.studyLanguage }
    }.catch { err ->
        if (err is CancellationException) throw err
        Log.e("BBDolphin", "Unable to observe personal lessons", err)
        _data.value = _data.value.copy(error = "Chưa mở được dữ liệu bài học cá nhân.")
        emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            runCatching {
                repository.seedIfEmpty()
                val chapters = assets.loadRoadmap()
                val pilot = assets.loadPilotLesson()
                val stories = assets.loadListeningStories()
                val readings = assets.loadReadingEntries()
                vocabularyStore.seedFromCurriculumIfEmpty(stories, readings, chapters)
                val lang = settings.value.studyLanguage
                val savedBook = progressStore.getSelectedBookId(lang)
                val savedDay = progressStore.getSelectedDay(lang)
                _selectedBookByLang.value = savedBook to savedDay
                _data.value = _data.value.copy(
                    ready = true,
                    chapters = chapters,
                    pilotLesson = pilot,
                    listeningStories = stories,
                    readingEntries = readings,
                    selectedBookId = savedBook,
                    selectedDay = savedDay
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.e("BBDolphin", "Startup data loading failed", err)
                _data.value = _data.value.copy(
                    ready = true,
                    error = err.message ?: "Chưa mở được dữ liệu bài học."
                )
            }
        }

        viewModelScope.launch {
            booksForCurrentLanguage.collect { list ->
                val lang = settings.value.studyLanguage
                val preferred = progressStore.getSelectedBookId(lang)
                val chosen = list.firstOrNull { it.id == preferred } ?: list.firstOrNull()
                val day = if (chosen != null && chosen.id == preferred) {
                    progressStore.getSelectedDay(lang)
                } else 1
                _data.value = _data.value.copy(
                    books = list,
                    selectedBookId = chosen?.id ?: -1L,
                    selectedDay = day
                )
            }
        }

        viewModelScope.launch {
            importState.collect { st ->
                if (st.status == "completed" && st.bookId > 0) {
                    val imported = repository.getBookById(st.bookId)
                    if (imported != null) {
                        settingsStore.setStudyLanguage(imported.language)
                        progressStore.saveBookSelection(imported.language, imported.id, 1)
                        _data.value = _data.value.copy(
                            selectedBookId = imported.id,
                            selectedDay = 1
                        )
                    }
                }
            }
        }
    }

    fun t(vietnamese: String): String =
        assets.translateUi(vietnamese, settings.value.displayLanguage)

    fun selectBook(bookId: Long) {
        val lang = settings.value.studyLanguage
        progressStore.saveBookSelection(lang, bookId, 1)
        _data.value = _data.value.copy(selectedBookId = bookId, selectedDay = 1)
    }

    fun selectDay(bookId: Long, day: Int) {
        val lang = settings.value.studyLanguage
        progressStore.saveBookSelection(lang, bookId, day)
        _data.value = _data.value.copy(selectedBookId = bookId, selectedDay = day)
    }

    fun selectStudyLanguage(language: StudyLanguage) {
        settingsStore.setStudyLanguage(language)
    }

    fun addPastedBook(title: String, rawText: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val cleanTitle = title.trim()
        val lang = settings.value.studyLanguage
        val entries: List<SentenceInput> = lang.parse(rawText)
        if (cleanTitle.isEmpty() || entries.isEmpty()) {
            onError("Nhập tên bài học và ít nhất một câu luyện.")
            return
        }
        viewModelScope.launch {
            val id = repository.addBook(cleanTitle, entries, null, lang)
            progressStore.saveBookSelection(lang, id, 1)
            _data.value = _data.value.copy(selectedBookId = id, selectedDay = 1)
            onSuccess()
        }
    }

    fun startDocumentImport(uri: Uri) {
        val app = getApplication<Application>()
        var name = "Tài liệu mới"
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) name = c.getString(0) ?: name
            }
        }
        var mime = app.contentResolver.getType(uri)
        if (mime.isNullOrBlank() || mime == "application/octet-stream") {
            mime = if (name.lowercase(Locale.ROOT).endsWith(".pdf")) "application/pdf" else "text/plain"
        }
        ImportService.start(app, uri, name, mime, settings.value.studyLanguage)
    }

    override fun onCleared() {
        audioCoach.close()
        super.onCleared()
    }
}
