package vn.bbdolphin.offline.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vn.bbdolphin.offline.domain.StudyLanguage
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class SemanticGradeResult(
    val score: Int,
    val passed: Boolean,
    val feedback: String,
    val offlineFallback: Boolean
)

object SemanticGradingClient {
    suspend fun grade(
        endpointInput: String,
        token: String,
        expected: String,
        spoken: String,
        language: StudyLanguage
    ): SemanticGradeResult = withContext(Dispatchers.IO) {
        val url = buildUrl(endpointInput)
            ?: return@withContext SemanticGradeResult(0, false, "Địa chỉ chấm AI chưa hợp lệ (cần HTTPS).", true)

        var conn: HttpURLConnection? = null
        try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 10000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                if (token.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${token.trim()}")
                }
            }
            val payload = JSONObject().apply {
                put("expected", expected)
                put("spoken", spoken)
                put("language", language.tag)
                put("mode", "meaning")
            }.toString().toByteArray(Charsets.UTF_8)

            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                return@withContext SemanticGradeResult(0, false, "Dịch vụ chấm AI tạm lỗi ($code). Dùng chấm offline.", true)
            }
            val json = JSONObject(body)
            val score = json.optInt("score", 0).coerceIn(0, 100)
            val passed = json.optBoolean("passed", score >= 70)
            val feedback = json.optString("feedback", "")
            SemanticGradeResult(score, passed, feedback, false)
        } catch (_: IOException) {
            SemanticGradeResult(0, false, "Không kết nối được dịch vụ AI. Đang chuyển sang chấm offline.", true)
        } catch (_: Exception) {
            SemanticGradeResult(0, false, "Phản hồi AI không hợp lệ. Đang dùng chấm offline.", true)
        } finally {
            conn?.disconnect()
        }
    }

    private fun buildUrl(raw: String): URL? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val full = if (trimmed.endsWith("/api/speech-grade")) trimmed else "$trimmed/api/speech-grade"
        return runCatching {
            val url = URL(full)
            if (url.protocol.equals("https", ignoreCase = true) && !url.host.isNullOrBlank()) url else null
        }.getOrNull()
    }
}
