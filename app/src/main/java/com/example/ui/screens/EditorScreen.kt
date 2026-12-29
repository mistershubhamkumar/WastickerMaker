package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CropShape
import com.example.data.model.EditorLayer
import com.example.data.model.StickerCategory
import com.example.data.model.StickerFont
import com.example.data.model.StrokePoint
import com.example.data.model.TextGradientPresets
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.CheckerboardBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioBackdrop
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.StudioViewModel

private enum class EditorTool(val label: String, val icon: ImageVector) {
    PHOTO("Photo", Icons.Rounded.Crop),
    CUTOUT("Cutout", Icons.Rounded.AutoFixHigh),
    TEXT("Text", Icons.Rounded.TextFields),
    EMOJI("Emoji", Icons.Rounded.EmojiEmotions),
    DRAW("Draw", Icons.Rounded.Brush),
    LAYERS("Layers", Icons.Rounded.Layers)
}

private val EditorColors = listOf(
    0xFFFFFFFFL, 0xFF14102AL, 0xFFFF3D81L, 0xFF7C4DFFL,
    0xFF00E5FFL, 0xFFFFD54FL, 0xFF25D366L, 0xFFFF5252L,
    0xFFFF7043L, 0xFFAB47BCL
)

private val EditorEmojis = listOf(
    "😂", "🤣", "😍", "🥰", "😘", "😎", "🤩", "🥳", "😭", "😡",
    "😱", "🤯", "🥺", "🤗", "😴", "🤪", "🔥", "❤️", "💖", "💯",
    "✨", "🎉", "👏", "🙌", "👍", "👎", "🙏", "💪", "✌️", "🤝",
    "🐱", "🐶", "🐼", "🦄", "👑", "💎", "🍕", "☕", "🌟", "⚡"
)

