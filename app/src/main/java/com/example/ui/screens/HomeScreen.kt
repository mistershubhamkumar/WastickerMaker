package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StickerCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.StudioViewModel
import com.example.whatsapp.WhatsAppHelper

@Composable
fun HomeScreen(
    studioViewModel: StudioViewModel,
    onCreateSticker: () -> Unit,
    onOpenImageToPacks: () -> Unit,
    onOpenAiGenerator: () -> Unit,
    onOpenMyStickers: (String?) -> Unit,
    onOpenPacks: () -> Unit,
    onOpenPackDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val stickers by studioViewModel.stickers.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    val readyPacks = remember(packs) {
        packs.filter { WhatsAppHelper.validatePack(it).isValidForWhatsApp }
    }

    val filteredRecent = remember(stickers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) stickers.take(12)
        else stickers.filter { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }.take(12)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header (Reference-inspired WastickMaker + AI badge)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(listOf(StudioViolet, StudioMagenta)))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "AI",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
                StatusBadge(
                    text = "${stickers.size} • ${packs.size} Packs",
                    color = StudioCyan
                )
            }
        }

        // Quick Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search stickers or packs...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = StudioViolet
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Hero Gradient Card: Create New Sticker (Reference layout)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(listOf(StudioViolet, StudioMagenta, StudioBlue))
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
                    .clickable(onClick = onCreateSticker)
                    .padding(20.dp)
                    .testTag("home_create_sticker_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create New Sticker",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Edit photos, remove background, add text & borders",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.26f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Create", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("😊", style = MaterialTheme.typography.displayLarge)
                    }
                }
            }
        }

        // Featured 2-Column Row: AI Sticker Generator + Image to Sticker Packs (NEW)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // AI Sticker Generator Card
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                        .testTag("home_ai_generator_btn"),
                    onClick = onOpenAiGenerator,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(StudioBlue.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = StudioCyan, modifier = Modifier.size(22.dp))
                            }
                            StatusBadge(text = "GEMINI", color = StudioCyan)
                        }
                        Column {
                            Text(
                                "AI Sticker\nGenerator",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Generate with AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // NEW FEATURE: Image to Sticker Packs Card (Prominently highlighted!)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    StudioViolet.copy(alpha = 0.34f),
                                    StudioMagenta.copy(alpha = 0.28f)
                                )
                            )
                        )
                        .border(1.4.dp, StudioMagenta.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenImageToPacks)
                        .padding(14.dp)
                        .testTag("home_image_to_packs_btn")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(StudioMagenta.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesomeMosaic, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioMagenta)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    "NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                            }
                        }
                        Column {
                            Text(
                                "Image to\nSticker Packs",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Bulk offline convert",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Quick Action Tiles (My Stickers, My Packs, Categories, Add to WhatsApp)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompactDashTile(
                        title = strings.myStickers,
                        subtitle = "${stickers.size} Stickers",
                        icon = Icons.Rounded.GridView,
                        accent = StudioViolet,
                        onClick = { onOpenMyStickers(null) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactDashTile(
                        title = strings.myPacks,
                        subtitle = "${packs.size} Packs",
                        icon = Icons.Rounded.FolderSpecial,
                        accent = StudioAmber,
                        onClick = onOpenPacks,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompactDashTile(
                        title = strings.categories,
                        subtitle = "12 Categories",
                        icon = Icons.Rounded.Category,
                        accent = StudioMagenta,
                        onClick = { onOpenMyStickers(null) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactDashTile(
                        title = "Add to WhatsApp",
                        subtitle = "${readyPacks.size} Ready Packs",
                        icon = Icons.Rounded.Chat,
                        accent = StudioEmerald,
                        onClick = onOpenPacks,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recently Created
        item {
            SectionHeader(
                title = strings.recentlyCreated,
                actionLabel = if (stickers.isNotEmpty()) "See All" else null,
                onAction = { onOpenMyStickers(null) }
            )
            Spacer(Modifier.height(10.dp))
            if (filteredRecent.isEmpty()) {
                StudioEmptyState(
                    title = if (stickers.isEmpty()) "No Stickers Yet" else "No Matches Found",
                    subtitle = "Create a single sticker, convert multiple gallery photos at once, or generate with Gemini AI.",
                    actionText = "Image to Sticker Packs",
                    onAction = onOpenImageToPacks
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredRecent, key = { it.id }) { sticker ->
                        GlassCard(
                            modifier = Modifier
                                .width(106.dp)
                                .clickable {
                                    studioViewModel.loadStickerIntoEditor(sticker) {
                                        onCreateSticker()
                                    }
                                },
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LocalStickerThumbnail(
                                    filePath = sticker.webpPath,
                                    contentDescription = sticker.name,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    sticker.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticker Categories Row
        item {
            SectionHeader(title = strings.categories)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StickerCategory.entries) { cat ->
                    val count = stickers.count { it.category.equals(cat.label, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cat.accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.42f)),
                        modifier = Modifier.clickable { onOpenMyStickers(cat.label) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(cat.emoji, style = MaterialTheme.typography.titleMedium)
                            Column {
                                Text(cat.label, style = MaterialTheme.typography.labelLarge)
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Quick Add to WhatsApp Ready Packs
        item {
            SectionHeader(
                title = strings.quickWhatsApp,
                actionLabel = "My Packs",
                onAction = onOpenPacks
            )
            Spacer(Modifier.height(10.dp))
            if (readyPacks.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioEmerald.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Collections, null, tint = StudioEmerald)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ready to Export?", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Use Image to Sticker Packs to convert 3+ photos and add them straight to WhatsApp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    readyPacks.take(3).forEach { pw ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpenPackDetail(pw.pack.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                    Text(pw.pack.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pw.stickers.size} stickers • Ready", style = MaterialTheme.typography.bodySmall, color = StudioEmerald)
                                }
                                WhatsAppActionButton(
                                    label = "Add",
                                    isReady = true,
                                    compact = true,
                                    onClick = { studioViewModel.addPackToWhatsApp(pw) }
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
private fun CompactDashTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
