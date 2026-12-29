package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.AiStickerStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig

/**
 * Genuine Firebase AI Logic image generation repository powered by Gemini Nano Banana 2.1.
 * No fake/mock outputs or procedural fallback drawings are ever returned.
 */
class GeminiStickerRepository {

    private val imageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    suspend fun generateSticker(
        prompt: String,
        style: AiStickerStyle,
        referencePhoto: Bitmap?,
        preserveIdentity: Boolean
    ): Bitmap? {
        val composedPrompt = buildString {
            append("Create a single centered WhatsApp die-cut sticker artwork on a clean solid plain pure white background with generous padding around the subject so it can be easily cut out. ")
            append("Style: ")
            append(style.promptSuffix)
            append(". ")
            if (referencePhoto != null && preserveIdentity) {
                append("IMPORTANT: Closely preserve the exact facial features, hairstyle, skin tone, glasses, expression vibe, and recognizable identity of the person in the attached reference photo, transforming them naturally into this sticker style. ")
            } else if (referencePhoto != null) {
                append("Use the attached reference photo as creative inspiration for the subject. ")
            }
            val cleanedPrompt = prompt.trim()
            if (cleanedPrompt.isNotEmpty()) {
                append("User request: ")
                append(cleanedPrompt)
                append(". ")
            }
            append("Do not include watermarks, clutter, frames, or noisy backgrounds. High contrast, expressive, crisp sticker silhouette suitable for 512x512 WhatsApp chat stickers.")
        }

        val response = if (referencePhoto != null) {
            imageModel.generateContent(
                content {
                    image(referencePhoto)
                    text(composedPrompt)
                }
            )
        } else {
            imageModel.generateContent(composedPrompt)
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
    }
}
