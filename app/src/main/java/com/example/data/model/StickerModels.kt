package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.R

enum class ThemeMode(val label: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("System Default")
}

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    SPANISH("es", "Spanish", "Español"),
    PORTUGUESE("pt", "Portuguese", "Português"),
    FRENCH("fr", "French", "Français"),
    ARABIC("ar", "Arabic", "العربية")
}

enum class StickerCategory(val label: String, val emoji: String, val accentHex: Long) {
    LOVE("Love", "❤️", 0xFFFF3D81),
    ROMANTIC("Romantic", "💕", 0xFFE91E63),
    FUNNY("Funny", "😂", 0xFFFFB300),
    ATTITUDE("Attitude", "😎", 0xFF7C4DFF),
    SAD("Sad", "😢", 0xFF42A5F5),
    HAPPY("Happy", "😊", 0xFF26C6DA),
    FRIENDS("Friends", "🤝", 0xFF66BB6A),
    ANIMALS("Animals", "🐱", 0xFFFF7043),
    MEMES("Memes", "🤣", 0xFFAB47BC),
    REACTIONS("Reactions", "😲", 0xFFEC407A),
    FESTIVAL("Festival", "🎉", 0xFFFFA726),
    PERSONAL("Personal", "✨", 0xFF29B6F6);

    val accentColor: Color get() = Color(accentHex)

    companion object {
        fun fromLabel(label: String): StickerCategory =
            entries.firstOrNull { it.name.equals(label, true) || it.label.equals(label, true) }
                ?: PERSONAL
    }
}

enum class AiStickerStyle(
    val label: String,
    val emoji: String,
    val promptSuffix: String,
    val defaultCategory: StickerCategory
) {
    CARTOON(
        "Cartoon", "🎨",
        "vibrant glossy cartoon sticker style, expressive bold outlines, crisp vector-like shading, clean white die-cut sticker border",
        StickerCategory.FUNNY
    ),
    STYLE_3D(
        "3D", "🧸",
        "cute polished 3D clay-gloss render sticker style, soft studio rim lighting, smooth tactile textures, clean white die-cut sticker border",
        StickerCategory.HAPPY
    ),
    ANIME(
        "Anime", "⚡",
        "high-quality modern anime sticker illustration, expressive sparkling eyes, cel-shaded vibrant colors, clean white die-cut sticker border",
        StickerCategory.REACTIONS
    ),
    CHIBI(
        "Chibi", "🥰",
        "adorable super-deformed chibi sticker art style, oversized expressive head, cute proportions, pastel-vibrant colors, clean white die-cut sticker border",
        StickerCategory.LOVE
    ),
    MEME(
        "Meme", "🤪",
        "hilarious viral internet meme reaction sticker style, exaggerated dramatic expression, punchy contrast, bold comic feel, clean white die-cut sticker border",
        StickerCategory.MEMES
    ),
    REACTION(
        "Reaction", "😲",
        "expressive chat reaction sticker style, crystal-clear emotion at small size, dynamic pose, glossy clean white die-cut sticker border",
        StickerCategory.REACTIONS
    ),
    ROMANTIC(
        "Romantic", "💖",
        "sweet romantic sticker illustration with tiny floating hearts and warm soft glow, charming expressive pose, clean white die-cut sticker border",
        StickerCategory.ROMANTIC
    ),
    FUNNY_EXPR(
        "Funny Face", "😜",
        "playful exaggerated funny facial expression sticker, goofy energetic charm, bright colors, clean white die-cut sticker border",
        StickerCategory.FUNNY
    )
}

enum class CropShape(val label: String) {
    ORIGINAL("Free"),
    SQUARE("1:1"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    HEART("Heart"),
    STAR("Star")
}

enum class StickerFont(val label: String, val fontResId: Int) {
    OUTFIT("Outfit", R.font.outfit),
    JAKARTA("Jakarta", R.font.plus_jakarta_sans),
    PACIFICO("Pacifico", R.font.pacifico),
    BANGERS("Bangers", R.font.bangers),
    PLAYFAIR("Playfair", R.font.playfair_display),
    MARKER("Marker", R.font.permanent_marker),
    BEBAS("Bebas", R.font.bebas_neue)
}

data class TextGradientPreset(
    val id: String,
    val label: String,
    val startColor: Long?,
    val endColor: Long?
)

val TextGradientPresets = listOf(
    TextGradientPreset("none", "Solid", null, null),
    TextGradientPreset("sunset", "Sunset", 0xFFFF5E62, 0xFFFFC371),
    TextGradientPreset("neon", "Neon", 0xFF00E5FF, 0xFFFF3D81),
    TextGradientPreset("aurora", "Aurora", 0xFF7C4DFF, 0xFF00E5FF),
    TextGradientPreset("berry", "Berry", 0xFFFF3D81, 0xFF9C27B0),
    TextGradientPreset("gold", "Gold", 0xFFFFD54F, 0xFFFF8F00)
)

sealed interface EditorLayer {
    val id: String
    val name: String
    val offsetX: Float // normalized -0.5..0.5 of 512px canvas
    val offsetY: Float
    val scale: Float
    val rotationDeg: Float
    val isVisible: Boolean

    data class TextLayer(
        override val id: String,
        override val name: String,
        val text: String,
        val font: StickerFont = StickerFont.BANGERS,
        val colorArgb: Long = 0xFFFFFFFF,
        val gradientId: String = "none",
        val outlineColorArgb: Long = 0xFF14102A,
        val outlineWidth: Float = 8f,
        val hasShadow: Boolean = true,
        val textSizeSp: Float = 62f,
        override val offsetX: Float = 0f,
        override val offsetY: Float = 0.25f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f,
        override val isVisible: Boolean = true
    ) : EditorLayer

    data class EmojiLayer(
        override val id: String,
        override val name: String,
        val emoji: String,
        override val offsetX: Float = 0f,
        override val offsetY: Float = -0.15f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f,
        override val isVisible: Boolean = true
    ) : EditorLayer
}

data class StrokePoint(val x: Float, val y: Float) // normalized 0..1 on 512 canvas

data class DrawStroke(
    val id: String,
    val points: List<StrokePoint>,
    val colorArgb: Long,
    val strokeWidthPx: Float, // relative to 512px canvas
    val isEraser: Boolean = false
)

data class EditorSnapshot(
    val baseRotationDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val baseScale: Float = 1f,
    val baseOffsetX: Float = 0f,
    val baseOffsetY: Float = 0f,
    val cropShape: CropShape = CropShape.ORIGINAL,
    val removeBgEnabled: Boolean = false,
    val bgTolerance: Float = 0.24f,
    val whiteBorderWidth: Float = 12f,
    val layers: List<EditorLayer> = emptyList(),
    val strokes: List<DrawStroke> = emptyList()
)

data class StorageStats(
    val stickerCount: Int = 0,
    val packCount: Int = 0,
    val stickersBytes: Long = 0L,
    val trayIconsBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val orphanFilesCount: Int = 0
) {
    val totalBytes: Long get() = stickersBytes + trayIconsBytes + cacheBytes
}

data class StickerValidationResult(
    val isValid: Boolean,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val issues: List<String>
)

data class PackValidationResult(
    val isValidForWhatsApp: Boolean,
    val stickerCount: Int,
    val hasValidTrayIcon: Boolean,
    val invalidStickersCount: Int,
    val messages: List<String>
)
