package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioBackdrop
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.whatsapp.StickerContentProvider

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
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
                    "Privacy Policy",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PolicySection(
                        title = "1. Local-First Privacy",
                        body = "WastickMaker stores all of your created stickers, batch-converted images, custom sticker packs, and preferences locally on your device inside Room SQLite storage and app-private internal files. No account, login, or cloud database is required."
                    )
                }
                item {
                    PolicySection(
                        title = "2. Zero-Permission Photo Selection",
                        body = "We use the official Android Photo Picker and Storage Access Framework (SAF). WastickMaker never requests broad storage permissions to browse your personal photo library or files."
                    )
                }
                item {
                    PolicySection(
                        title = "3. Direct Gemini AI API (Optional)",
                        body = "Offline features including the Sticker Editor and Image to Sticker Packs make zero network requests. Only when you tap Generate in AI Studio are your prompt and optional reference photo sent directly to Google's Gemini API (generativelanguage.googleapis.com) using the API key you configure in Settings."
                    )
                }
                item {
                    PolicySection(
                        title = "4. Official WhatsApp Sticker Sharing",
                        body = "Only sticker packs you choose to add to WhatsApp are shared via our protected ContentProvider (${StickerContentProvider.AUTHORITY}), restricted exclusively to apps holding WhatsApp's sticker read permission."
                    )
                }
                item {
                    PolicySection(
                        title = "5. Backup & Data Control",
                        body = "You have full control over your data. You can export your entire library as a portable ZIP backup, restore it at any time, delete individual stickers or packs, and remove your stored Gemini API key or temporary cache directly from Settings."
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = StudioCyan)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutAppScreen(onBack: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_sticker_studio_fg)
    } else null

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
                    "About WastickMaker",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = R.drawable.ic_sticker_studio_fg,
                                contentDescription = "WastickMaker Logo",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "WastickMaker",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusBadge(text = "v${BuildConfig.VERSION_NAME}", color = StudioCyan)
                                StatusBadge(text = "Build ${BuildConfig.VERSION_CODE}", color = StudioEmerald)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "A modern WhatsApp sticker studio built natively with Kotlin, Jetpack Compose, Material 3, Room, and direct Google Gemini REST integration.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Core Capabilities", style = MaterialTheme.typography.titleMedium)
                            AboutBullet("Image to Sticker Packs: offline bulk converter with Auto/Manual/Fit crop, optional background cutout, white sticker border, duplicate detection, and 512×512 WebP compression.")
                            AboutBullet("Multi-layer Sticker Editor with smart cutout, crop shapes, white die-cut border, custom Google fonts, gradients, outlines, shadows, emojis & freehand drawing.")
                            AboutBullet("AI Studio powered directly by Google's Gemini API using your own locally stored API key — zero Firebase dependency.")
                            AboutBullet("Unlimited local Sticker Packs with sorting, search, custom 96×96 tray icons, validation checks & ZIP export.")
                            AboutBullet("Genuine official WhatsApp Android Sticker API ContentProvider & ENABLE_STICKER_PACK integration.")
                            AboutBullet("Offline-first Room database (v2 with non-destructive migration), DataStore preferences, and full portable ZIP backup & restore.")
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Application ID", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(BuildConfig.APPLICATION_ID, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            Text("WhatsApp Provider Authority", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(StickerContentProvider.AUTHORITY, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutBullet(text: String) {
    Text(
        "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