@Composable
fun EditorScreen(
    editorViewModel: EditorViewModel,
    studioViewModel: StudioViewModel,
    onBack: () -> Unit,
    onSavedSuccess: () -> Unit
) {
    val state by editorViewModel.uiState.collectAsStateWithLifecycle()
    val pendingBitmap by studioViewModel.pendingEditorBitmap.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()

    var activeTool by remember { mutableStateOf(EditorTool.PHOTO) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var newTextDraft by remember { mutableStateOf("") }
    var newTextFont by remember { mutableStateOf(StickerFont.BANGERS) }
    var saveName by remember { mutableStateOf("My Sticker") }
    var saveCategory by remember { mutableStateOf(StickerCategory.PERSONAL) }
    var saveEmoji by remember { mutableStateOf("😊") }
    var savePngCopy by remember { mutableStateOf(true) }
    var savePackId by remember { mutableStateOf<String?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val activeStrokePoints = remember { mutableStateListOf<StrokePoint>() }

    LaunchedEffect(pendingBitmap) {
        val bmp = pendingBitmap
        if (bmp != null) {
            editorViewModel.setInitialBitmap(bmp)
            studioViewModel.setPendingEditorBitmap(null)
        }
    }

    LaunchedEffect(activeTool) {
        editorViewModel.setDrawMode(activeTool == EditorTool.DRAW, state.isEraserBrush)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) editorViewModel.loadImageFromUri(uri)
    }

    val exportWebpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        if (uri != null) {
            editorViewModel.exportDirectToUri(
                repository = studioViewModel.repository,
                asWebp = true,
                targetUri = uri,
                onDone = { studioViewModel.emitToast(it) },
                onError = { studioViewModel.emitToast(it, isError = true) }
            )
        }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            editorViewModel.exportDirectToUri(
                repository = studioViewModel.repository,
                asWebp = false,
                targetUri = uri,
                onDone = { studioViewModel.emitToast(it) },
                onError = { studioViewModel.emitToast(it, isError = true) }
            )
        }
    }

    StudioBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Editor Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Sticker Editor",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = { editorViewModel.undo() },
                    enabled = state.canUndo,
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(
                    onClick = { editorViewModel.redo() },
                    enabled = state.canRedo,
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                IconButton(
                    onClick = { showPreviewDialog = true },
                    modifier = Modifier.testTag("editor_preview_button")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = "Live 512x512 Preview")
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioEmerald,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(40.dp)
                        .clickable {
                            savePackId = packs.firstOrNull()?.pack?.id
                            showSaveDialog = true
                        }
                        .testTag("editor_save_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Save Sticker", tint = Color(0xFF042611), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFF042611))
                    }
                }
            }

            // Main Checkerboard Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                CheckerboardBox(
                    cellSize = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(state.drawMode, state.selectedLayerId, canvasSize) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    if (state.drawMode && canvasSize.width > 0 && canvasSize.height > 0) {
                                        activeStrokePoints.clear()
                                        activeStrokePoints.add(
                                            StrokePoint(
                                                (pos.x / canvasSize.width).coerceIn(0f, 1f),
                                                (pos.y / canvasSize.height).coerceIn(0f, 1f)
                                            )
                                        )
                                    } else {
                                        editorViewModel.recordUndoCheckpoint()
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectDragGestures
                                    if (state.drawMode) {
                                        activeStrokePoints.add(
                                            StrokePoint(
                                                (change.position.x / canvasSize.width).coerceIn(0f, 1f),
                                                (change.position.y / canvasSize.height).coerceIn(0f, 1f)
                                            )
                                        )
                                    } else {
                                        editorViewModel.dragLayer(
                                            layerId = state.selectedLayerId,
                                            dxNorm = dragAmount.x / canvasSize.width.toFloat(),
                                            dyNorm = dragAmount.y / canvasSize.height.toFloat()
                                        )
                                    }
                                },
                                onDragEnd = {
                                    if (state.drawMode && activeStrokePoints.isNotEmpty()) {
                                        editorViewModel.addStroke(activeStrokePoints.toList())
                                        activeStrokePoints.clear()
                                    }
                                }
                            )
                        }
                ) {
                    val preview = state.previewBitmap
                    if (preview != null) {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = "Sticker editor live canvas",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (state.drawMode && activeStrokePoints.isNotEmpty()) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePath = androidx.compose.ui.graphics.Path()
                            val first = activeStrokePoints.first()
                            strokePath.moveTo(first.x * size.width, first.y * size.height)
                            for (i in 1 until activeStrokePoints.size) {
                                val pt = activeStrokePoints[i]
                                strokePath.lineTo(pt.x * size.width, pt.y * size.height)
                            }
                            drawPath(
                                path = strokePath,
                                color = if (state.isEraserBrush) Color.White.copy(alpha = 0.55f) else Color(state.brushColorArgb),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = state.brushSizePx * (size.width / 512f),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        }
                    }
                    if (!state.hasBaseImage && state.snapshot.layers.isEmpty() && state.snapshot.strokes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Upload photo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Tap to Upload Photo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Or add text, emojis & drawings below",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Active layer pill hint
                    val selectedLayer = state.snapshot.layers.firstOrNull { it.id == state.selectedLayerId }
                    if (state.drawMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                if (state.isEraserBrush) "Eraser Active — Drag to erase" else "Brush Active — Drag to draw",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    } else if (selectedLayer != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioViolet.copy(alpha = 0.85f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "Selected: ${selectedLayer.name} (drag to move)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    if (state.isProcessingBg) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = StudioCyan)
                        }
                    }
                }
            }

            // Active Tool Inspector Panel
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                when (activeTool) {
                    EditorTool.PHOTO -> PhotoToolPanel(
                        snapshot = state.snapshot,
                        onUploadPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSelectCrop = { editorViewModel.setCropShape(it) },
                        onRotate = { editorViewModel.rotateBy(it) },
                        onSetRotation = { editorViewModel.setRotation(it) },
                        onFlipH = { editorViewModel.flipHorizontal() },
                        onFlipV = { editorViewModel.flipVertical() },
                        onSetScale = { editorViewModel.setBaseScale(it) }
                    )

                    EditorTool.CUTOUT -> CutoutToolPanel(
                        snapshot = state.snapshot,
                        onToggleBgRemove = { editorViewModel.toggleRemoveBackground(it) },
                        onSetTolerance = { editorViewModel.setBgTolerance(it) },
                        onSetBorder = { editorViewModel.setWhiteBorderWidth(it) }
                    )

                    EditorTool.TEXT -> TextToolPanel(
                        layers = state.snapshot.layers.filterIsInstance<EditorLayer.TextLayer>(),
                        selectedLayerId = state.selectedLayerId,
                        onAddText = {
                            newTextDraft = ""
                            showAddTextDialog = true
                        },
                        onSelectLayer = { editorViewModel.selectLayer(it) },
                        onUpdateLayer = { id, fn -> editorViewModel.updateTextLayer(id, fn) }
                    )

                    EditorTool.EMOJI -> EmojiToolPanel(
                        selectedEmoji = state.snapshot.layers.firstOrNull {
                            it.id == state.selectedLayerId && it is EditorLayer.EmojiLayer
                        } as? EditorLayer.EmojiLayer,
                        onAddEmoji = { editorViewModel.addEmojiLayer(it) },
                        onScaleRotate = { id, scale, rot ->
                            editorViewModel.updateLayerScaleAndRotation(id, scale, rot)
                        }
                    )

                    EditorTool.DRAW -> DrawToolPanel(
                        isEraser = state.isEraserBrush,
                        brushColor = state.brushColorArgb,
                        brushSize = state.brushSizePx,
                        onToggleEraser = { editorViewModel.setDrawMode(true, it) },
                        onPickColor = { editorViewModel.setBrushColor(it) },
                        onSetSize = { editorViewModel.setBrushSize(it) },
                        onClearStrokes = { editorViewModel.clearStrokes() }
                    )

                    EditorTool.LAYERS -> LayersToolPanel(
                        layers = state.snapshot.layers,
                        selectedId = state.selectedLayerId,
                        onSelect = { editorViewModel.selectLayer(it) },
                        onToggleVis = { editorViewModel.toggleLayerVisibility(it) },
                        onMoveUp = { editorViewModel.moveLayer(it, true) },
                        onMoveDown = { editorViewModel.moveLayer(it, false) },
                        onDuplicate = { editorViewModel.duplicateLayer(it) },
                        onDelete = { editorViewModel.deleteLayer(it) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom Tool Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorTool.entries.forEach { tool ->
                    val selected = tool == activeTool
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (selected) BorderStroke(1.2.dp, StudioCyan) else null,
                        modifier = Modifier
                            .height(50.dp)
                            .clickable { activeTool = tool }
                            .testTag("editor_tool_${tool.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                tool.icon,
                                contentDescription = tool.label,
                                tint = if (selected) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                tool.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Text Layer Dialog
    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Add Text Layer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newTextDraft,
                        onValueChange = { newTextDraft = it },
                        label = { Text("Sticker Text") },
                        placeholder = { Text("e.g., OH NO!") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StickerFont.entries) { font ->
                            val active = font == newTextFont
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { newTextFont = font }
                            ) {
                                Text(
                                    font.label,
                                    fontFamily = FontFamily(Font(font.fontResId)),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    editorViewModel.addTextLayer(newTextDraft, font = newTextFont)
                    showAddTextDialog = false
                }) { Text("Add Layer") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Live 512x512 Preview Dialog
    if (showPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            title = { Text("Live 512×512 Preview") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CheckerboardBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp)),
                        cellSize = 12.dp
                    ) {
                        state.previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Sticker preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Output: 512×512 px • Transparent WebP • Auto-compressed ≤ 100 KB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPreviewDialog = false }) { Text("Close") }
            }
        )
    }

    // Save & Export Sheet Dialog
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) showSaveDialog = false },
            title = { Text("Save & Export Sticker") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        OutlinedTextField(
                            value = saveName,
                            onValueChange = { saveName = it },
                            label = { Text("Sticker Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Category", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StickerCategory.entries) { cat ->
                                val active = cat == saveCategory
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        saveCategory = cat
                                        saveEmoji = cat.emoji
                                    }
                                ) {
                                    Text(
                                        "${cat.emoji} ${cat.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (packs.isNotEmpty()) {
                        item {
                            Text("Assign to Pack (Optional)", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(packs) { pw ->
                                    val active = savePackId == pw.pack.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable {
                                            savePackId = if (active) null else pw.pack.id
                                        }
                                    ) {
                                        Text(
                                            pw.pack.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Also keep PNG copy", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = savePngCopy, onCheckedChange = { savePngCopy = it })
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportPngLauncher.launch("${saveName.replace(" ", "_")}.png") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG")
                            }
                            OutlinedButton(
                                onClick = { exportWebpLauncher.launch("${saveName.replace(" ", "_")}.webp") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WebP")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                GradientActionButton(
                    text = if (state.isSaving) "Saving..." else "Save Sticker",
                    enabled = !state.isSaving,
                    onClick = {
                        editorViewModel.saveStickerToLibrary(
                            repository = studioViewModel.repository,
                            name = saveName,
                            category = saveCategory.label,
                            emoji = saveEmoji,
                            savePngCopy = savePngCopy,
                            targetPackId = savePackId,
                            onSaved = { saved ->
                                studioViewModel.refreshStorageStats()
                                studioViewModel.emitToast(
                                    "Saved \"${saved.name}\" (${StickerBitmapEngine.formatBytes(saved.fileSizeBytes)})"
                                )
                                showSaveDialog = false
                                onSavedSuccess()
                            },
                            onError = { err ->
                                studioViewModel.emitToast(err, isError = true)
                            }
                        )
                    }
                )
            },
            dismissButton = {
                TextButton(enabled = !state.isSaving, onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PhotoToolPanel(
    snapshot: com.example.data.model.EditorSnapshot,
    onUploadPhoto: () -> Unit,
    onSelectCrop: (CropShape) -> Unit,
    onRotate: (Float) -> Unit,
    onSetRotation: (Float) -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onSetScale: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onUploadPhoto,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Photo")
            }
            IconButton(onClick = { onRotate(-90f) }) {
                Icon(Icons.Rounded.Rotate90DegreesCcw, contentDescription = "Rotate left 90")
            }
            IconButton(onClick = { onRotate(90f) }) {
                Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = "Rotate right 90")
            }
            IconButton(onClick = onFlipH) {
                Icon(Icons.Rounded.Flip, contentDescription = "Flip Horizontal")
            }
            TextButton(onClick = onFlipV, modifier = Modifier.height(48.dp)) {
                Text("Flip V", style = MaterialTheme.typography.labelMedium)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CropShape.entries) { shape ->
                val active = shape == snapshot.cropShape
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { onSelectCrop(shape) }
                ) {
                    Text(
                        shape.label,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Size", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
            Slider(
                value = snapshot.baseScale,
                onValueChange = onSetScale,
                valueRange = 0.4f..2.2f,
                modifier = Modifier.weight(1f)
            )
            Text("Rot", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(26.dp))
            Slider(
                value = snapshot.baseRotationDeg,
                onValueChange = onSetRotation,
                valueRange = -180f..180f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CutoutToolPanel(
    snapshot: com.example.data.model.EditorSnapshot,
    onToggleBgRemove: (Boolean) -> Unit,
    onSetTolerance: (Float) -> Unit,
    onSetBorder: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Smart Background Removal", style = MaterialTheme.typography.titleSmall)
            Switch(checked = snapshot.removeBgEnabled, onCheckedChange = onToggleBgRemove)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Cutout Strength", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(102.dp))
            Slider(
                value = snapshot.bgTolerance,
                onValueChange = onSetTolerance,
                valueRange = 0.08f..0.60f,
                enabled = snapshot.removeBgEnabled,
                modifier = Modifier.weight(1f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("White Border", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(102.dp))
            Slider(
                value = snapshot.whiteBorderWidth,
                onValueChange = onSetBorder,
                valueRange = 0f..24f,
                modifier = Modifier.weight(1f)
            )
            Text("${snapshot.whiteBorderWidth.toInt()}px", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TextToolPanel(
    layers: List<EditorLayer.TextLayer>,
    selectedLayerId: String?,
    onAddText: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onUpdateLayer: (String, (EditorLayer.TextLayer) -> EditorLayer.TextLayer) -> Unit
) {
    val selected = layers.firstOrNull { it.id == selectedLayerId } ?: layers.lastOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddText,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Text")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(layers) { l ->
                    val active = l.id == selected?.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { onSelectLayer(l.id) }
                    ) {
                        Text(l.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                    }
                }
            }
        }

        if (selected != null) {
            // Fonts
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(StickerFont.entries) { font ->
                    val active = font == selected.font
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            onUpdateLayer(selected.id) { it.copy(font = font) }
                        }
                    ) {
                        Text(
                            font.label,
                            fontFamily = FontFamily(Font(font.fontResId)),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            // Gradients & Solid Colors
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(TextGradientPresets) { preset ->
                    val active = selected.gradientId == preset.id
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (preset.startColor != null && preset.endColor != null)
                                    Brush.linearGradient(listOf(Color(preset.startColor), Color(preset.endColor)))
                                else Brush.linearGradient(listOf(Color.White, Color(0xFFB3ADD1)))
                            )
                            .border(if (active) 2.5.dp else 1.dp, if (active) StudioCyan else Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable {
                                onUpdateLayer(selected.id) { it.copy(gradientId = preset.id) }
                            }
                    )
                }
                items(EditorColors) { argb ->
                    val active = selected.gradientId == "none" && selected.colorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (active) 2.5.dp else 1.dp, if (active) StudioCyan else Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable {
                                onUpdateLayer(selected.id) { it.copy(colorArgb = argb, gradientId = "none") }
                            }
                    )
                }
            }
            // Outline + Shadow + Size
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Outline", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = selected.outlineWidth,
                    onValueChange = { w -> onUpdateLayer(selected.id) { it.copy(outlineWidth = w) } },
                    valueRange = 0f..18f,
                    modifier = Modifier.weight(1f)
                )
                Text("Shadow", style = MaterialTheme.typography.labelSmall)
                Switch(
                    checked = selected.hasShadow,
                    onCheckedChange = { sh -> onUpdateLayer(selected.id) { it.copy(hasShadow = sh) } }
                )
            }
        }
    }
}

@Composable
private fun EmojiToolPanel(
    selectedEmoji: EditorLayer.EmojiLayer?,
    onAddEmoji: (String) -> Unit,
    onScaleRotate: (String, Float, Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(40.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(EditorEmojis) { em ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAddEmoji(em) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(em, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        if (selectedEmoji != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Size", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = selectedEmoji.scale,
                    onValueChange = { onScaleRotate(selectedEmoji.id, it, selectedEmoji.rotationDeg) },
                    valueRange = 0.4f..2.5f,
                    modifier = Modifier.weight(1f)
                )
                Text("Tilt", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = selectedEmoji.rotationDeg,
                    onValueChange = { onScaleRotate(selectedEmoji.id, selectedEmoji.scale, it) },
                    valueRange = -180f..180f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DrawToolPanel(
    isEraser: Boolean,
    brushColor: Long,
    brushSize: Float,
    onToggleEraser: (Boolean) -> Unit,
    onPickColor: (Long) -> Unit,
    onSetSize: (Float) -> Unit,
    onClearStrokes: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (!isEraser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleEraser(false) }
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("Brush", style = MaterialTheme.typography.labelLarge)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isEraser) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleEraser(true) }
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("Eraser", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClearStrokes, modifier = Modifier.height(48.dp)) {
                Text("Clear")
            }
        }
        if (!isEraser) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EditorColors) { argb ->
                    val active = brushColor == argb
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (active) 2.5.dp else 1.dp, if (active) StudioCyan else Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable { onPickColor(argb) }
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Brush Size", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(72.dp))
            Slider(value = brushSize, onValueChange = onSetSize, valueRange = 4f..42f, modifier = Modifier.weight(1f))
            Text("${brushSize.toInt()}px", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun LayersToolPanel(
    layers: List<EditorLayer>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onToggleVis: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    if (layers.isEmpty()) {
        Text(
            "No overlay layers yet. Add text or emojis to reorder, hide, duplicate, or delete them here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }
    LazyColumn(
        modifier = Modifier.height(132.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(layers.reversed(), key = { it.id }) { layer ->
            val selected = layer.id == selectedId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .clickable { onSelect(layer.id) }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    layer.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onToggleVis(layer.id) }) {
                    Icon(
                        if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle layer visibility",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { onMoveUp(layer.id) }) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move layer up", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onMoveDown(layer.id) }) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move layer down", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDuplicate(layer.id) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate layer", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDelete(layer.id) }) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete layer",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
