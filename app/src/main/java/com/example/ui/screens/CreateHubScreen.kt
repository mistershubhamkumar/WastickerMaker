package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.StudioViewModel

/**
 * Create tab hub matching the WastickMaker reference "Create New Sticker" design,
 * connecting directly to Single Sticker Editor, Bulk Image to Sticker Packs, and My Stickers library.
 */
@Composable
fun CreateHubScreen(
    studioViewModel: StudioViewModel,
    onOpenEditor: () -> Unit,
    onOpenImageToPacks: () -> Unit,
    onOpenMyStickers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val stickers by studioViewModel.stickers.collectAsStateWithLifecycle()

    val pickPhotoForEditor = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = StickerBitmapEngine.loadBitmapFromUri(context, uri, 896)
            if (bmp != null) {
                studioViewModel.setPendingEditorBitmap(bmp)
                onOpenEditor()
            } else {
                studioViewModel.emitToast("Could not load selected image.", isError = true)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Create New Sticker",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "Start from a single photo or batch-convert multiple gallery images",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Big Gradient Select Photo Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(StudioViolet, StudioMagenta, StudioBlue)))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                    .clickable {
                        pickPhotoForEditor.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("create_select_photo_btn"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Select Photo",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        "Choose from gallery to open Sticker Editor",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Prominent Image to Sticker Packs Banner
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_image_to_packs_card"),
                onClick = onOpenImageToPacks
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(StudioMagenta, StudioViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesomeMosaic, null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Image to Sticker Packs", style = MaterialTheme.typography.titleMedium)
                            StatusBadge(text = "NEW", color = StudioMagenta)
                        }
                        Text(
                            "Select multiple photos & convert offline into a WhatsApp pack",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3x2 Studio Tool Grid (opens Editor directly)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolShortcutCard(Icons.Rounded.Crop, "Crop", "Resize & Crop", StudioCyan, onOpenEditor, Modifier.weight(1f))
                    ToolShortcutCard(Icons.Rounded.AutoFixHigh, "Cutout", "Remove BG", StudioViolet, onOpenEditor, Modifier.weight(1f))
                    ToolShortcutCard(Icons.Rounded.TextFields, "Text", "Add Text", StudioMagenta, onOpenEditor, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolShortcutCard(Icons.Rounded.EmojiEmotions, "Emoji", "Add Emoji", StudioAmber, onOpenEditor, Modifier.weight(1f))
                    ToolShortcutCard(Icons.Rounded.Brush, "Draw", "Free Draw", StudioBlue, onOpenEditor, Modifier.weight(1f))
                    ToolShortcutCard(Icons.Rounded.BorderOuter, "Border", "Die-Cut Edge", Color.White, onOpenEditor, Modifier.weight(1f))
                }
            }
        }

        // Recent Edits + See All -> My Stickers
        item {
            SectionHeader(
                title = "Recent Edits & Library",
                actionLabel = "All (${stickers.size})",
                onAction = onOpenMyStickers
            )
            Spacer(Modifier.height(10.dp))
            if (stickers.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenMyStickers) {
                    Text(
                        "Tap \"Select Photo\" above or \"Image to Sticker Packs\" to start building your sticker collection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(stickers.take(10), key = { it.id }) { stk ->
                        GlassCard(
                            modifier = Modifier
                                .width(102.dp)
                                .clickable {
                                    studioViewModel.loadStickerIntoEditor(stk) { onOpenEditor() }
                                },
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LocalStickerThumbnail(
                                    filePath = stk.webpPath,
                                    contentDescription = stk.name,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stk.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun ToolShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
