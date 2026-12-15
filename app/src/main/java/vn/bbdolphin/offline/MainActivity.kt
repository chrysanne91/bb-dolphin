package vn.bbdolphin.offline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import vn.bbdolphin.offline.data.configureAppCheck
import vn.bbdolphin.offline.domain.SpeedOption
import vn.bbdolphin.offline.domain.StudyLanguage
import vn.bbdolphin.offline.ui.AppViewModel
import vn.bbdolphin.offline.ui.components.DolphinBottomBar
import vn.bbdolphin.offline.ui.components.MainTab
import vn.bbdolphin.offline.ui.navigation.AiCoachRoute
import vn.bbdolphin.offline.ui.navigation.GuidedLessonRoute
import vn.bbdolphin.offline.ui.navigation.HomeRoute
import vn.bbdolphin.offline.ui.navigation.ListeningRoute
import vn.bbdolphin.offline.ui.navigation.PersonalSpeakingRoute
import vn.bbdolphin.offline.ui.navigation.PilotLessonRoute
import vn.bbdolphin.offline.ui.navigation.PracticeHubRoute
import vn.bbdolphin.offline.ui.navigation.ProfileRoute
import vn.bbdolphin.offline.ui.navigation.ProgressRoute
import vn.bbdolphin.offline.ui.navigation.ReadingRoute
import vn.bbdolphin.offline.ui.navigation.StudyGameRoute
import vn.bbdolphin.offline.ui.navigation.TerminalDrillRoute
import vn.bbdolphin.offline.ui.navigation.VocabularyRoute
import vn.bbdolphin.offline.ui.screens.AiCoachScreen
import vn.bbdolphin.offline.ui.screens.GuidedLessonScreen
import vn.bbdolphin.offline.ui.screens.HomeRoadmapScreen
import vn.bbdolphin.offline.ui.screens.ListeningScreen
import vn.bbdolphin.offline.ui.screens.PersonalSpeakingScreen
import vn.bbdolphin.offline.ui.screens.PilotLessonScreen
import vn.bbdolphin.offline.ui.screens.PracticeHubScreen
import vn.bbdolphin.offline.ui.screens.ProfileScreen
import vn.bbdolphin.offline.ui.screens.ProgressScreen
import vn.bbdolphin.offline.ui.screens.ReadingScreen
import vn.bbdolphin.offline.ui.screens.StudyGameScreen
import vn.bbdolphin.offline.ui.screens.TerminalDrillScreen
import vn.bbdolphin.offline.ui.screens.VocabularyScreen
import vn.bbdolphin.offline.ui.theme.BBDolphinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            BBDolphinTheme {
                BBDolphinApp()
            }
        }
    }
}

