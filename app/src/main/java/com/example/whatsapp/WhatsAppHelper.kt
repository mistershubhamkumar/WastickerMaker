package com.example.whatsapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.db.StickerPackWithStickers
import com.example.data.model.PackValidationResult
import com.example.editor.StickerBitmapEngine
import java.io.File

object WhatsAppHelper {

    const val ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
    const val EXTRA_STICKER_PACK_ID = "sticker_pack_id"
    const val EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority"
    const val EXTRA_STICKER_PACK_NAME = "sticker_pack_name"

    const val WHATSAPP_PACKAGE = "com.whatsapp"
    const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    const val MIN_STICKERS = 3
    const val MAX_STICKERS = 30

    data class WhatsAppAvailability(
        val hasConsumer: Boolean,
        val hasBusiness: Boolean
    ) {
        val isAnyInstalled: Boolean get() = hasConsumer || hasBusiness
    }

    sealed interface LaunchResult {
        data class Launched(val intent: Intent) : LaunchResult
        data class ValidationError(val message: String) : LaunchResult
        data class NotInstalled(val message: String) : LaunchResult
    }

    fun checkAvailability(context: Context): WhatsAppAvailability {
        val pm = context.packageManager
        return WhatsAppAvailability(
            hasConsumer = isPackageInstalled(pm, WHATSAPP_PACKAGE),
            hasBusiness = isPackageInstalled(pm, WHATSAPP_BUSINESS_PACKAGE)
        )
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * Validates a sticker pack strictly against official WhatsApp Sticker API requirements.
     */
    fun validatePack(packWithStickers: StickerPackWithStickers): PackValidationResult {
        val messages = mutableListOf<String>()
        val count = packWithStickers.stickers.size

        if (count < MIN_STICKERS) {
            messages.add("Needs ${MIN_STICKERS - count} more sticker(s) (minimum $MIN_STICKERS required).")
        } else if (count > MAX_STICKERS) {
            messages.add("Contains $count stickers (maximum $MAX_STICKERS allowed).")
        }

        if (packWithStickers.pack.name.isBlank()) {
            messages.add("Pack name cannot be empty.")
        }

        var invalidCount = 0
        packWithStickers.stickers.forEach { sticker ->
            val v = StickerBitmapEngine.validateStickerFile(File(sticker.webpPath))
            if (!v.isValid) {
                invalidCount++
            }
        }
        if (invalidCount > 0) {
            messages.add("$invalidCount sticker(s) failed 512×512 WebP ≤ 100 KB validation.")
        }

        val trayPath = packWithStickers.pack.trayIconPath
        val trayValid = if (trayPath.isNullOrBlank()) {
            false
        } else {
            val f = File(trayPath)
            f.exists() && f.length() in 1..StickerBitmapEngine.MAX_TRAY_BYTES
        }
        if (!trayValid) {
            messages.add("Missing or oversized tray icon (96×96, ≤ 50 KB).")
        }

        return PackValidationResult(
            isValidForWhatsApp = count in MIN_STICKERS..MAX_STICKERS && invalidCount == 0 && trayValid,
            stickerCount = count,
            hasValidTrayIcon = trayValid,
            invalidStickersCount = invalidCount,
            messages = messages
        )
    }

    /**
     * Builds the official WhatsApp ENABLE_STICKER_PACK intent after checking validation
     * and installed WhatsApp packages.
     */
    fun prepareAddPackIntent(
        context: Context,
        packWithStickers: StickerPackWithStickers,
        targetPackage: String? = null
    ): LaunchResult {
        val validation = validatePack(packWithStickers)
        if (!validation.isValidForWhatsApp) {
            return LaunchResult.ValidationError(
                validation.messages.firstOrNull()
                    ?: "Pack does not meet WhatsApp requirements (3–30 valid 512×512 WebP stickers ≤ 100 KB)."
            )
        }

        val availability = checkAvailability(context)
        if (!availability.isAnyInstalled) {
            return LaunchResult.NotInstalled(
                "WhatsApp is not installed on this device. Install WhatsApp or WhatsApp Business to add sticker packs."
            )
        }

        val chosenPkg = targetPackage ?: when {
            availability.hasConsumer -> WHATSAPP_PACKAGE
            else -> WHATSAPP_BUSINESS_PACKAGE
        }

        val intent = Intent(ACTION_ENABLE_STICKER_PACK).apply {
            putExtra(EXTRA_STICKER_PACK_ID, packWithStickers.pack.id)
            putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
            putExtra(EXTRA_STICKER_PACK_NAME, packWithStickers.pack.name)
            `package` = chosenPkg
        }

        return try {
            val canHandle = intent.resolveActivity(context.packageManager) != null
            if (canHandle) {
                LaunchResult.Launched(intent)
            } else {
                // Retry without explicit package in case chooser handles it
                val genericIntent = Intent(ACTION_ENABLE_STICKER_PACK).apply {
                    putExtra(EXTRA_STICKER_PACK_ID, packWithStickers.pack.id)
                    putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
                    putExtra(EXTRA_STICKER_PACK_NAME, packWithStickers.pack.name)
                }
                if (genericIntent.resolveActivity(context.packageManager) != null) {
                    LaunchResult.Launched(genericIntent)
                } else {
                    LaunchResult.NotInstalled(
                        "Installed WhatsApp version does not support custom sticker pack intents."
                    )
                }
            }
        } catch (_: ActivityNotFoundException) {
            LaunchResult.NotInstalled("Unable to launch WhatsApp sticker import.")
        }
    }
}
