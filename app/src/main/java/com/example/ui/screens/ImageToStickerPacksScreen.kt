package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.BatchCropConfig
import com.example.data.model.BatchItemStatus
import com.example.data.model.BulkCropMode
import com.example.data.model.StickerCategory
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.CheckerboardBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioBackdrop
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.BatchConverterUiState
import com.example.ui.viewmodel.BatchConverterViewModel
import com.example.ui.viewmodel.BatchStep
import com.example.ui.viewmodel.PackDestinationMode
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun ImageToStickerPacksScreen(
    batchViewModel: BatchConverterViewModel,
    studioViewModel: StudioViewModel,
    onBack: () -> Unit,
    onOpenPackDetail: (String) -> Unit
) {
    val state by batchViewModel.uiState.collectAsStateWithLifecycle()
    val existingPacks by studioViewModel.packs.collectAsStateWithLifecycle()
    var showHowItWorks by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) batchViewModel.addPickedUris(uris)
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) batchViewModel.setCustomCoverUri(uri)
    }

    StudioBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        when (state.step) {
                            BatchStep.DESTINATION -> batchViewModel.setStep(BatchStep.SELECT_AND_PROCESS)
                            BatchStep.SELECT_AND_PROCESS -> batchViewModel.setStep(BatchStep.INTRO)
                            BatchStep.CONVERTING -> batchViewModel.cancelConversion()
                            else -> onBack()
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (state.step) {
                            BatchStep.INTRO -> "Image to Sticker Packs"
                            BatchStep.SELECT_AND_PROCESS -> "Select & Process"
                            BatchStep.DESTINATION -> "Choose Destination"
                            BatchStep.CONVERTING -> "Converting Images"
                            BatchStep.COMPLETED -> "Conversion Complete"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.step == BatchStep.SELECT_AND_PROCESS) {
                        Text(
                            "${state.selectedCount} selected • Offline 512×512 WebP",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                    }
                }
                if (state.step == BatchStep.SELECT_AND_PROCESS) {
                    TextButton(
                        onClick = {
                            multiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text("+ Add")
                    }
                }
            }

            // Inline error banner
            state.errorBanner?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioError.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, StudioError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = StudioError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = { batchViewModel.clearError() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = state.step,
                modifier = Modifier.weight(1f),
                label = "batch_step"
            ) { step ->
                when (step) {
                    BatchStep.INTRO -> IntroStep(
                        onSelectImages = {
                            multiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onHowItWorks = { showHowItWorks = true }
                    )

                    BatchStep.SELECT_AND_PROCESS -> SelectAndProcessStep(
                        state = state,
                        onToggleSelect = { batchViewModel.toggleSelect(it) },
                        onSelectAll = { batchViewModel.selectAll(it) },
                        onRemove = { batchViewModel.removeItem(it) },
                        onPreview = { batchViewModel.renderPreviewFor(it) },
                        onCropMode = { batchViewModel.setCropMode(it) },
                        onRemoveBg = { batchViewModel.setRemoveBg(it) },
                        onBgTolerance = { batchViewModel.setBgTolerance(it) },
                        onWhiteBorder = { batchViewModel.setAddWhiteBorder(it) },
                        onBorderWidth = { batchViewModel.setBorderWidth(it) },
                        onCategory = { batchViewModel.setCategory(it) },
                        onAddMore = {
                            multiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onNext = {
                            if (state.selectedCount == 0) {
                                studioViewModel.emitToast("Select at least one image first.", isError = true)
                            } else {
                                batchViewModel.setStep(BatchStep.DESTINATION)
                            }
                        }
                    )

                    BatchStep.DESTINATION -> DestinationStep(
                        state = state,
                        existingPacks = existingPacks,
                        onMode = { batchViewModel.setDestinationMode(it) },
                        onNewPackName = { batchViewModel.setNewPackName(it) },
                        onNewPublisher = { batchViewModel.setNewPackPublisher(it) },
                        onPickCoverItem = { batchViewModel.setCoverItem(it) },
                        onPickCustomCover = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onToggleExistingPack = { batchViewModel.toggleExistingPack(it) },
                        onStartConvert = {
                            batchViewModel.startConversion(
                                repository = studioViewModel.repository,
                                existingPacks = existingPacks,
                                retryOnlyFailed = false,
                                onComplete = { studioViewModel.refreshStorageStats() }
                            )
                        }
                    )

                    BatchStep.CONVERTING -> ConvertingStep(
                        state = state,
                        onCancel = { batchViewModel.cancelConversion() }
                    )

                    BatchStep.COMPLETED -> CompletedStep(
                        state = state,
                        existingPacks = existingPacks,
                        onRetryFailed = {
                            batchViewModel.startConversion(
                                repository = studioViewModel.repository,
                                existingPacks = existingPacks,
                                retryOnlyFailed = true,
                                onComplete = { studioViewModel.refreshStorageStats() }
                            )
                        },
                        onOpenPack = { packId -> onOpenPackDetail(packId) },
                        onAddToWhatsApp = { pw -> studioViewModel.addPackToWhatsApp(pw) },
                        onDone = {
                            batchViewModel.reset()
                            onBack()
                        }
                    )
                }
            }
        }
    }

    // Live Processed Sticker Preview & Manual Crop Dialog
    if (state.previewItemId != null) {
        val item = state.items.firstOrNull { it.id == state.previewItemId }
        if (item != null) {
            var zoom by remember(item.id) { mutableStateOf(item.cropConfig.zoom) }
            var panX by remember(item.id) { mutableStateOf(item.cropConfig.panX) }
            var panY by remember(item.id) { mutableStateOf(item.cropConfig.panY) }
            var rot by remember(item.id) { mutableStateOf(item.cropConfig.rotationDeg) }

            AlertDialog(
                onDismissRequest = { batchViewModel.dismissPreview() },
                title = { Text("Sticker Preview") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CheckerboardBox(
                            cellSize = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            if (state.isPreviewLoading) {
                                CircularProgressIndicator(
                                    color = StudioCyan,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                state.previewBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Processed sticker preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        Text(
                            "512×512 px • Transparent WebP • ${item.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.cropMode == BulkCropMode.MANUAL_CROP) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Zoom", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                Slider(
                                    value = zoom,
                                    onValueChange = { zoom = it },
                                    onValueChangeFinished = {
                                        batchViewModel.updateItemCrop(item.id, BatchCropConfig(zoom, panX, panY, rot))
                                    },
                                    valueRange = 0.7f..2.5f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Pan X", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                Slider(
                                    value = panX,
                                    onValueChange = { panX = it },
                                    onValueChangeFinished = {
                                        batchViewModel.updateItemCrop(item.id, BatchCropConfig(zoom, panX, panY, rot))
                                    },
                                    valueRange = -1f..1f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Pan Y", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                Slider(
                                    value = panY,
                                    onValueChange = { panY = it },
                                    onValueChangeFinished = {
                                        batchViewModel.updateItemCrop(item.id, BatchCropConfig(zoom, panX, panY, rot))
                                    },
                                    valueRange = -1f..1f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Tilt", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                Slider(
                                    value = rot,
                                    onValueChange = { rot = it },
                                    onValueChangeFinished = {
                                        batchViewModel.updateItemCrop(item.id, BatchCropConfig(zoom, panX, panY, rot))
                                    },
                                    valueRange = -180f..180f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { batchViewModel.dismissPreview() }) { Text("Done") }
                }
            )
        }
    }

    if (showHowItWorks) {
        AlertDialog(
            onDismissRequest = { showHowItWorks = false },
            title = { Text("How Image to Sticker Packs Works") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Select up to 30 JPG, PNG, or WebP photos from your phone gallery using the zero-permission Photo Picker.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Choose Auto Square, Manual Crop, or Fit Transparent, plus optional background removal and custom white die-cut border. Works 100% offline — no Gemini API needed!", style = MaterialTheme.typography.bodySmall)
                    Text("3. Create a brand new sticker pack or add directly into one or more existing packs with automatic duplicate detection.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Convert all images to compressed 512×512 WebP (≤ 100 KB) and add directly to WhatsApp.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showHowItWorks = false }) { Text("Got It") }
            }
        )
    }
}

@Composable
private fun IntroStep(
    onSelectImages: () -> Unit,
    onHowItWorks: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(
                        Brush.linearGradient(listOf(StudioViolet, StudioMagenta, StudioBlue))
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AutoAwesomeMosaic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(68.dp)
                )
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Convert Multiple Images",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "to Sticker Packs",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = StudioMagenta,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Select multiple photos from your gallery and automatically turn them into 512×512 WhatsApp-ready WebP stickers — fast & completely offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureChipCard(Icons.Rounded.Collections, "Multiple Images", Modifier.weight(1f))
                    FeatureChipCard(Icons.Rounded.Crop, "Auto Square Crop", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureChipCard(Icons.Rounded.HighQuality, "512×512 WebP", Modifier.weight(1f))
                    FeatureChipCard(Icons.Rounded.FolderSpecial, "Direct to Packs", Modifier.weight(1f))
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            GradientActionButton(
                text = "Select Images",
                icon = Icons.Rounded.AddPhotoAlternate,
                colors = listOf(StudioViolet, StudioMagenta, StudioBlue),
                onClick = onSelectImages,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("batch_select_images_btn")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onHowItWorks,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("How it works?")
            }
        }
    }
}

@Composable
private fun FeatureChipCard(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = StudioViolet, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SelectAndProcessStep(
    state: BatchConverterUiState,
    onToggleSelect: (String) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onPreview: (String) -> Unit,
    onCropMode: (BulkCropMode) -> Unit,
    onRemoveBg: (Boolean) -> Unit,
    onBgTolerance: (Float) -> Unit,
    onWhiteBorder: (Boolean) -> Unit,
    onBorderWidth: (Float) -> Unit,
    onCategory: (StickerCategory) -> Unit,
    onAddMore: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${state.selectedCount} / ${state.items.size} Selected",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onSelectAll(state.selectedCount < state.items.size) }) {
                            Text(if (state.selectedCount < state.items.size) "Select All" else "Deselect")
                        }
                        TextButton(onClick = onAddMore) {
                            Text("Gallery")
                        }
                    }
                }
            }

            // Image Grid (fixed height container inside LazyColumn for smooth nested scrolling)
            item {
                val rows = (state.items.size + 2) / 3
                val gridHeight = (rows * 116).coerceIn(120, 356).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeight)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (item.selected) 2.dp else 1.dp,
                                    color = if (item.selected) StudioMagenta else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onToggleSelect(item.id) }
                        ) {
                            AsyncImage(
                                model = Uri.parse(item.uriString),
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Check badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (item.selected) StudioViolet else Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.selected) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            // Remove button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable { onRemove(item.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            // Preview badge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .clickable { onPreview(item.id) }
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Rounded.RemoveRedEye, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                    Text("Preview", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Crop & Optimization Options
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Crop & Optimization", style = MaterialTheme.typography.titleMedium)
                        BulkCropMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCropMode(mode) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = state.cropMode == mode, onClick = { onCropMode(mode) })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (state.cropMode == BulkCropMode.MANUAL_CROP) {
                            Text(
                                "Tip: Tap \"Preview\" on any thumbnail above to manually zoom, pan & rotate it.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                    }
                }
            }

            // Cutout & White Border Options
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Background Removal", style = MaterialTheme.typography.titleSmall)
                                Text("Offline smart edge cutout", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = state.removeBg, onCheckedChange = onRemoveBg)
                        }
                        if (state.removeBg) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Strength", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                                Slider(
                                    value = state.bgTolerance,
                                    onValueChange = onBgTolerance,
                                    valueRange = 0.08f..0.52f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("White Sticker Border", style = MaterialTheme.typography.titleSmall)
                                Text("Custom die-cut outline thickness", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = state.addWhiteBorder, onCheckedChange = onWhiteBorder)
                        }
                        if (state.addWhiteBorder) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Thickness", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                                Slider(
                                    value = state.borderWidthPx,
                                    onValueChange = onBorderWidth,
                                    valueRange = 2f..24f,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${state.borderWidthPx.toInt()}px", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Category
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sticker Category", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StickerCategory.entries) { cat ->
                                val active = state.category == cat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { onCategory(cat) }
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
                }
            }
        }

        // Bottom Sticky CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            GradientActionButton(
                text = "Next: Choose Pack (${state.selectedCount})",
                colors = listOf(StudioViolet, StudioMagenta),
                enabled = state.selectedCount > 0,
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("batch_next_destination_btn")
            )
        }
    }
}

