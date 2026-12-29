package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.StickerEntity
import com.example.data.model.StickerCategory
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun MyStickersScreen(
    studioViewModel: StudioViewModel,
    onCreateNewSticker: () -> Unit,
    onEditSticker: (StickerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val allStickers by studioViewModel.stickers.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()
    val categoryFilter by studioViewModel.selectedCategoryFilter.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedSticker by remember { mutableStateOf<StickerEntity?>(null) }
    var pendingExportSticker by remember { mutableStateOf<StickerEntity?>(null) }
    var showAssignPackFor by remember { mutableStateOf<StickerEntity?>(null) }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            studioViewModel.importSticker(
                uri = uri,
                name = "Imported ${allStickers.size + 1}",
                category = categoryFilter ?: StickerCategory.PERSONAL.label
            )
        }
    }

    val exportWebpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        val s = pendingExportSticker
        if (uri != null && s != null) {
            studioViewModel.exportStickerFile(s.webpPath, uri, "WebP")
        }
        pendingExportSticker = null
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val s = pendingExportSticker
        if (uri != null && s?.pngPath != null) {
            studioViewModel.exportStickerFile(s.pngPath, uri, "PNG")
        }
        pendingExportSticker = null
    }

    val filtered = remember(allStickers, categoryFilter, searchQuery) {
        allStickers.filter { s ->
            val matchesCat = categoryFilter == null || s.category.equals(categoryFilter, ignoreCase = true)
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() || s.name.lowercase().contains(q) || s.category.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "My Stickers",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "${filtered.size} of ${allStickers.size} saved locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        importPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = "Import", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import")
                }
                Button(
                    onClick = onCreateNewSticker,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search stickers...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stickers_search_input")
        )

        // Category Filter Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val active = categoryFilter == null
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = if (active) BorderStroke(1.dp, StudioCyan) else null,
                    modifier = Modifier.clickable { studioViewModel.setCategoryFilter(null) }
                ) {
                    Text(
                        "All",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
            items(StickerCategory.entries) { cat ->
                val active = categoryFilter.equals(cat.label, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) cat.accentColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = if (active) BorderStroke(1.dp, cat.accentColor) else null,
                    modifier = Modifier.clickable {
                        studioViewModel.setCategoryFilter(if (active) null else cat.label)
                    }
                ) {
                    Text(
                        "${cat.emoji} ${cat.label}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            StudioEmptyState(
                title = if (allStickers.isEmpty()) "Your Sticker Library is Empty" else "No Matches Found",
                subtitle = "Create a custom sticker in the editor, import from your gallery, or generate one with AI.",
                actionText = "Create Sticker",
                onAction = onCreateNewSticker
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }) { sticker ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedSticker = sticker },
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LocalStickerThumbnail(
                                filePath = sticker.webpPath,
                                contentDescription = sticker.name,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                sticker.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${sticker.width}×${sticker.height} • ${StickerBitmapEngine.formatBytes(sticker.fileSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // Sticker Detail Actions Dialog
    selectedSticker?.let { stk ->
        AlertDialog(
            onDismissRequest = { selectedSticker = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stk.emoji)
                    Text(stk.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    LocalStickerThumbnail(
                        filePath = stk.webpPath,
                        contentDescription = stk.name,
                        modifier = Modifier.size(168.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(text = stk.category, color = StudioCyan)
                        StatusBadge(
                            text = if (stk.fileSizeBytes <= StickerBitmapEngine.MAX_STICKER_BYTES) "WA VALID" else ">100KB",
                            color = StudioEmerald
                        )
                    }
                    Text(
                        "${stk.width}×${stk.height} px WebP • ${StickerBitmapEngine.formatBytes(stk.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                selectedSticker = null
                                onEditSticker(stk)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = {
                                selectedSticker = null
                                showAssignPackFor = stk
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LibraryAdd, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Pack")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pendingExportSticker = stk
                                exportWebpLauncher.launch("${stk.name.replace(" ", "_")}.webp")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WebP")
                        }
                        if (stk.pngPath != null) {
                            OutlinedButton(
                                onClick = {
                                    pendingExportSticker = stk
                                    exportPngLauncher.launch("${stk.name.replace(" ", "_")}.png")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSticker = null }) { Text("Close") }
            },
            dismissButton = {
                IconButton(onClick = {
                    studioViewModel.deleteSticker(stk)
                    selectedSticker = null
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete sticker", tint = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    // Assign Sticker to Pack Picker Dialog
    showAssignPackFor?.let { stk ->
        AlertDialog(
            onDismissRequest = { showAssignPackFor = null },
            title = { Text("Add \"${stk.name}\" to Pack") },
            text = {
                if (packs.isEmpty()) {
                    Text("No packs yet. Create your first sticker pack in the Packs tab!")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        packs.forEach { pw ->
                            val alreadyIn = pw.stickers.any { it.id == stk.id }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (alreadyIn) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!alreadyIn) {
                                            studioViewModel.addStickerToPack(pw.pack.id, stk.id, pw.pack.name)
                                        }
                                        showAssignPackFor = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pw.pack.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${pw.stickers.size} / 30 stickers", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(if (alreadyIn) "Added" else "+ Add", color = StudioEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssignPackFor = null }) { Text("Done") }
            }
        )
    }
}
