package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickerDao {

    // Stickers
    @Query("SELECT * FROM stickers ORDER BY createdAt DESC")
    fun observeAllStickers(): Flow<List<StickerEntity>>

    @Query("SELECT * FROM stickers ORDER BY createdAt DESC")
    suspend fun getAllStickersSnapshot(): List<StickerEntity>

    @Query("SELECT * FROM stickers WHERE id = :id LIMIT 1")
    suspend fun getStickerById(id: String): StickerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSticker(sticker: StickerEntity)

    @Update
    suspend fun updateSticker(sticker: StickerEntity)

    @Query("DELETE FROM stickers WHERE id = :id")
    suspend fun deleteStickerById(id: String)

    // Packs
    @Query("SELECT * FROM sticker_packs ORDER BY updatedAt DESC")
    fun observeAllPacks(): Flow<List<StickerPackEntity>>

    @Query("SELECT * FROM sticker_packs ORDER BY updatedAt DESC")
    suspend fun getAllPacksSnapshot(): List<StickerPackEntity>

    @Query("SELECT * FROM sticker_packs WHERE id = :packId LIMIT 1")
    suspend fun getPackById(packId: String): StickerPackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPack(pack: StickerPackEntity)

    @Update
    suspend fun updatePack(pack: StickerPackEntity)

    @Query("DELETE FROM sticker_packs WHERE id = :packId")
    suspend fun deletePackById(packId: String)

    @Query("UPDATE sticker_packs SET imageDataVersion = imageDataVersion + 1, updatedAt = :timestamp WHERE id = :packId")
    suspend fun bumpPackVersion(packId: String, timestamp: Long = System.currentTimeMillis())

    // Cross references
    @Query("SELECT * FROM pack_stickers ORDER BY packId ASC, position ASC")
    fun observeAllCrossRefs(): Flow<List<PackStickerCrossRef>>

    @Query("SELECT * FROM pack_stickers WHERE packId = :packId ORDER BY position ASC")
    suspend fun getCrossRefsForPack(packId: String): List<PackStickerCrossRef>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM pack_stickers WHERE packId = :packId")
    suspend fun getNextPositionForPack(packId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: PackStickerCrossRef)

    @Query("DELETE FROM pack_stickers WHERE packId = :packId AND stickerId = :stickerId")
    suspend fun removeStickerFromPack(packId: String, stickerId: String)

    @Query("UPDATE pack_stickers SET position = :position WHERE packId = :packId AND stickerId = :stickerId")
    suspend fun updateCrossRefPosition(packId: String, stickerId: String, position: Int)

    @Query("DELETE FROM pack_stickers WHERE packId = :packId")
    suspend fun clearPackStickers(packId: String)

    // Synchronous-friendly ordered sticker fetch for WhatsApp ContentProvider
    @Query(
        """
        SELECT s.* FROM stickers s
        INNER JOIN pack_stickers ps ON s.id = ps.stickerId
        WHERE ps.packId = :packId
        ORDER BY ps.position ASC
        """
    )
    suspend fun getOrderedStickersForPack(packId: String): List<StickerEntity>

    @Query(
        """
        SELECT s.* FROM stickers s
        INNER JOIN pack_stickers ps ON s.id = ps.stickerId
        WHERE ps.packId = :packId
        ORDER BY ps.position ASC
        """
    )
    fun getOrderedStickersForPackBlocking(packId: String): List<StickerEntity>

    @Query("SELECT * FROM sticker_packs ORDER BY updatedAt DESC")
    fun getAllPacksBlocking(): List<StickerPackEntity>

    @Query("SELECT * FROM sticker_packs WHERE id = :packId LIMIT 1")
    fun getPackByIdBlocking(packId: String): StickerPackEntity?

    @Transaction
    suspend fun replacePackOrder(packId: String, orderedStickerIds: List<String>) {
        orderedStickerIds.forEachIndexed { index, stickerId ->
            updateCrossRefPosition(packId, stickerId, index)
        }
        bumpPackVersion(packId)
    }

    @Transaction
    suspend fun restoreAll(
        stickers: List<StickerEntity>,
        packs: List<StickerPackEntity>,
        refs: List<PackStickerCrossRef>
    ) {
        stickers.forEach { insertSticker(it) }
        packs.forEach { insertPack(it) }
        refs.forEach { insertCrossRef(it) }
    }
}