@Composable
fun BBDolphinApp(vm: AppViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val data by vm.data.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val report by vm.report.collectAsStateWithLifecycle()
    val completedTopics by vm.completedTopics.collectAsStateWithLifecycle()
    val completedListening by vm.completedListening.collectAsStateWithLifecycle()
    val selectedChapter by vm.selectedChapter.collectAsStateWithLifecycle()
    val importState by vm.importState.collectAsStateWithLifecycle()
    val voices by vm.audioCoach.availableVoices.collectAsStateWithLifecycle()
    val vocabCards by vm.vocabCards.collectAsStateWithLifecycle()
    val dueVocabCount = remember(vocabCards) {
        val now = System.currentTimeMillis()
        vocabCards.count { it.isDue(now) }
    }

    val showBottomBar = destination == null ||
        destination.hasRoute<HomeRoute>() ||
        destination.hasRoute<PracticeHubRoute>() ||
        destination.hasRoute<PersonalSpeakingRoute>() ||
        destination.hasRoute<ListeningRoute>() ||
        destination.hasRoute<ReadingRoute>() ||
        destination.hasRoute<ProgressRoute>() ||
        destination.hasRoute<ProfileRoute>()

    val currentTab = when {
        destination?.hasRoute<PracticeHubRoute>() == true ||
            destination?.hasRoute<PersonalSpeakingRoute>() == true ||
            destination?.hasRoute<ListeningRoute>() == true ||
            destination?.hasRoute<ReadingRoute>() == true ||
            destination?.hasRoute<AiCoachRoute>() == true ||
            destination?.hasRoute<VocabularyRoute>() == true ||
            destination?.hasRoute<TerminalDrillRoute>() == true -> MainTab.PRACTICE
        destination?.hasRoute<ProgressRoute>() == true -> MainTab.PROGRESS
        destination?.hasRoute<ProfileRoute>() == true -> MainTab.PROFILE
        else -> MainTab.HOME
    }

    if (!data.ready) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "🐬 BB Dolphin\nĐang chuẩn bị bài học…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        return
    }

    LaunchedEffect(data.error) {
        data.error?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                DolphinBottomBar(
                    current = currentTab,
                    translate = vm::t,
                    onSelect = { tab ->
                        val targetRoute: Any = when (tab) {
                            MainTab.HOME -> HomeRoute
                            MainTab.PRACTICE -> PracticeHubRoute
                            MainTab.PROGRESS -> ProgressRoute
                            MainTab.PROFILE -> ProfileRoute
                        }
                        navController.navigate(targetRoute) {
                            popUpTo(HomeRoute) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<HomeRoute> {
                HomeRoadmapScreen(
                    chapters = data.chapters,
                    selectedChapterIndex = selectedChapter,
                    completedSlugs = completedTopics,
                    streakDays = report.currentStreak,
                    translate = vm::t,
                    onSelectChapter = vm.progressStore::setSelectedChapter,
                    onOpenTopic = { slug ->
                        val topic = data.chapters.flatMap { it.topics }.firstOrNull { it.slug == slug }
                        if (topic != null && topic.entries.isNotEmpty()) {
                            navController.navigate(GuidedLessonRoute(slug))
                        } else {
                            scope.launch { snackbarHostState.showSnackbar(vm.t("Chưa có bài luyện")) }
                        }
                    },
                    onOpenPractice = { navController.navigate(PracticeHubRoute) },
                    onOpenPersonalSpeaking = { navController.navigate(PersonalSpeakingRoute) },
                    onOpenPilot = { navController.navigate(PilotLessonRoute) }
                )
            }

            composable<PracticeHubRoute> {
                PracticeHubScreen(
                    translate = vm::t,
                    dueVocabCount = dueVocabCount,
                    weakPromptCount = report.weakPrompts.size,
                    onOpenPersonalSpeaking = { navController.navigate(PersonalSpeakingRoute) },
                    onOpenListening = { navController.navigate(ListeningRoute) },
                    onOpenReading = { navController.navigate(ReadingRoute) },
                    onOpenAiCoach = { tab -> navController.navigate(AiCoachRoute(initialTab = tab)) },
                    onOpenVocabulary = { navController.navigate(VocabularyRoute) },
                    onOpenTerminalDrill = { weakOnly -> navController.navigate(TerminalDrillRoute(weakOnly = weakOnly)) }
                )
            }

            composable<PersonalSpeakingRoute> {
                val selectedBookId = data.selectedBookId
                val completedDays by vm.repository.observeCompletedDays(selectedBookId)
                    .collectAsStateWithLifecycle(initialValue = emptySet())

                PersonalSpeakingScreen(
                    studyLanguage = settings.studyLanguage,
                    books = data.books,
                    selectedBookId = selectedBookId,
                    selectedDay = data.selectedDay,
                    completedStudyDays = completedDays,
                    importState = importState,
                    translate = vm::t,
                    onBack = { navController.popBackStack() },
                    onSelectBook = vm::selectBook,
                    onSelectStudyLanguage = vm::selectStudyLanguage,
                    onOpenStudyDay = { bookId, day ->
                        vm.selectDay(bookId, day)
                        navController.navigate(StudyGameRoute(bookId, day))
                    },
                    onImportDocument = vm::startDocumentImport,
                    onPasteBook = vm::addPastedBook
                )
            }

            composable<ListeningRoute> {
                ListeningScreen(
                    stories = data.listeningStories,
                    completedStories = completedListening,
                    dailyGoalMinutes = settings.dailyMinutes,
                    audioCoach = vm.audioCoach,
                    progressStore = vm.progressStore,
                    settingsStore = vm.settingsStore,
                    reportStore = vm.reportStore,
                    translate = vm::t,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ReadingRoute> {
                ReadingScreen(
                    entries = data.readingEntries,
                    voiceName = settings.voiceFor(settings.studyLanguage),
                    audioCoach = vm.audioCoach,
                    onSaveWord = { word, meaning, example ->
                        vm.vocabularyStore.addOrUpdateWord(word, meaning, example, "Reading")
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ProgressRoute> {
                ProgressScreen(
                    report = report,
                    listeningStories = data.listeningStories,
                    cambridgeCompletedCount = completedTopics.size,
                    listeningCompletedCount = completedListening.size,
                    dueVocabCount = dueVocabCount,
                    translate = vm::t,
                    onOpenGrammarPolisher = { navController.navigate(AiCoachRoute(initialTab = 1)) },
                    onOpenWeakDrill = { navController.navigate(TerminalDrillRoute(weakOnly = true)) },
                    onOpenVocabulary = { navController.navigate(VocabularyRoute) }
                )
            }

            composable<ProfileRoute> {
                ProfileScreen(
                    settings = settings,
                    availableVoices = voices,
                    audioCoach = vm.audioCoach,
                    translate = vm::t,
                    onDisplayLanguageChange = vm.settingsStore::setDisplayLanguage,
                    onStudyLanguageChange = vm.settingsStore::setStudyLanguage,
                    onDailyMinutesChange = vm.settingsStore::setDailyMinutes,
                    onVoiceSelected = vm.settingsStore::setVoice,
                    onSaveSemanticConfig = vm.settingsStore::setSemanticConfig
                )
            }

            composable<GuidedLessonRoute> { entry ->
                val route = entry.toRoute<GuidedLessonRoute>()
                val topic = data.chapters.flatMap { it.topics }.firstOrNull { it.slug == route.slug }
                if (topic != null) {
                    GuidedLessonScreen(
                        topic = topic,
                        voiceName = settings.voiceFor(vn.bbdolphin.offline.domain.StudyLanguage.EN),
                        initialSpeed = SpeedOption.fromId(settings.speedId),
                        audioCoach = vm.audioCoach,
                        progressStore = vm.progressStore,
                        reportStore = vm.reportStore,
                        onSpeedChanged = { vm.settingsStore.setSpeedId(it.id) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<PilotLessonRoute> {
                val pilot = data.pilotLesson
                if (pilot != null) {
                    PilotLessonScreen(
                        lesson = pilot,
                        voiceName = settings.voiceFor(vn.bbdolphin.offline.domain.StudyLanguage.EN),
                        initialSpeed = SpeedOption.fromId(settings.speedId),
                        audioCoach = vm.audioCoach,
                        progressStore = vm.progressStore,
                        reportStore = vm.reportStore,
                        onSpeedChanged = { vm.settingsStore.setSpeedId(it.id) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<StudyGameRoute> { entry ->
                val route = entry.toRoute<StudyGameRoute>()
                StudyGameScreen(
                    bookId = route.bookId,
                    day = route.day,
                    settings = settings,
                    repository = vm.repository,
                    assets = vm.assets,
                    audioCoach = vm.audioCoach,
                    reportStore = vm.reportStore,
                    onSpeedChanged = { vm.settingsStore.setSpeedId(it.id) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<AiCoachRoute> { entry ->
                val route = entry.toRoute<AiCoachRoute>()
                AiCoachScreen(
                    initialTab = route.initialTab,
                    voiceName = settings.voiceFor(StudyLanguage.EN),
                    audioCoach = vm.audioCoach,
                    reportStore = vm.reportStore,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<VocabularyRoute> {
                VocabularyScreen(
                    voiceName = settings.voiceFor(StudyLanguage.EN),
                    assets = vm.assets,
                    audioCoach = vm.audioCoach,
                    vocabularyStore = vm.vocabularyStore,
                    reportStore = vm.reportStore,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<TerminalDrillRoute> { entry ->
                val route = entry.toRoute<TerminalDrillRoute>()
                TerminalDrillScreen(
                    initialWeakOnly = route.weakOnly,
                    chapters = data.chapters,
                    vocabCards = vocabCards,
                    report = report,
                    voiceName = settings.voiceFor(StudyLanguage.EN),
                    audioCoach = vm.audioCoach,
                    reportStore = vm.reportStore,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
