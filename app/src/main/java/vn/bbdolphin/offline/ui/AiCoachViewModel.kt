package vn.bbdolphin.offline.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class TutorScenario(val titleVi: String, val starterEn: String, val instruction: String) {
    DAILY(
        titleVi = "Giao tiếp hàng ngày",
        starterEn = "Hi! I'm Dolphin, your English coach. How is your day going so far?",
        instruction = "Friendly daily English conversation partner for a Vietnamese learner."
    ),
    TRAVEL(
        titleVi = "Du lịch & Khách sạn",
        starterEn = "Welcome to Ocean View Hotel! Do you have a reservation, or would you like to book a room?",
        instruction = "Hotel receptionist & travel assistant helping the learner practice travel English."
    ),
    INTERVIEW(
        titleVi = "Phỏng vấn",
        starterEn = "Thanks for coming today! Could you briefly introduce yourself and tell me about your strengths?",
        instruction = "Supportive interviewer practicing clear, polite job interview answers."
    ),
    CAMBRIDGE(
        titleVi = "Cambridge A1–A2",
        starterEn = "Hello! Let's practice beginner English. What is your name and where are you from?",
        instruction = "Patient Cambridge A1-A2 tutor using short, clear sentences and simple vocabulary."
    ),
    FREE(
        titleVi = "Tự do",
        starterEn = "Let's talk about anything you enjoy! What topic would you like to practice today?",
        instruction = "Encouraging open-ended English tutor adapting to whatever topic the learner brings up."
    )
}

data class ChatTurn(
    val id: Long,
    val isUser: Boolean,
    val englishText: String,
    val coachNoteVi: String = ""
)

sealed interface TutorStatus {
    data object Idle : TutorStatus
    data object Loading : TutorStatus
    data class Streaming(val text: String) : TutorStatus
    data class Error(val message: String) : TutorStatus
}

data class GrammarErrorItem(
    val wrong: String,
    val fix: String,
    val explanationVi: String
)

data class ExpressionSuggestionItem(
    val original: String,
    val natural: String,
    val explanationVi: String
)

data class GrammarPolishResult(
    val originalInput: String,
    val correctedText: String,
    val score: Int,
    val grammarErrors: List<GrammarErrorItem>,
    val expressionSuggestions: List<ExpressionSuggestionItem>,
    val overallTipVi: String
)

sealed interface PolisherUiState {
    data object Idle : PolisherUiState
    data object Loading : PolisherUiState
    data class Success(val result: GrammarPolishResult) : PolisherUiState
    data class Error(val message: String) : PolisherUiState
}

class AiCoachViewModel : ViewModel() {