@Composable
private fun DestinationStep(
    state: BatchConverterUiState,
    existingPacks: List<com.example.data.db.StickerPackWithStickers>,
    onMode: (PackDestinationMode) -> Unit,
    onNewPackName: (String) -> Unit,
    onNewPublisher: (String) -> Unit,
    onPickCoverItem: (String) -> Unit,
    onPickCustomCover: () -> Unit,
    onToggleExistingPack: (String) -> Unit,
    onStartConvert: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode Switch
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (state.destinationMode == PackDestinationMode.CREATE_NEW)
                            MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (state.destinationMode == PackDestinationMode.CREATE_NEW)
                            BorderStroke(1.5.dp, StudioMagenta) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable { onMode(PackDestinationMode.CREATE_NEW) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Create New Pack", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (state.destinationMode == PackDestinationMode.ADD_EXISTING)
                            MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (state.destinationMode == PackDestinationMode.ADD_EXISTING)
                            BorderStroke(1.5.dp, StudioMagenta) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable { onMode(PackDestinationMode.ADD_EXISTING) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Existing Pack", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (state.destinationMode == PackDestinationMode.CREATE_NEW) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = state.newPackName,
                                onValueChange = onNewPackName,
                                label = { Text("Pack Name") },
                                placeholder = { Text("e.g., Attitude Stickers") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_new_pack_name")
                            )
                            OutlinedTextField(
                                value = state.newPackPublisher,
                                onValueChange = onNewPublisher,
                                label = { Text("Publisher Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Select Pack Cover / Icon", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clickable { onPickCustomCover() }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Custom cover")
                                        }
                                    }
                                }
                                items(state.selectedItems, key = { it.id }) { item ->
                                    val isCover = state.customCoverUri == null && state.selectedCoverItemId == item.id
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                if (isCover) 2.5.dp else 1.dp,
                                                if (isCover) StudioMagenta else Color.White.copy(alpha = 0.2f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onPickCoverItem(item.id) }
                                    ) {
                                        AsyncImage(
                                            model = Uri.parse(item.uriString),
                                            contentDescription = item.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                            Text(
                                "${state.selectedCount} stickers will be created as 512×512 transparent WebP (≤ 100 KB).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (existingPacks.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No existing sticker packs found yet. Switch to \"Create New Pack\" to create your first pack.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(existingPacks, key = { it.pack.id }) { pw ->
                        val selected = pw.pack.id in state.selectedExistingPackIds
                        val remaining = (30 - pw.stickers.size).coerceAtLeast(0)
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { if (remaining > 0) onToggleExistingPack(pw.pack.id) },
                            borderWidth = if (selected) 1.6.dp else 1.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LocalStickerThumbnail(
                                    filePath = pw.pack.trayIconPath ?: pw.stickers.firstOrNull()?.webpPath,
                                    contentDescription = pw.pack.name,
                                    modifier = Modifier.size(54.dp),
                                    showCheckerboard = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pw.pack.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${pw.stickers.size}/30 stickers • $remaining slots available",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (remaining > 0) StudioCyan else StudioError
                                    )
                                }
                                StatusBadge(
                                    text = if (selected) "SELECTED" else if (remaining == 0) "FULL" else "ADD",
                                    color = if (selected) StudioEmerald else if (remaining == 0) StudioError else StudioViolet
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            "Duplicate stickers already inside a selected pack are automatically detected and skipped.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            GradientActionButton(
                text = "Convert to Stickers (${state.selectedCount})",
                colors = listOf(StudioViolet, StudioMagenta, StudioBlue),
                onClick = onStartConvert,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("batch_convert_now_btn")
            )
        }
    }
}

@Composable
private fun ConvertingStep(
    state: BatchConverterUiState,
    onCancel: () -> Unit
) {
    val progress = if (state.totalToProcess > 0) {
        state.processedCount.toFloat() / state.totalToProcess.toFloat()
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Converting to Stickers...",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "${state.processedCount} / ${state.totalToProcess}  (${(progress * 100).toInt()}%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioCyan
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = StudioMagenta,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.selectedItems, key = { it.id }) { item ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = Uri.parse(item.uriString),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            item.errorMessage?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                            }
                        }
                        when (item.status) {
                            BatchItemStatus.QUEUED -> StatusBadge("QUEUED", StudioBlue)
                            BatchItemStatus.PROCESSING -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = StudioCyan)
                            BatchItemStatus.SUCCESS -> StatusBadge(StickerBitmapEngine.formatBytes(item.convertedFileSizeBytes), StudioEmerald)
                            BatchItemStatus.DUPLICATE_SKIPPED -> StatusBadge("DUP SKIP", StudioAmber)
                            BatchItemStatus.FAILED -> StatusBadge("FAILED", StudioError)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun CompletedStep(
    state: BatchConverterUiState,
    existingPacks: List<com.example.data.db.StickerPackWithStickers>,
    onRetryFailed: () -> Unit,
    onOpenPack: (String) -> Unit,
    onAddToWhatsApp: (com.example.data.db.StickerPackWithStickers) -> Unit,
    onDone: () -> Unit
) {
    val firstPackId = state.activePackIds.firstOrNull()
    val firstPack = existingPacks.firstOrNull { it.pack.id == firstPackId }

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(StudioEmerald.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = StudioEmerald, modifier = Modifier.size(54.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Stickers Saved!",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "All converted stickers are validated as 512×512 WebP ≤ 100 KB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStatBox("Selected", "${state.totalToProcess}", StudioBlue, Modifier.weight(1f))
                SummaryStatBox("Converted", "${state.successCount}", StudioEmerald, Modifier.weight(1f))
                SummaryStatBox("Failed", "${state.failedCount}", if (state.failedCount > 0) StudioError else StudioCyan, Modifier.weight(1f))
            }
            if (state.skippedDuplicatesCount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${state.skippedDuplicatesCount} duplicate image(s) skipped to keep your pack clean.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioAmber
                )
            }
        }
        if (state.failedCount > 0) {
            item {
                OutlinedButton(
                    onClick = onRetryFailed,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry ${state.failedCount} Failed Image(s)")
                }
            }
        }
        if (firstPack != null) {
            item {
                WhatsAppActionButton(
                    label = "Add \"${firstPack.pack.name}\" to WhatsApp",
                    isReady = true,
                    onClick = { onAddToWhatsApp(firstPack) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = "Open Sticker Pack",
                    colors = listOf(StudioViolet, StudioMagenta),
                    onClick = { onOpenPack(firstPack.pack.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Back to Home")
            }
        }
    }
}

@Composable
private fun SummaryStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
