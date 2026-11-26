# BB Dolphin

Native Kotlin and Jetpack Compose Android application for English (plus Japanese, Korean, and Chinese) speaking, listening, reading, and personal document study.

## Architecture & Modules

- **UI & Navigation**: Jetpack Compose with Material 3 (`ui/theme/`, `ui/navigation/`, `ui/screens/`) and Navigation Compose type-safe routes (`MainTab` + modal study flows).
- **Domain Logic (`domain/`)**:
  - `StudySchedule.kt`: 90-day spaced-repetition study schedule inserting weekly, monthly, and quarterly review slots.
  - `DailyStudyGoal.kt`: 5 / 10 / 15-minute daily active study timer and streak tracking.
  - `BookParser.kt`: Multi-language sentence extraction, unit detection, and bilingual line pairing for imported PDF/text materials.
  - `SpeechMatcher.kt`: Contraction expansion, number normalization (`25` ↔ `twenty five`), UK/US spelling tolerance, negation enforcement, and LCS word-level matching.
- **Data & Platform Services (`data/`)**:
  - `RoomDatabase.kt`: Offline Room persistence (`bbdolphin.db`) for personal materials and sentences.
  - `LearnerSettingsStore.kt`, `LearningReportStore.kt`, `CurriculumProgressStore.kt`: DataStore Preferences for learner settings, study streak/attempts, and roadmap progress.
  - `AssetDataSources.kt`: Bundled JSON curriculum (`roadmap.json`, `a1-welcome-card.json`, `lessons.json`, `listening/library.json`, `reading.json`, `interface/`, `dictionaries/`).
  - `AudioCoach.kt`: Bundled WAV playback, offline Android `TextToSpeech`, on-device `SpeechRecognizer` (with microphone WAV capture for self-replay), and `ToneGenerator` sound effects.
  - `ImportService.kt`: Foreground service (`dataSync`) using `PdfRenderer` + ML Kit Text Recognition (`Latin`, `Japanese`, `Korean`, `Chinese`) to extract text and import user PDFs and plain-text documents.
  - `SemanticGradingClient.kt`: Optional HTTPS endpoint semantic grader for learner-configured backends.

## Building & Testing

```bash
gradle assembleDebug
gradle :app:testDebugUnitTest
```
