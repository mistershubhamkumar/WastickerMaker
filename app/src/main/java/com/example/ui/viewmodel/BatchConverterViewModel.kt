package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.StickerPackEntity
import com.example.data.db.StickerPackWithStickers
import com.example.data.model.BatchCropConfig
import com.example.data.model.BatchImageItem
import com.example.data.model.BatchItemStatus
import com.example.data.model.BulkCropMode
import com.example.data.model.StickerCategory
import com.example.data.repository.StickerRepository
import com.example.editor.StickerBitmapEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class BatchStep {
    INTRO,
    SELECT_AND_PROCESS,
    DESTINATION,
    CONVERTING,
    COMPLETED
}

enum class PackDestinationMode {
    CREATE_NEW,
    ADD_EXISTING
}

data class BatchConverterUiState(
    val step: BatchStep = BatchStep.INTRO,
    val items: List<BatchImageItem> = emptyList(),
    val cropMode: BulkCropMode = BulkCropMode.AUTO_SQUARE,
    val removeBg: Boolean = false,
    val bgTolerance: Float = 0.24f,
    val addWhiteBorder: Boolean = true,
    val borderWidthPx: Float = 12f,
    val category: StickerCategory = StickerCategory.PERSONAL,
    val destinationMode: PackDestinationMode = PackDestinationMode.CREATE_NEW,
    val newPackName: String = "",
    val newPackPublisher: String = "WastickMaker",
    val selectedCoverItemId: String? = null,
    val customCoverUri: String? = null,
    val selectedExistingPackIds: Set<String> = emptySet(),
    val processedCount: Int = 0,
    val totalToProcess: Int = 0,
    val successCount: Int = 0,
    val skippedDuplicatesCount: Int = 0,
    val failedCount: Int = 0,
    val activePackIds: List<String> = emptyList(),
    val errorBanner: String? = null,
    val previewItemId: String? = null,
    val previewBitmap: Bitmap? = null,
    val isPreviewLoading: Boolean = false
) {
    val selectedItems: List<BatchImageItem> get() = items.filter { it.selected }
    val selectedCount: Int get() = items.count { it.selected }
}

class BatchConverterViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(BatchConverterUiState())
    val uiState: StateFlow<BatchConverterUiState> = _uiState.asStateFlow()

    private var conversionJob: Job? = null

    fun reset(defaultPublisher: String = "WastickMaker") {
        conversionJob?.cancel()
        _uiState.value = BatchConverterUiState(newPackPublisher = defaultPublisher)
    }

    fun setStep(step: BatchStep) {
        _uiState.update { it.copy(step = step, errorBanner = null) }
    }

    fun addPickedUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existingUris = _uiState.value.items.map { it.uriString }.toSet()
        val added = uris
            .filterNot { it.toString() in existingUris }
            .take(30)
            .mapIndexed { idx, uri ->
                BatchImageItem(
                    id = "batch_${UUID.randomUUID().toString().take(8)}",
                    uriString = uri.toString(),
                    displayName = resolveDisplayName(uri) ?: "Sticker ${_uiState.value.items.size + idx + 1}",
                    selected = true
                )
            }
        _uiState.update { current ->
            val combined = (current.items + added).take(30)
            current.copy(
                items = combined,
                step = if (combined.isNotEmpty() && current.step == BatchStep.INTRO) {
                    BatchStep.SELECT_AND_PROCESS
                } else current.step,
                selectedCoverItemId = current.selectedCoverItemId ?: combined.firstOrNull()?.id,
                errorBanner = null
            )
        }
    }

    fun toggleSelect(itemId: String) {
        _uiState.update { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId) it.copy(selected = !it.selected) else it
                }
            )
        }
    }

    fun selectAll(select: Boolean) {
        _uiState.update { current ->
            current.copy(items = current.items.map { it.copy(selected = select) })
        }
    }

    fun removeItem(itemId: String) {
        _uiState.update { current ->
            val remaining = current.items.filterNot { it.id == itemId }
            current.copy(
                items = remaining,
                selectedCoverItemId = current.selectedCoverItemId?.takeIf { id -> remaining.any { it.id == id } }
                    ?: remaining.firstOrNull()?.id
            )
        }
    }

    fun setCropMode(mode: BulkCropMode) {
        _uiState.update { it.copy(cropMode = mode) }
    }

    fun setRemoveBg(enabled: Boolean) {
        _uiState.update { it.copy(removeBg = enabled) }
    }

    fun setBgTolerance(value: Float) {
        _uiState.update { it.copy(bgTolerance = value.coerceIn(0.08f, 0.55f)) }
    }

    fun setAddWhiteBorder(enabled: Boolean) {
        _uiState.update { it.copy(addWhiteBorder = enabled) }
    }

    fun setBorderWidth(px: Float) {
        _uiState.update { it.copy(borderWidthPx = px.coerceIn(0f, 24f)) }
    }

    fun setCategory(category: StickerCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun setDestinationMode(mode: PackDestinationMode) {
        _uiState.update { it.copy(destinationMode = mode, errorBanner = null) }
    }

    fun setNewPackName(name: String) {
        _uiState.update { it.copy(newPackName = name, errorBanner = null) }
    }

    fun setNewPackPublisher(publisher: String) {
        _uiState.update { it.copy(newPackPublisher = publisher) }
    }

    fun setCoverItem(itemId: String) {
        _uiState.update { it.copy(selectedCoverItemId = itemId, customCoverUri = null) }
    }

    fun setCustomCoverUri(uri: Uri) {
        _uiState.update { it.copy(customCoverUri = uri.toString()) }
    }

    fun toggleExistingPack(packId: String) {
        _uiState.update { current ->
            val next = if (packId in current.selectedExistingPackIds) {
                current.selectedExistingPackIds - packId
            } else {
                current.selectedExistingPackIds + packId
            }
            current.copy(selectedExistingPackIds = next, errorBanner = null)
        }
    }

    fun updateItemCrop(itemId: String, config: BatchCropConfig) {
        _uiState.update { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId) it.copy(cropConfig = config) else it
                }
            )
        }
        renderPreviewFor(itemId)
    }

    fun renderPreviewFor(itemId: String) {
        val state = _uiState.value
        val item = state.items.firstOrNull { it.id == itemId } ?: return
        _uiState.update { it.copy(previewItemId = itemId, isPreviewLoading = true) }
        viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                val src = StickerBitmapEngine.loadBitmapFromUri(
                    getApplication(),
                    Uri.parse(item.uriString),
                    768
                ) ?: return@withContext null
                val out = StickerBitmapEngine.renderBatchSticker(
                    source = src,
                    cropMode = state.cropMode,
                    cropConfig = item.cropConfig,
                    removeBg = state.removeBg,
                    bgTolerance = state.bgTolerance,
                    addWhiteBorder = state.addWhiteBorder,
                    borderWidthPx = state.borderWidthPx
                )
                if (src !== out) src.recycle()
                out
            }
            _uiState.update { it.copy(previewBitmap = rendered, isPreviewLoading = false) }
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewItemId = null, previewBitmap = null, isPreviewLoading = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun startConversion(
        repository: StickerRepository,
        existingPacks: List<StickerPackWithStickers>,
        retryOnlyFailed: Boolean = false,
        onComplete: () -> Unit
    ) {
        val state = _uiState.value
        val candidates = if (retryOnlyFailed) {
            state.items.filter { it.selected && it.status == BatchItemStatus.FAILED }
        } else {
            state.selectedItems
        }

        if (candidates.isEmpty()) {
            _uiState.update { it.copy(errorBanner = "Please select at least one image to convert.") }
            return
        }

        if (!retryOnlyFailed) {
            if (state.destinationMode == PackDestinationMode.CREATE_NEW && state.newPackName.isBlank()) {
                _uiState.update { it.copy(errorBanner = "Enter a pack name before converting.") }
                return
            }
            if (state.destinationMode == PackDestinationMode.ADD_EXISTING && state.selectedExistingPackIds.isEmpty()) {
                _uiState.update { it.copy(errorBanner = "Select at least one existing sticker pack.") }
                return
            }
        }

        conversionJob?.cancel()
        conversionJob = viewModelScope.launch {
            val targetPackIds: MutableList<String> = mutableListOf()
            var newlyCreatedPack: StickerPackEntity? = null

            if (!retryOnlyFailed) {
                if (state.destinationMode == PackDestinationMode.CREATE_NEW) {
                    val createdPack: StickerPackEntity = repository.createPack(
                        name = state.newPackName.trim(),
                        publisher = state.newPackPublisher.trim().ifEmpty { "WastickMaker" },
                        category = state.category.label
                    )
                    newlyCreatedPack = createdPack
                    targetPackIds.add(createdPack.id)
                    state.customCoverUri?.let { coverUri ->
                        repository.setPackTrayIconFromUri(createdPack, Uri.parse(coverUri))
                    }
                } else {
                    targetPackIds.addAll(state.selectedExistingPackIds)
                }
            } else {
                targetPackIds.addAll(state.activePackIds)
            }

            _uiState.update { cur ->
                cur.copy(
                    step = BatchStep.CONVERTING,
                    activePackIds = targetPackIds,
                    totalToProcess = candidates.size,
                    processedCount = 0,
                    successCount = if (retryOnlyFailed) cur.successCount else 0,
                    skippedDuplicatesCount = if (retryOnlyFailed) cur.skippedDuplicatesCount else 0,
                    failedCount = 0,
                    errorBanner = null,
                    items = cur.items.map { item ->
                        if (candidates.any { it.id == item.id }) {
                            item.copy(status = BatchItemStatus.QUEUED, errorMessage = null)
                        } else item
                    }
                )
            }

            var processed = 0
            var succeeded = if (retryOnlyFailed) _uiState.value.successCount else 0
            var skipped = if (retryOnlyFailed) _uiState.value.skippedDuplicatesCount else 0
            var failed = 0
            var firstSavedBitmapForCover: Bitmap? = null

            for (item in candidates) {
                _uiState.update { cur ->
                    cur.copy(
                        items = cur.items.map {
                            if (it.id == item.id) it.copy(status = BatchItemStatus.PROCESSING) else it
                        }
                    )
                }

                try {
                    val (savedSticker, wasDuplicate) = withContext(Dispatchers.Default) {
                        val src = StickerBitmapEngine.loadBitmapFromUri(
                            getApplication(),
                            Uri.parse(item.uriString),
                            896
                        ) ?: throw IllegalStateException("Could not decode image file")

                        val processedBmp = StickerBitmapEngine.renderBatchSticker(
                            source = src,
                            cropMode = state.cropMode,
                            cropConfig = item.cropConfig,
                            removeBg = state.removeBg,
                            bgTolerance = state.bgTolerance,
                            addWhiteBorder = state.addWhiteBorder,
                            borderWidthPx = state.borderWidthPx
                        )
                        if (src !== processedBmp) src.recycle()

                        val webpBytes = StickerBitmapEngine.encodeWebpUnderLimit(processedBmp)
                        val hash = repository.sha256Hex(webpBytes)

                        // Duplicate check across target existing packs
                        val dupMatchesAll = targetPackIds.all { pid ->
                            repository.findDuplicateInPack(pid, hash) != null
                        }
                        if (dupMatchesAll && targetPackIds.isNotEmpty() && state.destinationMode == PackDestinationMode.ADD_EXISTING) {
                            processedBmp.recycle()
                            return@withContext null to true
                        }

                        val saved = repository.saveSticker(
                            bitmap = processedBmp,
                            name = item.displayName.substringBeforeLast('.').take(24).ifBlank { "Sticker" },
                            category = state.category.label,
                            emoji = state.category.emoji,
                            isAiGenerated = false,
                            savePngCopy = false,
                            targetPackId = null,
                            explicitHash = hash
                        )

                        // Respect WhatsApp 30-sticker limit & skip per-pack duplicates
                        targetPackIds.forEach { pid ->
                            val alreadyIn = repository.findDuplicateInPack(pid, hash) != null
                            if (!alreadyIn) {
                                repository.addStickerToPack(pid, saved.id)
                            }
                        }

                        if (state.destinationMode == PackDestinationMode.CREATE_NEW &&
                            state.customCoverUri == null &&
                            item.id == state.selectedCoverItemId
                        ) {
                            firstSavedBitmapForCover = processedBmp
                        } else {
                            processedBmp.recycle()
                        }

                        saved to false
                    }

                    processed++
                    if (wasDuplicate) {
                        skipped++
                        _uiState.update { cur ->
                            cur.copy(
                                processedCount = processed,
                                skippedDuplicatesCount = skipped,
                                items = cur.items.map {
                                    if (it.id == item.id) {
                                        it.copy(
                                            status = BatchItemStatus.DUPLICATE_SKIPPED,
                                            errorMessage = "Already in selected pack"
                                        )
                                    } else it
                                }
                            )
                        }
                    } else if (savedSticker != null) {
                        succeeded++
                        // Update pack cover icon if user selected this processed image
                        val coverBmp = firstSavedBitmapForCover
                        if (coverBmp != null && targetPackIds.isNotEmpty()) {
                            val targetPack = newlyCreatedPack
                                ?: existingPacks.firstOrNull { it.pack.id == targetPackIds.first() }?.pack
                            if (targetPack != null) {
                                repository.setPackTrayIconFromFile(targetPack, java.io.File(savedSticker.webpPath))
                            }
                            coverBmp.recycle()
                            firstSavedBitmapForCover = null
                        }
                        _uiState.update { cur ->
                            cur.copy(
                                processedCount = processed,
                                successCount = succeeded,
                                items = cur.items.map {
                                    if (it.id == item.id) {
                                        it.copy(
                                            status = BatchItemStatus.SUCCESS,
                                            convertedStickerId = savedSticker.id,
                                            convertedFileSizeBytes = savedSticker.fileSizeBytes
                                        )
                                    } else it
                                }
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    processed++
                    failed++
                    _uiState.update { cur ->
                        cur.copy(
                            processedCount = processed,
                            failedCount = failed,
                            items = cur.items.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        status = BatchItemStatus.FAILED,
                                        errorMessage = e.localizedMessage ?: "Conversion failed"
                                    )
                                } else it
                            }
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    step = BatchStep.COMPLETED,
                    processedCount = processed,
                    successCount = succeeded,
                    skippedDuplicatesCount = skipped,
                    failedCount = failed
                )
            }
            onComplete()
        }
    }

    fun cancelConversion() {
        conversionJob?.cancel()
        _uiState.update { it.copy(step = BatchStep.SELECT_AND_PROCESS) }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
