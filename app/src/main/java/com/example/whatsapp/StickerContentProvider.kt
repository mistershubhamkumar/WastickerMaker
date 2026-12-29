package com.example.whatsapp

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.BuildConfig
import com.example.data.db.StickerDatabase
import com.example.data.db.StickerPackEntity
import java.io.File
import java.io.FileNotFoundException

/**
 * Official WhatsApp Android Sticker API ContentProvider.
 * Serves sticker pack metadata, sticker lists, and binary WebP/PNG assets directly
 * from the app's local Room database and app-private storage.
 */
class StickerContentProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "${BuildConfig.APPLICATION_ID}.stickercontentprovider"

        // Required WhatsApp metadata cursor columns
        const val STICKER_PACK_IDENTIFIER_IN_QUERY = "sticker_pack_identifier"
        const val STICKER_PACK_NAME_IN_QUERY = "sticker_pack_name"
        const val STICKER_PACK_PUBLISHER_IN_QUERY = "sticker_pack_publisher"
        const val STICKER_PACK_ICON_IN_QUERY = "sticker_pack_icon"
        const val ANDROID_APP_DOWNLOAD_LINK_IN_QUERY = "android_play_store_link"
        const val IOS_APP_DOWNLOAD_LINK_IN_QUERY = "ios_app_download_link"
        const val PUBLISHER_EMAIL = "sticker_pack_publisher_email"
        const val PUBLISHER_WEBSITE = "sticker_pack_publisher_website"
        const val PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website"
        const val LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website"
        const val IMAGE_DATA_VERSION = "image_data_version"
        const val AVOID_CACHE = "avoid_cache"
        const val ANIMATED_STICKER_PACK = "animated_sticker_pack"

        // Required WhatsApp stickers cursor columns
        const val STICKER_FILE_NAME_IN_QUERY = "sticker_file_name"
        const val STICKER_FILE_EMOJI_IN_QUERY = "sticker_emoji"

        private const val METADATA_CODE = 1
        private const val METADATA_CODE_FOR_SINGLE_PACK = 2
        private const val STICKERS_CODE = 3
        private const val STICKERS_ASSET_CODE = 4

        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "metadata", METADATA_CODE)
            addURI(AUTHORITY, "metadata/*", METADATA_CODE_FOR_SINGLE_PACK)
            addURI(AUTHORITY, "stickers/*", STICKERS_CODE)
            addURI(AUTHORITY, "stickers_asset/*/*", STICKERS_ASSET_CODE)
        }
    }

    private val database: StickerDatabase?
        get() = context?.let { StickerDatabase.getInstance(it) }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val db = database ?: return null
        val dao = db.stickerDao()

        return when (MATCHER.match(uri)) {
            METADATA_CODE -> {
                val packs = dao.getAllPacksBlocking()
                buildMetadataCursor(uri, packs)
            }
            METADATA_CODE_FOR_SINGLE_PACK -> {
                val identifier = uri.lastPathSegment ?: return null
                val pack = dao.getPackByIdBlocking(identifier) ?: return null
                buildMetadataCursor(uri, listOf(pack))
            }
            STICKERS_CODE -> {
                val identifier = uri.lastPathSegment ?: return null
                val stickers = dao.getOrderedStickersForPackBlocking(identifier)
                val cursor = MatrixCursor(
                    arrayOf(STICKER_FILE_NAME_IN_QUERY, STICKER_FILE_EMOJI_IN_QUERY)
                )
                stickers.forEach { sticker ->
                    val fileName = File(sticker.webpPath).name
                    cursor.addRow(arrayOf(fileName, sticker.emoji.ifBlank { "😊" }))
                }
                cursor.setNotificationUri(context?.contentResolver, uri)
                cursor
            }
            else -> null
        }
    }

    private fun buildMetadataCursor(uri: Uri, packs: List<StickerPackEntity>): Cursor {
        val cursor = MatrixCursor(
            arrayOf(
                STICKER_PACK_IDENTIFIER_IN_QUERY,
                STICKER_PACK_NAME_IN_QUERY,
                STICKER_PACK_PUBLISHER_IN_QUERY,
                STICKER_PACK_ICON_IN_QUERY,
                ANDROID_APP_DOWNLOAD_LINK_IN_QUERY,
                IOS_APP_DOWNLOAD_LINK_IN_QUERY,
                PUBLISHER_EMAIL,
                PUBLISHER_WEBSITE,
                PRIVACY_POLICY_WEBSITE,
                LICENSE_AGREEMENT_WEBSITE,
                IMAGE_DATA_VERSION,
                AVOID_CACHE,
                ANIMATED_STICKER_PACK
            )
        )
        packs.forEach { pack ->
            val trayFileName = pack.trayIconPath?.let { File(it).name } ?: "tray_default.png"
            cursor.newRow()
                .add(pack.id)
                .add(pack.name)
                .add(pack.publisher.ifBlank { "Sticker Studio AI" })
                .add(trayFileName)
                .add("")
                .add("")
                .add("")
                .add("")
                .add("")
                .add("")
                .add(pack.imageDataVersion.toString())
                .add(1) // avoid_cache = 1 so edits/reorders reflect promptly in WhatsApp
                .add(if (pack.isAnimated) 1 else 0)
        }
        cursor.setNotificationUri(context?.contentResolver, uri)
        return cursor
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? {
        if (MATCHER.match(uri) != STICKERS_ASSET_CODE) {
            throw FileNotFoundException("Unsupported URI: $uri")
        }
        val segments = uri.pathSegments
        if (segments.size < 3) throw FileNotFoundException("Invalid sticker asset path")
        val identifier = segments[segments.size - 2]
        val fileName = segments[segments.size - 1]
        // Guard against path traversal
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw FileNotFoundException("Invalid filename")
        }

        val ctx = context ?: throw FileNotFoundException("Context unavailable")
        val db = database ?: throw FileNotFoundException("Database unavailable")
        val pack = db.stickerDao().getPackByIdBlocking(identifier)
            ?: throw FileNotFoundException("Sticker pack not found: $identifier")

        val resolvedFile: File? = when {
            fileName == pack.trayIconPath?.let { File(it).name } -> File(pack.trayIconPath)
            fileName == "tray_default.png" -> {
                val first = db.stickerDao().getOrderedStickersForPackBlocking(identifier).firstOrNull()
                first?.let { File(it.webpPath) }
            }
            else -> {
                val sticker = db.stickerDao().getOrderedStickersForPackBlocking(identifier)
                    .firstOrNull { File(it.webpPath).name == fileName }
                sticker?.let { File(it.webpPath) }
            }
        }

        if (resolvedFile == null || !resolvedFile.exists()) {
            throw FileNotFoundException("Asset missing: $fileName")
        }
        val pfd = ParcelFileDescriptor.open(resolvedFile, ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    override fun getType(uri: Uri): String? {
        return when (MATCHER.match(uri)) {
            METADATA_CODE -> "vnd.android.cursor.dir/vnd.$AUTHORITY.metadata"
            METADATA_CODE_FOR_SINGLE_PACK -> "vnd.android.cursor.item/vnd.$AUTHORITY.metadata"
            STICKERS_CODE -> "vnd.android.cursor.dir/vnd.$AUTHORITY.stickers"
            STICKERS_ASSET_CODE -> {
                val name = uri.lastPathSegment.orEmpty().lowercase()
                if (name.endsWith(".png")) "image/png" else "image/webp"
            }
            else -> null
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