    private val _scenario = MutableStateFlow(TutorScenario.DAILY)
    val scenario: StateFlow<TutorScenario> = _scenario.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            ChatTurn(
                id = 1L,
                isUser = false,
                englishText = TutorScenario.DAILY.starterEn,
                coachNoteVi = "Mẹo: Trả lời ngắn 1–2 câu bằng tiếng Anh rồi bấm Gửi hoặc nói qua micro."
            )
        )
    )
    val messages: StateFlow<List<ChatTurn>> = _messages.asStateFlow()

    private val _tutorStatus = MutableStateFlow<TutorStatus>(TutorStatus.Idle)
    val tutorStatus: StateFlow<TutorStatus> = _tutorStatus.asStateFlow()

    private val _polisherState = MutableStateFlow<PolisherUiState>(PolisherUiState.Idle)
    val polisherState: StateFlow<PolisherUiState> = _polisherState.asStateFlow()

    private var nextTurnId = 2L
    private val modelHistory = mutableListOf<Content>(
        content("model") { text(TutorScenario.DAILY.starterEn) }
    )

    private val tutorInstruction: Content = content {
        text(
            "You are BB Dolphin, an encouraging bilingual English speaking tutor for Vietnamese learners. " +
                "Always reply primarily in clear, natural English (2-4 sentences), gently correct any obvious grammar mistake in 1 short Vietnamese note inside parentheses at the end when helpful, and end with one engaging follow-up question."
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        createTutorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val polishSchema = Schema.obj(
        properties = mapOf(
            "correctedText" to Schema.string(description = "Natural, grammatically accurate English version of the user's sentence"),
            "score" to Schema.integer(description = "Overall English accuracy and naturalness score from 0 to 100"),
            "grammarErrors" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "wrong" to Schema.string(description = "Incorrect word or phrase"),
                        "fix" to Schema.string(description = "Corrected word or phrase"),
                        "explanationVi" to Schema.string(description = "Clear, concise explanation in Vietnamese")
                    )
                ),
                description = "Grammar or spelling corrections found in the text"
            ),
            "expressionSuggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "original" to Schema.string(description = "Original phrasing"),
                        "natural" to Schema.string(description = "More natural or idiomatic English phrasing"),
                        "explanationVi" to Schema.string(description = "Why the alternative sounds more natural, in Vietnamese")
                    )
                ),
                description = "Vocabulary and phrasing upgrade suggestions"
            ),
            "overallTipVi" to Schema.string(description = "One supportive takeaway tip in Vietnamese")
        )
    )

    private fun polishConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = polishSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPolishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = polishConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackPolishModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = polishConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun selectScenario(newScenario: TutorScenario) {
        if (_tutorStatus.value is TutorStatus.Loading || _tutorStatus.value is TutorStatus.Streaming) return
        _scenario.value = newScenario
        modelHistory.clear()
        modelHistory.add(content("model") { text(newScenario.starterEn) })
        _messages.value = listOf(
            ChatTurn(
                id = nextTurnId++,
                isUser = false,
                englishText = newScenario.starterEn,
                coachNoteVi = "Chủ đề: ${newScenario.titleVi}"
            )
        )
        _tutorStatus.value = TutorStatus.Idle
    }

    fun sendTutorMessage(rawInput: String, onSessionReply: () -> Unit = {}) {
        val clean = rawInput.trim()
        if (clean.isEmpty()) return
        if (_tutorStatus.value is TutorStatus.Loading || _tutorStatus.value is TutorStatus.Streaming) return

        val userTurn = ChatTurn(id = nextTurnId++, isUser = true, englishText = clean)
        _messages.value = _messages.value + userTurn
        _tutorStatus.value = TutorStatus.Loading

        val promptWithContext = "[Scenario: ${_scenario.value.instruction}] Learner says: $clean"
        val historySnapshot = modelHistory.toList()

        viewModelScope.launch {
            try {
                val replyText = runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
                    _tutorStatus.value = TutorStatus.Loading
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptWithContext).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _tutorStatus.value = TutorStatus.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString().trim()
                }
                if (replyText.isBlank()) {
                    _tutorStatus.value = TutorStatus.Error("Gia sư AI chưa trả về nội dung. Vui lòng thử lại.")
                    return@launch
                }
                modelHistory.add(content("user") { text(promptWithContext) })
                modelHistory.add(content("model") { text(replyText) })
                _messages.value = _messages.value + ChatTurn(
                    id = nextTurnId++,
                    isUser = false,
                    englishText = replyText
                )
                _tutorStatus.value = TutorStatus.Idle
                onSessionReply()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor chat timed out after fallback", e)
                _tutorStatus.value = TutorStatus.Error("Kết nối AI bị quá thời gian. Kiểm tra mạng và thử lại nhé.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor chat failed", e)
                _tutorStatus.value = TutorStatus.Error(
                    e.localizedMessage ?: "Không thể kết nối Gia sư AI lúc này."
                )
            }
        }
    }

    fun polishGrammar(
        rawText: String,
        onRecorded: (GrammarPolishResult) -> Unit
    ) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        if (_polisherState.value is PolisherUiState.Loading) return

        _polisherState.value = PolisherUiState.Loading
        val prompt = """
            Analyze the following English learner text and return structured JSON matching the schema.
            Keep all explanations in natural, easy-to-understand Vietnamese.
            If the sentence is already correct, return grammarErrors as an empty array and suggest 1-2 more natural expressions if helpful.
            Learner text: "$clean"
        """.trimIndent()

        viewModelScope.launch {
            try {
                val jsonString = runWithFallback(primaryPolishModel, fallbackPolishModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString().trim()
                }
                if (jsonString.isBlank()) {
                    _polisherState.value = PolisherUiState.Error("AI không trả về dữ liệu phân tích. Thử lại sau.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val corrected = json.optString("correctedText", clean).ifBlank { clean }
                val score = json.optInt("score", 80).coerceIn(0, 100)
                val tipVi = json.optString("overallTipVi", "")

                val errorsArr = json.optJSONArray("grammarErrors")
                val errors = buildList {
                    if (errorsArr != null) {
                        for (i in 0 until errorsArr.length()) {
                            val obj = errorsArr.optJSONObject(i) ?: continue
                            val wrong = obj.optString("wrong").trim()
                            val fix = obj.optString("fix").trim()
                            val exp = obj.optString("explanationVi").trim()
                            if (wrong.isNotEmpty() || fix.isNotEmpty()) {
                                add(GrammarErrorItem(wrong = wrong, fix = fix, explanationVi = exp))
                            }
                        }
                    }
                }

                val suggArr = json.optJSONArray("expressionSuggestions")
                val suggestions = buildList {
                    if (suggArr != null) {
                        for (i in 0 until suggArr.length()) {
                            val obj = suggArr.optJSONObject(i) ?: continue
                            val orig = obj.optString("original").trim()
                            val nat = obj.optString("natural").trim()
                            val exp = obj.optString("explanationVi").trim()
                            if (nat.isNotEmpty()) {
                                add(ExpressionSuggestionItem(original = orig, natural = nat, explanationVi = exp))
                            }
                        }
                    }
                }

                val result = GrammarPolishResult(
                    originalInput = clean,
                    correctedText = corrected,
                    score = score,
                    grammarErrors = errors,
                    expressionSuggestions = suggestions,
                    overallTipVi = tipVi
                )
                onRecorded(result)
                _polisherState.value = PolisherUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Grammar polisher timed out after fallback", e)
                _polisherState.value = PolisherUiState.Error("Phân tích ngữ pháp bị quá thời gian. Vui lòng thử lại.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Grammar polisher failed", e)
                _polisherState.value = PolisherUiState.Error(
                    e.localizedMessage ?: "Không thể phân tích ngữ pháp lúc này."
                )
            }
        }
    }
}
