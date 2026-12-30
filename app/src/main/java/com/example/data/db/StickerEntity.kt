package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "stickers")
data class StickerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val emoji: String = "😊",
    val webpPath: String, // App-private path to 512x512 WebP (<=100KB)
    val pngPath: String? = null, // Optional app-private PNG path
    val fileSizeBytes: Long,
    val width: Int = 512,
    val height: Int = 512,
    val isAiGenerated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val contentHash: String = "" // SHA-256 fingerprint for duplicate detection in bulk imports
)

@Entity(tableName = "sticker_packs")
data class StickerPackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val publisher: String = "WastickMaker",
    val category: String = "Personal",
    val trayIconPath: String? = null, // 96x96 PNG/WebP <=50KB
    val imageDataVersion: Int = 1,
    val isAnimated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "pack_stickers",
    primaryKeys = ["packId", "stickerId"],
    foreignKeys = [
        ForeignKey(
            entity = StickerPackEntity::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StickerEntity::class,
            parentColumns = ["id"],
            childColumns = ["stickerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("packId"), Index("stickerId")]
)
data class PackStickerCrossRef(
    val packId: String,
    val stickerId: String,
    val position: Int = 0
)

data class StickerInPackRow(
    @Embedded val sticker: StickerEntity,
    val position: Int
)

data class StickerPackWithStickers(
    val pack: StickerPackEntity,
    val stickers: List<StickerEntity>
)
