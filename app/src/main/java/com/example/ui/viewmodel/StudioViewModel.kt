package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.StickerDatabase
import com.example.data.db.StickerEntity
import com.example.data.db.StickerPackEntity
import com.example.data.db.StickerPackWithStickers
import com.example.data.model.AppLanguage
import com.example.data.model.StorageStats
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.repository.StickerRepository
import com.example.whatsapp.WhatsAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface StudioEvent {
    data class Toast(val message: String, val isError: Boolean = false) : StudioEvent
    data class LaunchWhatsApp(val intent: android.content.Intent) : StudioEvent
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StickerDatabase.getInstance(application)
    val repository = StickerRepository(application, db.stickerDao())
    private val prefs = UserPreferences(application)

    val stickers: StateFlow<List<StickerEntity>> = repository.allStickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val packs: StateFlow<List<StickerPackWithStickers>> = repository.allPacksWithStickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.DARK)

    val language: StateFlow<AppLanguage> = prefs.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH)

    val defaultPublisher: StateFlow<String> = prefs.defaultPublisher
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "WastickMaker")

    val geminiApiKey: StateFlow<String> = prefs.geminiApiKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val hasUserStoredKey: StateFlow<Boolean> = prefs.hasUserStoredKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val geminiModelId: StateFlow<String> = prefs.geminiModelId
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            com.example.data.ai.SupportedGeminiImageModels.first().id
        )

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _events = MutableSharedFlow<StudioEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<StudioEvent> = _events.asSharedFlow()

    private val _pendingEditorBitmap = MutableStateFlow<Bitmap?>(null)
    val pendingEditorBitmap: StateFlow<Bitmap?> = _pendingEditorBitmap.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun emitToast(message: String, isError: Boolean = false) {
        _events.tryEmit(StudioEvent.Toast(message, isError))
    }

    fun setPendingEditorBitmap(bitmap: Bitmap?) {
        _pendingEditorBitmap.value = bitmap
    }

    fun loadStickerIntoEditor(sticker: StickerEntity, onReady: () -> Unit) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(sticker.webpPath)
            }
            if (bmp != null) {
                _pendingEditorBitmap.value = bmp
                onReady()
            } else {
                emitToast("Could not load sticker image for editing.", isError = true)
            }
        }
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun setDefaultPublisher(publisher: String) {
        viewModelScope.launch { prefs.setDefaultPublisher(publisher) }
    }

    fun setGeminiApiKey(key: String) {
        viewModelScope.launch {
            prefs.setGeminiApiKey(key)
            emitToast("Gemini API key saved securely on device.")
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            prefs.clearGeminiApiKey()
            emitToast("Stored Gemini API key removed.")
        }
    }

    fun setGeminiModelId(modelId: String) {
        viewModelScope.launch {
            prefs.setGeminiModelId(modelId)
            emitToast("Gemini model set to $modelId")
        }
    }

    fun importSticker(uri: Uri, name: String, category: String, emoji: String = "😊") {
        viewModelScope.launch {
            val result = repository.importStickerFromUri(uri, name, category, emoji)
            result.onSuccess {
                refreshStorageStats()
                emitToast("Imported \"${it.name}\" (${it.fileSizeBytes / 1024} KB WebP)")
            }.onFailure {
                emitToast(it.localizedMessage ?: "Failed to import sticker.", isError = true)
            }
        }
    }

    fun deleteSticker(sticker: StickerEntity) {
        viewModelScope.launch {
            repository.deleteSticker(sticker)
            refreshStorageStats()
            emitToast("Deleted \"${sticker.name}\"")
        }
    }

    fun renameSticker(sticker: StickerEntity, name: String, category: String, emoji: String) {
        viewModelScope.launch {
            repository.renameSticker(sticker, name, category, emoji)
            emitToast("Sticker updated")
        }
    }

    fun createPack(name: String, publisher: String, category: String, onCreated: ((StickerPackEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val pack = repository.createPack(name, publisher, category)
            refreshStorageStats()
            emitToast("Created pack \"${pack.name}\"")
            onCreated?.invoke(pack)
        }
    }

    fun renamePack(pack: StickerPackEntity, name: String, publisher: String, category: String) {
        viewModelScope.launch {
            repository.renamePack(pack, name, publisher, category)
            emitToast("Updated pack \"${name.trim()}\"")
        }
    }

    fun deletePack(pack: StickerPackEntity) {
        viewModelScope.launch {
            repository.deletePack(pack)
            refreshStorageStats()
            emitToast("Deleted pack \"${pack.name}\"")
        }
    }

    fun addStickerToPack(packId: String, stickerId: String, packName: String = "pack") {
        viewModelScope.launch {
            val ok = repository.addStickerToPack(packId, stickerId)
            if (ok) {
                refreshStorageStats()
                emitToast("Added sticker to \"$packName\"")
            } else {
                emitToast("Pack already has the maximum of 30 stickers.", isError = true)
            }
        }
    }

    fun removeStickerFromPack(packId: String, stickerId: String) {
        viewModelScope.launch {
            repository.removeStickerFromPack(packId, stickerId)
            emitToast("Removed sticker from pack")
        }
    }

    fun moveStickerInPack(packWithStickers: StickerPackWithStickers, fromIndex: Int, toIndex: Int) {
        val list = packWithStickers.stickers.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        viewModelScope.launch {
            repository.reorderPackStickers(packWithStickers.pack.id, list.map { it.id })
        }
    }

    fun setPackTrayIconFromSticker(pack: StickerPackEntity, sticker: StickerEntity) {
        viewModelScope.launch {
            val ok = repository.setPackTrayIconFromFile(pack, java.io.File(sticker.webpPath))
            if (ok) {
                refreshStorageStats()
                emitToast("Pack icon updated!")
            } else {
                emitToast("Failed to update pack icon.", isError = true)
            }
        }
    }

    fun setPackTrayIconFromUri(pack: StickerPackEntity, uri: Uri) {
        viewModelScope.launch {
            val ok = repository.setPackTrayIconFromUri(pack, uri)
            if (ok) {
                refreshStorageStats()
                emitToast("Custom pack icon set!")
            } else {
                emitToast("Could not decode chosen icon image.", isError = true)
            }
        }
    }

    fun addPackToWhatsApp(packWithStickers: StickerPackWithStickers, targetPackage: String? = null) {
        val result = WhatsAppHelper.prepareAddPackIntent(getApplication(), packWithStickers, targetPackage)
        when (result) {
            is WhatsAppHelper.LaunchResult.Launched -> {
                _events.tryEmit(StudioEvent.LaunchWhatsApp(result.intent))
            }
            is WhatsAppHelper.LaunchResult.ValidationError -> {
                emitToast(result.message, isError = true)
            }
            is WhatsAppHelper.LaunchResult.NotInstalled -> {
                emitToast(result.message, isError = true)
            }
        }
    }

    fun exportPackZip(packWithStickers: StickerPackWithStickers, targetUri: Uri) {
        viewModelScope.launch {
            repository.exportPackZipToUri(packWithStickers, targetUri)
                .onSuccess { emitToast("Exported \"${packWithStickers.pack.name}.zip\"") }
                .onFailure { emitToast(it.localizedMessage ?: "Export failed", isError = true) }
        }
    }

    fun exportStickerFile(sourcePath: String, targetUri: Uri, formatLabel: String) {
        viewModelScope.launch {
            repository.exportStickerBytesToUri(sourcePath, targetUri)
                .onSuccess { emitToast("Exported $formatLabel sticker successfully!") }
                .onFailure { emitToast(it.localizedMessage ?: "Export failed", isError = true) }
        }
    }

    fun createBackup(targetUri: Uri) {
        viewModelScope.launch {
            repository.createFullBackup(targetUri)
                .onSuccess { (s, p) ->
                    emitToast("Backup saved: $s stickers, $p packs")
                }
                .onFailure {
                    emitToast("Backup failed: ${it.localizedMessage}", isError = true)
                }
        }
    }

    fun restoreBackup(sourceUri: Uri) {
        viewModelScope.launch {
            repository.restoreFromBackup(sourceUri)
                .onSuccess { (s, p) ->
                    refreshStorageStats()
                    emitToast("Restored $s stickers and $p packs!")
                }
                .onFailure {
                    emitToast("Restore failed: ${it.localizedMessage}", isError = true)
                }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.computeStorageStats()
        }
    }

    fun clearCacheAndOrphans() {
        viewModelScope.launch {
            val count = repository.clearCacheAndOrphans()
            refreshStorageStats()
            emitToast("Cleaned $count temporary/orphan file(s)")
        }
    }
}
