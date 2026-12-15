package vn.bbdolphin.offline.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object PracticeHubRoute

@Serializable
data object PersonalSpeakingRoute

@Serializable
data object ListeningRoute

@Serializable
data object ReadingRoute

@Serializable
data object ProgressRoute

@Serializable
data object ProfileRoute

@Serializable
data class StudyGameRoute(val bookId: Long, val day: Int)

@Serializable
data class GuidedLessonRoute(val slug: String)

@Serializable
data object PilotLessonRoute

@Serializable
data class AiCoachRoute(val initialTab: Int = 0)

@Serializable
data object VocabularyRoute

@Serializable
data class TerminalDrillRoute(val weakOnly: Boolean = false)
