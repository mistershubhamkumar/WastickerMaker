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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StickerCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.LocalStickerThumbnail
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.WhatsAppActionButton
import com.example.ui.theme.StudioAmber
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
    onOpenAiGenerator: () -> Unit,
    onOpenMyStickers: (String?) -> Unit,
    onOpenPacks: () -> Unit,
    onOpenPackDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val stickers by studioViewModel.stickers.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()

    val readyPacks = packs.filter { WhatsAppHelper.validatePack(it).isValidForWhatsApp }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_studio)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Liquid Glass Studio Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_studio,
                    contentDescription = "Sticker Studio AI Hero Banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.08f), Color(0xD80A0719))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    StatusBadge(text = "LIQUID STUDIO • OFFLINE FIRST", color = StudioCyan)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Create die-cut stickers, generate with AI & export directly to WhatsApp",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
            }
        }

        // Live Statistics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatGlassTile(
                    value = stickers.size.toString(),
                    label = strings.totalStickers,
                    accent = StudioMagenta,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMyStickers(null) }
                )
                StatGlassTile(
                    value = packs.size.toString(),
                    label = strings.totalPacks,
                    accent = StudioViolet,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPacks
                )
                StatGlassTile(
                    value = readyPacks.size.toString(),
                    label = strings.readyPacks,
                    accent = StudioEmerald,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPacks
                )
            }
        }

        // Primary Studio CTAs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GradientActionButton(
                    text = strings.createSticker,
                    icon = Icons.Rounded.AddCircle,
                    colors = listOf(StudioViolet, StudioMagenta),
                    onClick = onCreateSticker,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_create_sticker_btn")
                )
                GradientActionButton(
                    text = strings.aiGenerator,
                    icon = Icons.Rounded.AutoAwesome,
                    colors = listOf(Color(0xFF0097B2), StudioCyan),
                    onClick = onOpenAiGenerator,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_ai_generator_btn")
                )
            }
        }

        // Quick Navigation Cards (My Stickers / My Sticker Packs)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickNavGlassCard(
                    title = strings.myStickers,
                    subtitle = "${stickers.size} saved locally",
                    icon = Icons.Rounded.GridView,
                    accent = StudioAmber,
                    onClick = { onOpenMyStickers(null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_my_stickers_card")
                )
                QuickNavGlassCard(
                    title = strings.myPacks,
                    subtitle = "${packs.size} packs organized",
                    icon = Icons.Rounded.FolderSpecial,
                    accent = StudioCyan,
                    onClick = onOpenPacks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_my_packs_card")
                )
            }
        }

        // Recently Created Stickers
        item {
            SectionHeader(
                title = strings.recentlyCreated,
                actionLabel = if (stickers.isNotEmpty()) "See All" else null,
                onAction = { onOpenMyStickers(null) }
            )
            Spacer(Modifier.height(10.dp))
            if (stickers.isEmpty()) {
                StudioEmptyState(
                    title = "No Stickers Yet",
                    subtitle = "Upload a photo into the Sticker Editor or generate your first custom sticker with Gemini AI.",
                    actionText = strings.createSticker,
                    onAction = onCreateSticker
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(stickers.take(10), key = { it.id }) { sticker ->
                        GlassCard(
                            modifier = Modifier
                                .width(116.dp)
                                .clickable {
                                    studioViewModel.loadStickerIntoEditor(sticker) {
                                        onCreateSticker()
                                    }
                                },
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
                                    text = sticker.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sticker.fileSizeBytes / 1024} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Add to WhatsApp
        item {
            SectionHeader(
                title = strings.quickWhatsApp,
                actionLabel = "Manage",
                onAction = onOpenPacks
            )
            Spacer(Modifier.height(10.dp))
            if (readyPacks.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = StudioEmerald
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Build a Pack of 3+ Stickers",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "WhatsApp requires 3–30 valid 512×512 WebP stickers (≤ 100 KB) per pack.",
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
                                    modifier = Modifier.size(56.dp),
                                    showCheckerboard = false
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pw.pack.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${pw.stickers.size} stickers • Ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioEmerald
                                    )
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
        }

        // Sticker Categories
        item {
            SectionHeader(title = strings.categories)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StickerCategory.entries) { category ->
                    val count = stickers.count { it.category.equals(category.label, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = category.accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, category.accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clickable { onOpenMyStickers(category.label) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(category.emoji, style = MaterialTheme.typography.titleMedium)
                            Column {
                                Text(
                                    category.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "$count saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StatGlassTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickNavGlassCard(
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
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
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
