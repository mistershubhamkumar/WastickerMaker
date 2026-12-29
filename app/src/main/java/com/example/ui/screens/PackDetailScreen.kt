package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioBackdrop
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.viewmodel.StudioViewModel
import com.example.whatsapp.WhatsAppHelper

@Composable
fun PackDetailScreen(
    packId: String,
    studioViewModel: StudioViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()
    val allStickers by studioViewModel.stickers.collectAsStateWithLifecycle()
    val packWithStickers = packs.firstOrNull { it.pack.id == packId }

    var showAddStickersDialog by remember { mutableStateOf(false) }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && packWithStickers != null) {
            studioViewModel.setPackTrayIconFromUri(packWithStickers.pack, uri)
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && packWithStickers != null) {
            studioViewModel.exportPackZip(packWithStickers, uri)
        }
    }

    StudioBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = packWithStickers?.pack?.name ?: "Pack Details",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (packWithStickers != null) {
                    IconButton(onClick = {
                        exportZipLauncher.launch("${packWithStickers.pack.name.replace(" ", "_")}.zip")
                    }) {
                        Icon(Icons.Rounded.Archive, contentDescription = "Export Pack ZIP")
                    }
                }
            }

            if (packWithStickers == null) {
                StudioEmptyState(
                    title = "Pack Not Found",
                    subtitle = "This sticker pack may have been deleted.",
                    actionText = "Go Back",
                    onAction = onBack,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                val validation = WhatsAppHelper.validatePack(packWithStickers)
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Header Card with Tray Icon & Validation Status
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    LocalStickerThumbnail(
                                        filePath = packWithStickers.pack.trayIconPath
                                            ?: packWithStickers.stickers.firstOrNull()?.webpPath,
                                        contentDescription = "Pack tray icon",
                                        modifier = Modifier.size(72.dp),
                                        showCheckerboard = false
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            packWithStickers.pack.name,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            "by ${packWithStickers.pack.publisher}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(
                                                text = "${packWithStickers.stickers.size}/30 Stickers",
                                                color = StudioCyan
                                            )
                                            StatusBadge(
                                                text = if (validation.isValidForWhatsApp) "WA READY" else "NEEDS CHECK",
                                                color = if (validation.isValidForWhatsApp) StudioEmerald else StudioAmber
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            iconPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Tray Icon")
                                    }
                                    Button(
                                        onClick = { showAddStickersDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Stickers")
                                    }
                                }

                                WhatsAppActionButton(
                                    label = strings.addToWhatsApp,
                                    isReady = validation.isValidForWhatsApp,
                                    onClick = { studioViewModel.addPackToWhatsApp(packWithStickers) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Validation Checklist Card
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (validation.isValidForWhatsApp) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (validation.isValidForWhatsApp) StudioEmerald else StudioAmber
                                    )
                                    Text("WhatsApp Validation", style = MaterialTheme.typography.titleSmall)
                                }
                                if (validation.isValidForWhatsApp) {
                                    Text(
                                        "All checks passed! 3–30 stickers, 512×512 WebP ≤ 100 KB, valid 96×96 tray icon ≤ 50 KB.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioEmerald
                                    )
                                } else {
                                    validation.messages.forEach { msg ->
                                        Text(
                                            "• $msg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Ordered Stickers List
                    if (packWithStickers.stickers.isEmpty()) {
                        item {
                            StudioEmptyState(
                                title = "Empty Pack",
                                subtitle = "Tap \"Add Stickers\" to include stickers from your library.",
                                actionText = "Add Stickers",
                                onAction = { showAddStickersDialog = true }
                            )
                        }
                    } else {
                        itemsIndexed(packWithStickers.stickers, key = { _, s -> s.id }) { idx, sticker ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "#${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(28.dp)
                                    )
                                    LocalStickerThumbnail(
                                        filePath = sticker.webpPath,
                                        contentDescription = sticker.name,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sticker.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${sticker.width}×${sticker.height} • ${StickerBitmapEngine.formatBytes(sticker.fileSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        studioViewModel.setPackTrayIconFromSticker(packWithStickers.pack, sticker)
                                    }) {
                                        Icon(Icons.Rounded.Star, contentDescription = "Set as pack icon", tint = StudioAmber, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = { studioViewModel.moveStickerInPack(packWithStickers, idx, idx - 1) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx < packWithStickers.stickers.lastIndex,
                                        onClick = { studioViewModel.moveStickerInPack(packWithStickers, idx, idx + 1) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        studioViewModel.removeStickerFromPack(packWithStickers.pack.id, sticker.id)
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove from pack", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStickersDialog && packWithStickers != null) {
        val currentIds = packWithStickers.stickers.map { it.id }.toSet()
        val available = allStickers.filterNot { it.id in currentIds }
        AlertDialog(
            onDismissRequest = { showAddStickersDialog = false },
            title = { Text("Add Stickers to Pack") },
            text = {
                if (available.isEmpty()) {
                    Text("All your saved stickers are already in this pack (or your library is empty).")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(available, key = { _, s -> s.id }) { _, stk ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        studioViewModel.addStickerToPack(packWithStickers.pack.id, stk.id, packWithStickers.pack.name)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LocalStickerThumbnail(
                                        filePath = stk.webpPath,
                                        contentDescription = stk.name,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stk.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(stk.category, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text("+ Add", color = StudioEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddStickersDialog = false }) { Text("Done") }
            }
        )
    }
}
