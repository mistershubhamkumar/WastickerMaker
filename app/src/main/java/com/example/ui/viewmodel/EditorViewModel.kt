package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.StickerEntity
import com.example.data.model.CropShape
import com.example.data.model.DrawStroke
import com.example.data.model.EditorLayer
import com.example.data.model.EditorSnapshot
import com.example.data.model.StickerFont
import com.example.data.model.StrokePoint
import com.example.data.repository.StickerRepository
import com.example.editor.StickerBitmapEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class EditorUiState(
    val snapshot: EditorSnapshot = EditorSnapshot(),
    val selectedLayerId: String? = null,
    val previewBitmap: Bitmap? = null,
    val hasBaseImage: Boolean = false,
    val isProcessingBg: Boolean = false,
    val isSaving: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusMessage: String? = null,
    val lastError: String? = null,
    val drawMode: Boolean = false,
    val isEraserBrush: Boolean = false,
    val brushColorArgb: Long = 0xFFFF3D81,
    val brushSizePx: Float = 16f,
    val estimatedWebpBytes: Int = 0
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var baseBitmap: Bitmap? = null
    private var bgRemovedBitmap: Bitmap? = null
    private var lastBgTolerance: Float = -1f

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var renderJob: Job? = null

    fun setInitialBitmap(bitmap: Bitmap) {
        baseBitmap = StickerBitmapEngine.ensureArgb8888(StickerBitmapEngine.scaleToMax(bitmap, 768))
        bgRemovedBitmap = null
        lastBgTolerance = -1f
        undoStack.clear()
        redoStack.clear()
        val initial = EditorSnapshot(whiteBorderWidth = 12f)
        _uiState.value = EditorUiState(
            snapshot = initial,
            hasBaseImage = true,
            canUndo = false,
            canRedo = false
        )
        renderPreview()
    }

    fun loadImageFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingBg = true, lastError = null) }
            val loaded = withContext(Dispatchers.IO) {
                StickerBitmapEngine.loadBitmapFromUri(getApplication(), uri, 768)
            }
            if (loaded != null) {
                setInitialBitmap(loaded)
            } else {
                _uiState.update {
                    it.copy(isProcessingBg = false, lastError = "Failed to load selected image.")
                }
            }
        }
    }

    fun clearCanvas() {
        baseBitmap = null
        bgRemovedBitmap = null
        lastBgTolerance = -1f
        undoStack.clear()
        redoStack.clear()
        _uiState.value = EditorUiState()
        renderPreview()
    }

    private fun pushSnapshot(newSnapshot: EditorSnapshot, recordUndo: Boolean = true) {
        if (recordUndo) {
            undoStack.addLast(_uiState.value.snapshot)
            if (undoStack.size > 25) undoStack.removeFirst()
            redoStack.clear()
        }
        _uiState.update {
            it.copy(
                snapshot = newSnapshot,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        renderPreview()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value.snapshot
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        _uiState.update {
            it.copy(
                snapshot = prev,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                selectedLayerId = it.selectedLayerId?.takeIf { id -> prev.layers.any { l -> l.id == id } }
            )
        }
        if (prev.removeBgEnabled) ensureBgRemoved(prev.bgTolerance) else renderPreview()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.snapshot
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _uiState.update {
            it.copy(
                snapshot = next,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        if (next.removeBgEnabled) ensureBgRemoved(next.bgTolerance) else renderPreview()
    }

    // --- Transforms & Crop ---
    fun rotateBy(deltaDeg: Float) {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(baseRotationDeg = (s.baseRotationDeg + deltaDeg) % 360f))
    }

    fun setRotation(deg: Float) {
        val s = _uiState.value.snapshot
        _uiState.update { it.copy(snapshot = s.copy(baseRotationDeg = deg)) }
        renderPreview()
    }

    fun flipHorizontal() {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(flipHorizontal = !s.flipHorizontal))
    }

    fun flipVertical() {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(flipVertical = !s.flipVertical))
    }

    fun setBaseScale(scale: Float) {
        val s = _uiState.value.snapshot
        _uiState.update { it.copy(snapshot = s.copy(baseScale = scale.coerceIn(0.35f, 2.4f))) }
        renderPreview()
    }

    fun setCropShape(shape: CropShape) {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(cropShape = shape))
    }

    fun setWhiteBorderWidth(width: Float) {
        val s = _uiState.value.snapshot
        _uiState.update { it.copy(snapshot = s.copy(whiteBorderWidth = width.coerceIn(0f, 26f))) }
        renderPreview()
    }

    fun recordUndoCheckpoint() {
        undoStack.addLast(_uiState.value.snapshot)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    // --- Background Removal ---
    fun toggleRemoveBackground(enabled: Boolean) {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(removeBgEnabled = enabled))
        if (enabled) {
            ensureBgRemoved(s.bgTolerance)
        } else {
            renderPreview()
        }
    }

    fun setBgTolerance(tolerance: Float) {
        val clamped = tolerance.coerceIn(0.05f, 0.70f)
        val s = _uiState.value.snapshot
        _uiState.update { it.copy(snapshot = s.copy(bgTolerance = clamped, removeBgEnabled = true)) }
        ensureBgRemoved(clamped)
    }

    private fun ensureBgRemoved(tolerance: Float) {
        val src = baseBitmap ?: return
        if (bgRemovedBitmap != null && kotlin.math.abs(lastBgTolerance - tolerance) < 0.01f) {
            renderPreview()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingBg = true) }
            val processed = withContext(Dispatchers.Default) {
                StickerBitmapEngine.removeBackground(src, tolerance)
            }
            bgRemovedBitmap = processed
            lastBgTolerance = tolerance
            _uiState.update { it.copy(isProcessingBg = false) }
            renderPreview()
        }
    }

    // --- Draw / Eraser ---
    fun setDrawMode(enabled: Boolean, eraser: Boolean = false) {
        _uiState.update { it.copy(drawMode = enabled, isEraserBrush = eraser) }
    }

    fun setBrushColor(colorArgb: Long) {
        _uiState.update { it.copy(brushColorArgb = colorArgb, isEraserBrush = false) }
    }

    fun setBrushSize(sizePx: Float) {
        _uiState.update { it.copy(brushSizePx = sizePx.coerceIn(4f, 48f)) }
    }

    fun addStroke(points: List<StrokePoint>) {
        if (points.isEmpty()) return
        val st = _uiState.value
        val stroke = DrawStroke(
            id = UUID.randomUUID().toString(),
            points = points,
            colorArgb = st.brushColorArgb,
            strokeWidthPx = st.brushSizePx,
            isEraser = st.isEraserBrush
        )
        pushSnapshot(st.snapshot.copy(strokes = st.snapshot.strokes + stroke))
    }

    fun clearStrokes() {
        val s = _uiState.value.snapshot
        if (s.strokes.isEmpty()) return
        pushSnapshot(s.copy(strokes = emptyList()))
    }

    // --- Layers ---
    fun addTextLayer(
        text: String,
        font: StickerFont = StickerFont.BANGERS,
        colorArgb: Long = 0xFFFFFFFF,
        gradientId: String = "none",
        outlineColorArgb: Long = 0xFF14102A,
        outlineWidth: Float = 8f,
        hasShadow: Boolean = true
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val id = "txt_${UUID.randomUUID().toString().take(8)}"
        val layer = EditorLayer.TextLayer(
            id = id,
            name = trimmed.take(14),
            text = trimmed,
            font = font,
            colorArgb = colorArgb,
            gradientId = gradientId,
            outlineColorArgb = outlineColorArgb,
            outlineWidth = outlineWidth,
            hasShadow = hasShadow
        )
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(layers = s.layers + layer))
        _uiState.update { it.copy(selectedLayerId = id, drawMode = false) }
    }

    fun updateTextLayer(
        layerId: String,
        transform: (EditorLayer.TextLayer) -> EditorLayer.TextLayer,
        recordUndo: Boolean = false
    ) {
        val s = _uiState.value.snapshot
        val updated = s.layers.map {
            if (it is EditorLayer.TextLayer && it.id == layerId) transform(it) else it
        }
        pushSnapshot(s.copy(layers = updated), recordUndo = recordUndo)
    }

    fun addEmojiLayer(emoji: String) {
        val id = "emo_${UUID.randomUUID().toString().take(8)}"
        val layer = EditorLayer.EmojiLayer(
            id = id,
            name = "Emoji $emoji",
            emoji = emoji
        )
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(layers = s.layers + layer))
        _uiState.update { it.copy(selectedLayerId = id, drawMode = false) }
    }

    fun selectLayer(layerId: String?) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun dragLayer(layerId: String?, dxNorm: Float, dyNorm: Float) {
        val s = _uiState.value.snapshot
        if (layerId == null) {
            _uiState.update {
                it.copy(
                    snapshot = s.copy(
                        baseOffsetX = (s.baseOffsetX + dxNorm).coerceIn(-0.48f, 0.48f),
                        baseOffsetY = (s.baseOffsetY + dyNorm).coerceIn(-0.48f, 0.48f)
                    )
                )
            }
        } else {
            val updated = s.layers.map { layer ->
                if (layer.id == layerId) {
                    when (layer) {
                        is EditorLayer.TextLayer -> layer.copy(
                            offsetX = (layer.offsetX + dxNorm).coerceIn(-0.48f, 0.48f),
                            offsetY = (layer.offsetY + dyNorm).coerceIn(-0.48f, 0.48f)
                        )
                        is EditorLayer.EmojiLayer -> layer.copy(
                            offsetX = (layer.offsetX + dxNorm).coerceIn(-0.48f, 0.48f),
                            offsetY = (layer.offsetY + dyNorm).coerceIn(-0.48f, 0.48f)
                        )
                    }
                } else layer
            }
            _uiState.update { it.copy(snapshot = s.copy(layers = updated)) }
        }
        renderPreview()
    }

    fun updateLayerScaleAndRotation(layerId: String, scale: Float, rotationDeg: Float) {
        val s = _uiState.value.snapshot
        val updated = s.layers.map { layer ->
            if (layer.id == layerId) {
                when (layer) {
                    is EditorLayer.TextLayer -> layer.copy(
                        scale = scale.coerceIn(0.35f, 3.0f),
                        rotationDeg = rotationDeg
                    )
                    is EditorLayer.EmojiLayer -> layer.copy(
                        scale = scale.coerceIn(0.35f, 3.0f),
                        rotationDeg = rotationDeg
                    )
                }
            } else layer
        }
        _uiState.update { it.copy(snapshot = s.copy(layers = updated)) }
        renderPreview()
    }

    fun toggleLayerVisibility(layerId: String) {
        val s = _uiState.value.snapshot
        val updated = s.layers.map { layer ->
            if (layer.id == layerId) {
                when (layer) {
                    is EditorLayer.TextLayer -> layer.copy(isVisible = !layer.isVisible)
                    is EditorLayer.EmojiLayer -> layer.copy(isVisible = !layer.isVisible)
                }
            } else layer
        }
        pushSnapshot(s.copy(layers = updated))
    }

    fun moveLayer(layerId: String, up: Boolean) {
        val s = _uiState.value.snapshot
        val list = s.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == layerId }
        if (idx == -1) return
        val newIdx = if (up) idx + 1 else idx - 1
        if (newIdx !in list.indices) return
        val item = list.removeAt(idx)
        list.add(newIdx, item)
        pushSnapshot(s.copy(layers = list))
    }

    fun duplicateLayer(layerId: String) {
        val s = _uiState.value.snapshot
        val target = s.layers.firstOrNull { it.id == layerId } ?: return
        val newId = "dup_${UUID.randomUUID().toString().take(8)}"
        val copy: EditorLayer = when (target) {
            is EditorLayer.TextLayer -> target.copy(id = newId, offsetX = target.offsetX + 0.05f, offsetY = target.offsetY + 0.05f)
            is EditorLayer.EmojiLayer -> target.copy(id = newId, offsetX = target.offsetX + 0.05f, offsetY = target.offsetY + 0.05f)
        }
        pushSnapshot(s.copy(layers = s.layers + copy))
        _uiState.update { it.copy(selectedLayerId = newId) }
    }

    fun deleteLayer(layerId: String) {
        val s = _uiState.value.snapshot
        pushSnapshot(s.copy(layers = s.layers.filterNot { it.id == layerId }))
        _uiState.update { it.copy(selectedLayerId = null) }
    }

    private fun renderPreview() {
        renderJob?.cancel()
        val snapshot = _uiState.value.snapshot
        val base = baseBitmap
        val bgProcessed = bgRemovedBitmap
        renderJob = viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                StickerBitmapEngine.composeSticker(
                    context = getApplication(),
                    baseBitmap = base,
                    processedBase = bgProcessed,
                    snapshot = snapshot,
                    outputSize = StickerBitmapEngine.STICKER_SIZE
                )
            }
            _uiState.update {
                it.copy(previewBitmap = rendered, isProcessingBg = false)
            }
        }
    }

    fun saveStickerToLibrary(
        repository: StickerRepository,
        name: String,
        category: String,
        emoji: String,
        savePngCopy: Boolean,
        targetPackId: String?,
        onSaved: (StickerEntity) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val bmp = withContext(Dispatchers.Default) {
                    StickerBitmapEngine.composeSticker(
                        context = getApplication(),
                        baseBitmap = baseBitmap,
                        processedBase = bgRemovedBitmap,
                        snapshot = _uiState.value.snapshot,
                        outputSize = StickerBitmapEngine.STICKER_SIZE
                    )
                }
                val saved = repository.saveSticker(
                    bitmap = bmp,
                    name = name,
                    category = category,
                    emoji = emoji,
                    isAiGenerated = false,
                    savePngCopy = savePngCopy,
                    targetPackId = targetPackId
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        estimatedWebpBytes = saved.fileSizeBytes.toInt()
                    )
                }
                onSaved(saved)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                onError(e.localizedMessage ?: "Failed to save sticker.")
            }
        }
    }

    fun exportDirectToUri(
        repository: StickerRepository,
        asWebp: Boolean,
        targetUri: Uri,
        onDone: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val bmp = withContext(Dispatchers.Default) {
                StickerBitmapEngine.composeSticker(
                    context = getApplication(),
                    baseBitmap = baseBitmap,
                    processedBase = bgRemovedBitmap,
                    snapshot = _uiState.value.snapshot,
                    outputSize = StickerBitmapEngine.STICKER_SIZE
                )
            }
            repository.exportBitmapToUri(bmp, asWebp, targetUri)
                .onSuccess { bytes ->
                    _uiState.update { it.copy(isSaving = false) }
                    val label = if (asWebp) "WebP (${StickerBitmapEngine.formatBytes(bytes)})" else "PNG"
                    onDone("Exported 512×512 $label")
                }
                .onFailure {
                    _uiState.update { it.copy(isSaving = false) }
                    onError(it.localizedMessage ?: "Export failed.")
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(lastError = null) }
    }
}
