package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.model.AiStickerStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed class GeminiApiException(message: String, val code: Int? = null) : Exception(message) {
    class MissingApiKeyException :
        GeminiApiException("Gemini API key is not configured. Add your key in Settings → Gemini API Configuration.")

    class InvalidApiKeyException(detail: String) :
        GeminiApiException("Invalid or unauthorized Gemini API key: $detail", 401)

    class RateLimitException(detail: String) :
        GeminiApiException("Rate limit or quota exceeded (HTTP 429): $detail", 429)

    class NetworkException(detail: String) :
        GeminiApiException("Network error connecting to Gemini API: $detail")

    class ServerException(code: Int, detail: String) :
        GeminiApiException("Gemini API error (HTTP $code): $detail", code)
}

data class GeminiModelOption(
    val id: String,
    val label: String,
    val description: String
)

val SupportedGeminiImageModels = listOf(
    GeminiModelOption(
        id = "gemini-2.5-flash-image",
        label = "Gemini 2.5 Flash Image",
        description = "Fast, high-quality native image generation & editing"
    ),
    GeminiModelOption(
        id = "gemini-3.1-flash-image-preview",
        label = "Gemini 3.1 Flash Image (Preview)",
        description = "Next-gen fast sticker synthesis"
    ),
    GeminiModelOption(
        id = "gemini-3-pro-image-preview",
        label = "Gemini 3 Pro Image (Preview)",
        description = "Studio-grade detailed image generation"
    )
)

/**
 * Direct Google Gemini REST API client (generativelanguage.googleapis.com).
 * Zero Firebase AI / Vertex AI dependencies.
 * Never hardcodes production API keys — reads user-configured key or BuildConfig.GEMINI_API_KEY.
 */
class GeminiStickerRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateSticker(
        apiKey: String,
        modelId: String,
        prompt: String,
        style: AiStickerStyle,
        referencePhoto: Bitmap?,
        preserveIdentity: Boolean
    ): Bitmap = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty() || cleanedKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)) {
            throw GeminiApiException.MissingApiKeyException()
        }

        val effectiveModel = modelId.trim().ifEmpty { SupportedGeminiImageModels.first().id }
        val composedPrompt = buildString {
            append("Create a single centered WhatsApp die-cut sticker illustration on a clean solid pure white background with generous padding so it cuts out cleanly. ")
            append("Style: ").append(style.promptSuffix).append(". ")
            if (referencePhoto != null && preserveIdentity) {
                append("IMPORTANT: Closely preserve the exact facial features, hairstyle, skin tone, glasses, and recognizable identity of the person in the attached reference photo while transforming them into this sticker style. ")
            } else if (referencePhoto != null) {
                append("Use the attached reference photo as visual inspiration for the subject. ")
            }
            val cleanedPrompt = prompt.trim()
            if (cleanedPrompt.isNotEmpty()) {
                append("User request: ").append(cleanedPrompt).append(". ")
            }
            append("No watermarks, no frames, no noisy background. Crisp expressive silhouette suitable for a 512x512 WhatsApp sticker.")
        }

        val partsArray = JSONArray().apply {
            if (referencePhoto != null) {
                val base64Img = encodeBitmapToJpegBase64(referencePhoto)
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", base64Img)
                    )
                )
            }
            put(JSONObject().put("text", composedPrompt))
        }

        val bodyJson = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", partsArray)))
            .put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("IMAGE").put("TEXT"))
            )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$effectiveModel:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", cleanedKey)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        val response = try {
            client.newCall(request).execute()
        } catch (e: UnknownHostException) {
            throw GeminiApiException.NetworkException("No internet connection or DNS lookup failed.")
        } catch (e: SocketTimeoutException) {
            throw GeminiApiException.NetworkException("Request timed out. Please retry.")
        } catch (e: IOException) {
            throw GeminiApiException.NetworkException(e.localizedMessage ?: "Connection failed.")
        }

        response.use { res ->
            val rawBody = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val errMsg = parseErrorMessage(rawBody).ifBlank { res.message }
                when (res.code) {
                    400 -> {
                        if (errMsg.contains("API key", ignoreCase = true) ||
                            errMsg.contains("API_KEY_INVALID", ignoreCase = true)
                        ) {
                            throw GeminiApiException.InvalidApiKeyException(errMsg)
                        }
                        throw GeminiApiException.ServerException(400, errMsg)
                    }
                    401, 403 -> throw GeminiApiException.InvalidApiKeyException(errMsg)
                    429 -> throw GeminiApiException.RateLimitException(errMsg)
                    else -> throw GeminiApiException.ServerException(res.code, errMsg)
                }
            }

            val root = JSONObject(rawBody)
            val candidates = root.optJSONArray("candidates")
                ?: throw GeminiApiException.ServerException(res.code, "No candidates returned by Gemini API.")

            for (cIdx in 0 until candidates.length()) {
                val parts = candidates.optJSONObject(cIdx)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts") ?: continue
                for (pIdx in 0 until parts.length()) {
                    val part = parts.optJSONObject(pIdx) ?: continue
                    val inlineObj = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                    val b64 = inlineObj?.optString("data").orEmpty()
                    if (b64.isNotBlank()) {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (decoded != null) return@withContext decoded
                    }
                }
            }

            val feedback = root.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            if (feedback.isNotBlank()) {
                throw GeminiApiException.ServerException(res.code, "Generation blocked: $feedback")
            }
            throw GeminiApiException.ServerException(
                res.code,
                "Model responded without an image. Ensure \"$effectiveModel\" supports image generation."
            )
        }
    }

    /**
     * Tests connectivity & validity of the configured Gemini API key directly against /v1beta/models.
     */
    suspend fun testConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext Result.failure(GeminiApiException.MissingApiKeyException())
        }
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models")
            .addHeader("x-goog-api-key", cleanedKey)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val msg = parseErrorMessage(raw).ifBlank { "HTTP ${res.code}" }
                    return@withContext Result.failure(Exception(msg))
                }
                val models = JSONObject(raw).optJSONArray("models")
                val count = models?.length() ?: 0
                Result.success("Connected! Gemini API key valid ($count models accessible).")
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Connection failed"))
        }
    }

    private fun parseErrorMessage(rawJson: String): String {
        return try {
            JSONObject(rawJson).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            rawJson.take(220)
        }
    }

    private fun encodeBitmapToJpegBase64(src: Bitmap): String {
        val maxSide = 768
        val scaled = if (maxOf(src.width, src.height) > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(src.width, src.height).toFloat()
            Bitmap.createScaledBitmap(
                src,
                (src.width * ratio).toInt().coerceAtLeast(1),
                (src.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else src

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        if (scaled !== src) scaled.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
