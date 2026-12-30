package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.StickerPackEntity
import com.example.data.model.PackSortOrder
import com.example.data.model.StickerCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.StudioViewModel
import com.example.whatsapp.WhatsAppHelper

private enum class PackFilter(val label: String) {
    ALL("All"),
    READY("WA Ready"),
    DRAFT("Needs 3+")
}

@Composable
fun PacksScreen(
    studioViewModel: StudioViewModel,
    onOpenPackDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()
    val defaultPublisher by studioViewModel.defaultPublisher.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PackFilter.ALL) }
    var sortOrder by remember { mutableStateOf(PackSortOrder.RECENT) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPack by remember { mutableStateOf<StickerPackEntity?>(null) }

    var draftName by remember { mutableStateOf("") }
    var draftPublisher by remember { mutableStateOf(defaultPublisher) }
    var draftCategory by remember { mutableStateOf(StickerCategory.PERSONAL) }

    val waStatus = remember(context) { WhatsAppHelper.checkAvailability(context) }

    val filtered = remember(packs, searchQuery, filter, sortOrder) {
        val base = packs.filter { pw ->
            val validation = WhatsAppHelper.validatePack(pw)
            val matchesFilter = when (filter) {
                PackFilter.ALL -> true
                PackFilter.READY -> validation.isValidForWhatsApp
                PackFilter.DRAFT -> !validation.isValidForWhatsApp
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                pw.pack.name.lowercase().contains(q) ||
                pw.pack.publisher.lowercase().contains(q) ||
                pw.pack.category.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        when (sortOrder) {
            PackSortOrder.RECENT -> base.sortedByDescending { it.pack.updatedAt }
            PackSortOrder.NAME_ASC -> base.sortedBy { it.pack.name.lowercase() }
            PackSortOrder.COUNT_DESC -> base.sortedByDescending { it.stickers.size }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    strings.myPacks,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    if (waStatus.isAnyInstalled) "WhatsApp detected • Direct import active"
                    else "WhatsApp not detected on this device",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (waStatus.isAnyInstalled) StudioEmerald else StudioAmber
                )
            }
            Button(
                onClick = {
                    draftName = ""
                    draftPublisher = defaultPublisher
                    draftCategory = StickerCategory.PERSONAL
                    showCreateDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("create_pack_button")
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Pack")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search packs by name or category...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PackFilter.entries.forEach { f ->
                val active = filter == f
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = if (active) BorderStroke(1.dp, StudioCyan) else null,
                    modifier = Modifier
                        .height(40.dp)
                        .clickable { filter = f }
                        .testTag("pack_filter_${f.name.lowercase()}")
                ) {
                    Text(
                        f.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Sorting chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 2.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort packs",
                        tint = StudioViolet,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Sort:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(PackSortOrder.entries) { order ->
                val active = sortOrder == order
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) StudioViolet.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = if (active) BorderStroke(1.dp, StudioViolet) else null,
                    modifier = Modifier
                        .clickable { sortOrder = order }
                        .testTag("pack_sort_${order.name.lowercase()}")
                ) {
                    Text(
                        order.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            StudioEmptyState(
                title = if (packs.isEmpty()) "No Sticker Packs Yet" else "No Matching Packs",
                subtitle = "Create unlimited local packs and add 3–30 stickers to export directly to WhatsApp.",
                actionText = "Create First Pack",
                onAction = {
                    draftName = ""
                    draftPublisher = defaultPublisher
                    showCreateDialog = true
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.pack.id }) { pw ->
                    val validation = WhatsAppHelper.validatePack(pw)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenPackDetail(pw.pack.id) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LocalStickerThumbnail(
                                    filePath = pw.pack.trayIconPath ?: pw.stickers.firstOrNull()?.webpPath,
                                    contentDescription = pw.pack.name,
                                    modifier = Modifier.size(56.dp),
                                    showCheckerboard = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pw.pack.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "by ${pw.pack.publisher} • ${pw.pack.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(
                                            text = "${pw.stickers.size}/30",
                                            color = if (pw.stickers.size in 3..30) StudioCyan else StudioAmber
                                        )
                                        StatusBadge(
                                            text = if (validation.isValidForWhatsApp) "READY" else "DRAFT",
                                            color = if (validation.isValidForWhatsApp) StudioEmerald else StudioAmber
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    editingPack = pw.pack
                                    draftName = pw.pack.name
                                    draftPublisher = pw.pack.publisher
                                    draftCategory = StickerCategory.fromLabel(pw.pack.category)
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename pack", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { studioViewModel.deletePack(pw.pack) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete pack", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Mini sticker strip preview
                            if (pw.stickers.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(pw.stickers.take(6), key = { it.id }) { stk ->
                                        LocalStickerThumbnail(
                                            filePath = stk.webpPath,
                                            contentDescription = stk.name,
                                            modifier = Modifier.size(54.dp)
                                        )
                                    }
                                }
                            }

                            // Separate Add to WhatsApp Button on every single pack card
                            WhatsAppActionButton(
                                label = if (validation.isValidForWhatsApp) strings.addToWhatsApp
                                else "Add ${3 - pw.stickers.size} more for WhatsApp",
                                isReady = validation.isValidForWhatsApp,
                                onClick = { studioViewModel.addPackToWhatsApp(pw) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pack_whatsapp_btn_${pw.pack.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingPack != null) {
        val isEditing = editingPack != null
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingPack = null
            },
            title = { Text(if (isEditing) "Edit Sticker Pack" else "Create Sticker Pack") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Pack Name") },
                        placeholder = { Text("e.g., Daily Funny Reactions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPublisher,
                        onValueChange = { draftPublisher = it },
                        label = { Text("Publisher") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StickerCategory.entries) { cat ->
                            val active = cat == draftCategory
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { draftCategory = cat }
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        val existing = editingPack
                        if (existing != null) {
                            studioViewModel.renamePack(existing, draftName, draftPublisher, draftCategory.label)
                        } else {
                            studioViewModel.createPack(draftName, draftPublisher, draftCategory.label)
                        }
                        showCreateDialog = false
                        editingPack = null
                    }
                ) { Text(if (isEditing) "Save" else "Create") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    editingPack = null
                }) { Text("Cancel") }
            }
        )
    }
}
