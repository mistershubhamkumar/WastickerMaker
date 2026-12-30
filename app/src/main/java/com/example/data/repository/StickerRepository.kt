package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.db.PackStickerCrossRef
import com.example.data.db.StickerDao
import com.example.data.db.StickerEntity
import com.example.data.db.StickerPackEntity
import com.example.data.db.StickerPackWithStickers
import com.example.data.model.StorageStats
import com.example.editor.StickerBitmapEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class StickerRepository(
    private val context: Context,
    private val dao: StickerDao
) {
    private val stickersDir: File = File(context.filesDir, "stickers").apply { mkdirs() }
    private val packsDir: File = File(context.filesDir, "packs").apply { mkdirs() }
    private val exportsDir: File = File(context.filesDir, "exports").apply { mkdirs() }

    val allStickers: Flow<List<StickerEntity>> = dao.observeAllStickers()

    val allPacksWithStickers: Flow<List<StickerPackWithStickers>> = combine(
        dao.observeAllPacks(),
        dao.observeAllStickers(),
        dao.observeAllCrossRefs()
    ) { packs, stickers, refs ->
        val stickerById = stickers.associateBy { it.id }
        val refsByPack = refs.groupBy { it.packId }
        packs.map { pack ->
            val ordered = refsByPack[pack.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { stickerById[it.stickerId] }
            StickerPackWithStickers(pack = pack, stickers = ordered)
        }
    }

    suspend fun saveSticker(
        bitmap: Bitmap,
        name: String,
        category: String,
        emoji: String = "😊",
        isAiGenerated: Boolean = false,
        savePngCopy: Boolean = true,
        targetPackId: String? = null,
        explicitHash: String? = null
    ): StickerEntity = withContext(Dispatchers.IO) {
        val id = "stk_${UUID.randomUUID().toString().take(10)}"
        val webpFile = File(stickersDir, "$id.webp")
        val webpBytes = StickerBitmapEngine.encodeWebpUnderLimit(bitmap)
        val hash = explicitHash?.takeIf { it.isNotBlank() } ?: sha256Hex(webpBytes)
        FileOutputStream(webpFile).use { it.write(webpBytes) }

        val pngPath: String? = if (savePngCopy) {
            val pngFile = File(stickersDir, "$id.png")
            StickerBitmapEngine.savePngFile(bitmap, pngFile)
            pngFile.absolutePath
        } else {
            null
        }

        val entity = StickerEntity(
            id = id,
            name = name.trim().ifEmpty { "Sticker" },
            category = category,
            emoji = emoji.ifBlank { "😊" },
            webpPath = webpFile.absolutePath,
            pngPath = pngPath,
            fileSizeBytes = webpFile.length(),
            width = StickerBitmapEngine.STICKER_SIZE,
            height = StickerBitmapEngine.STICKER_SIZE,
            isAiGenerated = isAiGenerated,
            createdAt = System.currentTimeMillis(),
            contentHash = hash
        )
        dao.insertSticker(entity)

        if (!targetPackId.isNullOrBlank()) {
            addStickerToPack(targetPackId, entity.id)
        }
        entity
    }

    suspend fun findDuplicateInPack(packId: String, contentHash: String): StickerEntity? =
        withContext(Dispatchers.IO) {
            if (contentHash.isBlank()) return@withContext null
            dao.getOrderedStickersForPack(packId).firstOrNull { it.contentHash == contentHash }
        }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun importStickerFromUri(
        uri: Uri,
        name: String,
        category: String,
        emoji: String = "😊"
    ): Result<StickerEntity> = withContext(Dispatchers.IO) {
        val bitmap = StickerBitmapEngine.loadBitmapFromUri(context, uri, 1024)
            ?: return@withContext Result.failure(IllegalArgumentException("Could not decode the selected image."))
        val resized = Bitmap.createScaledBitmap(bitmap, 512, 512, true)
        val saved = saveSticker(resized, name, category, emoji, isAiGenerated = false, savePngCopy = true)
        if (resized !== bitmap) resized.recycle()
        Result.success(saved)
    }

    suspend fun deleteSticker(sticker: StickerEntity) = withContext(Dispatchers.IO) {
        val affectedPackIds = dao.getAllPacksSnapshot().map { it.id }
        File(sticker.webpPath).delete()
        sticker.pngPath?.let { File(it).delete() }
        dao.deleteStickerById(sticker.id)
        affectedPackIds.forEach { packId ->
            dao.bumpPackVersion(packId)
        }
    }

    suspend fun renameSticker(sticker: StickerEntity, newName: String, newCategory: String, newEmoji: String) {
        dao.updateSticker(
            sticker.copy(
                name = newName.trim().ifEmpty { sticker.name },
                category = newCategory,
                emoji = newEmoji.ifBlank { sticker.emoji }
            )
        )
    }

    suspend fun createPack(
        name: String,
        publisher: String,
        category: String
    ): StickerPackEntity = withContext(Dispatchers.IO) {
        val id = "pack_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val pack = StickerPackEntity(
            id = id,
            name = name.trim().ifEmpty { "My Sticker Pack" },
            publisher = publisher.trim().ifEmpty { "WastickMaker" },
            category = category,
            trayIconPath = null,
            imageDataVersion = 1,
            isAnimated = false,
            createdAt = now,
            updatedAt = now
        )
        dao.insertPack(pack)
        pack
    }

    suspend fun renamePack(pack: StickerPackEntity, newName: String, newPublisher: String, newCategory: String) {
        dao.updatePack(
            pack.copy(
                name = newName.trim().ifEmpty { pack.name },
                publisher = newPublisher.trim().ifEmpty { pack.publisher },
                category = newCategory,
                imageDataVersion = pack.imageDataVersion + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePack(pack: StickerPackEntity) = withContext(Dispatchers.IO) {
        pack.trayIconPath?.let { File(it).delete() }
        dao.deletePackById(pack.id)
    }

    suspend fun addStickerToPack(packId: String, stickerId: String): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getCrossRefsForPack(packId)
        if (current.any { it.stickerId == stickerId }) return@withContext true
        if (current.size >= 30) return@withContext false

        val pos = dao.getNextPositionForPack(packId)
        dao.insertCrossRef(PackStickerCrossRef(packId = packId, stickerId = stickerId, position = pos))
        val pack = dao.getPackById(packId)
        // Automatically generate tray icon from first sticker added if none set yet
        if (pack != null && pack.trayIconPath == null) {
            val sticker = dao.getStickerById(stickerId)
            if (sticker != null) {
                setPackTrayIconFromFile(pack, File(sticker.webpPath))
            }
        } else {
            dao.bumpPackVersion(packId)
        }
        true
    }

    suspend fun removeStickerFromPack(packId: String, stickerId: String) = withContext(Dispatchers.IO) {
        dao.removeStickerFromPack(packId, stickerId)
        val remaining = dao.getCrossRefsForPack(packId).sortedBy { it.position }
        dao.replacePackOrder(packId, remaining.map { it.stickerId })
    }

    suspend fun reorderPackStickers(packId: String, orderedStickerIds: List<String>) = withContext(Dispatchers.IO) {
        dao.replacePackOrder(packId, orderedStickerIds)
    }

    suspend fun setPackTrayIconFromFile(pack: StickerPackEntity, sourceFile: File): Boolean = withContext(Dispatchers.IO) {
        val bmp = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return@withContext false
        val trayFile = File(packsDir, "${pack.id}_tray.png")
        StickerBitmapEngine.saveTrayIcon96(bmp, trayFile)
        bmp.recycle()
        dao.updatePack(
            pack.copy(
                trayIconPath = trayFile.absolutePath,
                imageDataVersion = pack.imageDataVersion + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun setPackTrayIconFromUri(pack: StickerPackEntity, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val bmp = StickerBitmapEngine.loadBitmapFromUri(context, uri, 512) ?: return@withContext false
        val trayFile = File(packsDir, "${pack.id}_tray.png")
        StickerBitmapEngine.saveTrayIcon96(bmp, trayFile)
        bmp.recycle()
        dao.updatePack(
            pack.copy(
                trayIconPath = trayFile.absolutePath,
                imageDataVersion = pack.imageDataVersion + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun exportStickerBytesToUri(sourcePath: String, targetUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(sourcePath)
            if (!file.exists()) return@withContext Result.failure(Exception("Sticker file missing"))
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            } ?: return@withContext Result.failure(Exception("Could not open destination file"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportBitmapToUri(bitmap: Bitmap, asWebp: Boolean, targetUri: Uri): Result<Long> = withContext(Dispatchers.IO) {
        try {
            var written = 0L
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                if (asWebp) {
                    val bytes = StickerBitmapEngine.encodeWebpUnderLimit(bitmap)
                    out.write(bytes)
                    written = bytes.size.toLong()
                } else {
                    val exact = if (bitmap.width == 512 && bitmap.height == 512) bitmap else Bitmap.createScaledBitmap(bitmap, 512, 512, true)
                    exact.compress(Bitmap.CompressFormat.PNG, 100, out)
                    written = exact.byteCount.toLong()
                    if (exact !== bitmap) exact.recycle()
                }
            } ?: return@withContext Result.failure(Exception("Could not open destination file"))
            Result.success(written)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exports a single Sticker Pack as a structured ZIP (contents.json + tray.png + stickers).
     */
    suspend fun exportPackZipToUri(packWithStickers: StickerPackWithStickers, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val pack = packWithStickers.pack
                context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                    ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                        val manifest = JSONObject().apply {
                            put("identifier", pack.id)
                            put("name", pack.name)
                            put("publisher", pack.publisher)
                            put("category", pack.category)
                            put("tray_image_file", "tray.png")
                            val arr = JSONArray()
                            packWithStickers.stickers.forEachIndexed { idx, s ->
                                val fileName = "sticker_${idx + 1}.webp"
                                arr.put(
                                    JSONObject().apply {
                                        put("image_file", fileName)
                                        put("emojis", JSONArray().put(s.emoji))
                                        put("name", s.name)
                                    }
                                )
                            }
                            put("stickers", arr)
                        }
                        zos.putNextEntry(ZipEntry("contents.json"))
                        zos.write(manifest.toString(2).toByteArray())
                        zos.closeEntry()

                        pack.trayIconPath?.let { path ->
                            val tray = File(path)
                            if (tray.exists()) {
                                zos.putNextEntry(ZipEntry("tray.png"))
                                FileInputStream(tray).use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }

                        packWithStickers.stickers.forEachIndexed { idx, s ->
                            val file = File(s.webpPath)
                            if (file.exists()) {
                                zos.putNextEntry(ZipEntry("sticker_${idx + 1}.webp"))
                                FileInputStream(file).use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }
                } ?: return@withContext Result.failure(Exception("Cannot write ZIP destination"))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Full local backup to a portable ZIP archive containing backup_meta.json and all sticker/tray files.
     */
    suspend fun createFullBackup(targetUri: Uri): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        try {
            val stickers = dao.getAllStickersSnapshot()
            val packs = dao.getAllPacksSnapshot()
            val refs = packs.flatMap { dao.getCrossRefsForPack(it.id) }

            val meta = JSONObject().apply {
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                put("stickers", JSONArray().apply {
                    stickers.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("category", s.category)
                            put("emoji", s.emoji)
                            put("webpName", File(s.webpPath).name)
                            put("pngName", s.pngPath?.let { File(it).name } ?: "")
                            put("fileSizeBytes", s.fileSizeBytes)
                            put("width", s.width)
                            put("height", s.height)
                            put("isAiGenerated", s.isAiGenerated)
                            put("createdAt", s.createdAt)
                            put("contentHash", s.contentHash)
                        })
                    }
                })
                put("packs", JSONArray().apply {
                    packs.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("publisher", p.publisher)
                            put("category", p.category)
                            put("trayName", p.trayIconPath?.let { File(it).name } ?: "")
                            put("imageDataVersion", p.imageDataVersion)
                            put("isAnimated", p.isAnimated)
                            put("createdAt", p.createdAt)
                            put("updatedAt", p.updatedAt)
                        })
                    }
                })
                put("crossRefs", JSONArray().apply {
                    refs.forEach { r ->
                        put(JSONObject().apply {
                            put("packId", r.packId)
                            put("stickerId", r.stickerId)
                            put("position", r.position)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    zos.putNextEntry(ZipEntry("backup_meta.json"))
                    zos.write(meta.toString(2).toByteArray())
                    zos.closeEntry()

                    stickers.forEach { s ->
                        val webp = File(s.webpPath)
                        if (webp.exists()) {
                            zos.putNextEntry(ZipEntry("stickers/${webp.name}"))
                            FileInputStream(webp).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                        s.pngPath?.let { pp ->
                            val png = File(pp)
                            if (png.exists()) {
                                zos.putNextEntry(ZipEntry("stickers/${png.name}"))
                                FileInputStream(png).use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }
                    packs.forEach { p ->
                        p.trayIconPath?.let { tp ->
                            val tray = File(tp)
                            if (tray.exists()) {
                                zos.putNextEntry(ZipEntry("packs/${tray.name}"))
                                FileInputStream(tray).use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }
                }
            } ?: return@withContext Result.failure(Exception("Cannot write backup file"))

            Result.success(stickers.size to packs.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Restores stickers, packs, and ordering from a backup ZIP archive created by [createFullBackup].
     */
    suspend fun restoreFromBackup(sourceUri: Uri): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        try {
            var metaJson: String? = null
            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        // Prevent Zip Slip path traversal
                        if (!name.contains("..") && !name.startsWith("/")) {
                            when {
                                name == "backup_meta.json" -> {
                                    metaJson = zis.bufferedReader().readText()
                                }
                                name.startsWith("stickers/") && !entry.isDirectory -> {
                                    val dest = File(stickersDir, File(name).name)
                                    FileOutputStream(dest).use { out -> zis.copyTo(out) }
                                }
                                name.startsWith("packs/") && !entry.isDirectory -> {
                                    val dest = File(packsDir, File(name).name)
                                    FileOutputStream(dest).use { out -> zis.copyTo(out) }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: return@withContext Result.failure(Exception("Could not open backup archive"))

            val jsonText = metaJson
                ?: return@withContext Result.failure(Exception("Invalid backup archive: missing backup_meta.json"))
            val root = JSONObject(jsonText)

            val stickers = mutableListOf<StickerEntity>()
            val sArr = root.optJSONArray("stickers") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val obj = sArr.getJSONObject(i)
                val webpName = obj.optString("webpName")
                val webpFile = File(stickersDir, webpName)
                if (!webpFile.exists()) continue
                val pngName = obj.optString("pngName")
                val pngFile = if (pngName.isNotBlank()) File(stickersDir, pngName).takeIf { it.exists() } else null
                stickers.add(
                    StickerEntity(
                        id = obj.getString("id"),
                        name = obj.optString("name", "Sticker"),
                        category = obj.optString("category", "Personal"),
                        emoji = obj.optString("emoji", "😊"),
                        webpPath = webpFile.absolutePath,
                        pngPath = pngFile?.absolutePath,
                        fileSizeBytes = webpFile.length(),
                        width = obj.optInt("width", 512),
                        height = obj.optInt("height", 512),
                        isAiGenerated = obj.optBoolean("isAiGenerated", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        contentHash = obj.optString("contentHash", "")
                    )
                )
            }

            val packs = mutableListOf<StickerPackEntity>()
            val pArr = root.optJSONArray("packs") ?: JSONArray()
            for (i in 0 until pArr.length()) {
                val obj = pArr.getJSONObject(i)
                val trayName = obj.optString("trayName")
                val trayFile = if (trayName.isNotBlank()) File(packsDir, trayName).takeIf { it.exists() } else null
                packs.add(
                    StickerPackEntity(
                        id = obj.getString("id"),
                        name = obj.optString("name", "Sticker Pack"),
                        publisher = obj.optString("publisher", "WastickMaker"),
                        category = obj.optString("category", "Personal"),
                        trayIconPath = trayFile?.absolutePath,
                        imageDataVersion = obj.optInt("imageDataVersion", 1),
                        isAnimated = obj.optBoolean("isAnimated", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val validStickerIds = stickers.map { it.id }.toSet()
            val validPackIds = packs.map { it.id }.toSet()
            val refs = mutableListOf<PackStickerCrossRef>()
            val rArr = root.optJSONArray("crossRefs") ?: JSONArray()
            for (i in 0 until rArr.length()) {
                val obj = rArr.getJSONObject(i)
                val pid = obj.getString("packId")
                val sid = obj.getString("stickerId")
                if (pid in validPackIds && sid in validStickerIds) {
                    refs.add(PackStickerCrossRef(pid, sid, obj.optInt("position", 0)))
                }
            }

            dao.restoreAll(stickers, packs, refs)
            Result.success(stickers.size to packs.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val stickers = dao.getAllStickersSnapshot()
        val packs = dao.getAllPacksSnapshot()

        val referencedFiles = mutableSetOf<String>()
        stickers.forEach { s ->
            referencedFiles.add(File(s.webpPath).name)
            s.pngPath?.let { referencedFiles.add(File(it).name) }
        }
        val referencedTrays = packs.mapNotNull { it.trayIconPath?.let { p -> File(p).name } }.toSet()

        val stickerFiles = stickersDir.listFiles().orEmpty()
        val packFiles = packsDir.listFiles().orEmpty()
        val orphanCount = stickerFiles.count { it.name !in referencedFiles } +
            packFiles.count { it.name !in referencedTrays }

        StorageStats(
            stickerCount = stickers.size,
            packCount = packs.size,
            stickersBytes = stickerFiles.sumOf { it.length() },
            trayIconsBytes = packFiles.sumOf { it.length() },
            cacheBytes = dirSize(context.cacheDir) + dirSize(exportsDir),
            orphanFilesCount = orphanCount
        )
    }

    suspend fun clearCacheAndOrphans(): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        context.cacheDir.listFiles().orEmpty().forEach {
            if (it.deleteRecursively()) deleted++
        }
        exportsDir.listFiles().orEmpty().forEach {
            if (it.deleteRecursively()) deleted++
        }
        val stickers = dao.getAllStickersSnapshot()
        val packs = dao.getAllPacksSnapshot()
        val referencedFiles = mutableSetOf<String>()
        stickers.forEach { s ->
            referencedFiles.add(File(s.webpPath).name)
            s.pngPath?.let { referencedFiles.add(File(it).name) }
        }
        val referencedTrays = packs.mapNotNull { it.trayIconPath?.let { p -> File(p).name } }.toSet()

        stickersDir.listFiles().orEmpty().forEach {
            if (it.name !in referencedFiles && it.delete()) deleted++
        }
        packsDir.listFiles().orEmpty().forEach {
            if (it.name !in referencedTrays && it.delete()) deleted++
        }
        deleted
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
