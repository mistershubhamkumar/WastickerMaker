package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ai.SupportedGeminiImageModels
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.AiGeneratorViewModel
import com.example.ui.viewmodel.StudioViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    studioViewModel: StudioViewModel,
    aiViewModel: AiGeneratorViewModel,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val themeMode by studioViewModel.themeMode.collectAsStateWithLifecycle()
    val language by studioViewModel.language.collectAsStateWithLifecycle()
    val defaultPublisher by studioViewModel.defaultPublisher.collectAsStateWithLifecycle()
    val stats by studioViewModel.storageStats.collectAsStateWithLifecycle()
    val activeApiKey by studioViewModel.geminiApiKey.collectAsStateWithLifecycle()
    val hasUserStoredKey by studioViewModel.hasUserStoredKey.collectAsStateWithLifecycle()
    val activeModelId by studioViewModel.geminiModelId.collectAsStateWithLifecycle()
    val isTestingConnection by aiViewModel.isTestingConnection.collectAsStateWithLifecycle()
    val connectionTestStatus by aiViewModel.connectionTestStatus.collectAsStateWithLifecycle()

    var showUpdateDialog by remember { mutableStateOf(false) }
    var showPublisherDialog by remember { mutableStateOf(false) }
    var publisherDraft by remember(defaultPublisher) { mutableStateOf(defaultPublisher) }

    var apiKeyDraft by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var customModelDraft by remember(activeModelId) { mutableStateOf(activeModelId) }

    LaunchedEffect(Unit) {
        studioViewModel.refreshStorageStats()
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) studioViewModel.createBackup(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) studioViewModel.restoreBackup(uri)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "Appearance, Gemini API key, language, local storage, and WastickMaker info",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Theme Mode (Dark / Light / System)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.DarkMode, null, tint = StudioViolet)
                        Text(strings.appearance, style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val active = themeMode == mode
                            val icon = when (mode) {
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = if (active) BorderStroke(1.2.dp, StudioCyan) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clickable { studioViewModel.setThemeMode(mode) }
                                    .testTag("theme_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Icon(icon, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when (mode) {
                                            ThemeMode.DARK -> "Dark"
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.SYSTEM -> "Auto"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Language Settings
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Language, null, tint = StudioCyan)
                        Text(strings.language, style = MaterialTheme.typography.titleMedium)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            val active = language == lang
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = if (active) BorderStroke(1.2.dp, StudioCyan) else null,
                                modifier = Modifier
                                    .clickable { studioViewModel.setLanguage(lang) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(lang.nativeName, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        lang.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gemini API Configuration (Direct REST API — No Firebase)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                val isConfigured = activeApiKey.isNotBlank()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = StudioViolet)
                            Text("Gemini API Configuration", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusBadge(
                            text = if (isConfigured) "ACTIVE" else "NOT SET",
                            color = if (isConfigured) StudioEmerald else StudioAmber
                        )
                    }
                    Text(
                        if (hasUserStoredKey) {
                            "Using your personal API key saved locally in app-private storage. Requests go directly to Google Gemini API."
                        } else if (isConfigured) {
                            "Using a build-time GEMINI_API_KEY fallback. You can override it with your own key below."
                        } else {
                            "Enter your own Google Gemini API key to unlock AI Studio. Offline editing and Image to Sticker Packs work without any API key."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text(if (isConfigured) "Replace Gemini API Key" else "Gemini API Key") },
                        placeholder = { Text("Paste AIza... key") },
                        singleLine = true,
                        visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKeyText = !showKeyText }) {
                                Icon(
                                    imageVector = if (showKeyText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKeyText) "Hide API key" else "Show API key"
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_key_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (apiKeyDraft.isNotBlank()) {
                                    studioViewModel.setGeminiApiKey(apiKeyDraft.trim())
                                    apiKeyDraft = ""
                                    aiViewModel.clearConnectionStatus()
                                } else {
                                    studioViewModel.emitToast("Paste a valid Gemini API key first.", isError = true)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_save_key_btn")
                        ) {
                            Text("Save Key")
                        }
                        if (hasUserStoredKey) {
                            OutlinedButton(
                                onClick = {
                                    studioViewModel.clearGeminiApiKey()
                                    aiViewModel.clearConnectionStatus()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_clear_key_btn")
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Image Generation Model", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SupportedGeminiImageModels) { model ->
                            val selected = activeModelId == model.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = if (selected) BorderStroke(1.dp, StudioCyan) else null,
                                modifier = Modifier
                                    .clickable {
                                        studioViewModel.setGeminiModelId(model.id)
                                        customModelDraft = model.id
                                    }
                                    .testTag("settings_model_${model.id}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(model.label, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        model.id,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customModelDraft,
                            onValueChange = { customModelDraft = it },
                            label = { Text("Custom Model ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val trimmed = customModelDraft.trim()
                                if (trimmed.isNotEmpty()) studioViewModel.setGeminiModelId(trimmed)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Apply")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val keyToTest = apiKeyDraft.trim().ifEmpty { activeApiKey }
                            aiViewModel.testConnection(keyToTest)
                        },
                        enabled = !isTestingConnection,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_gemini_btn")
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Testing Connection...")
                        } else {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Test Gemini Connection")
                        }
                    }

                    connectionTestStatus?.let { (ok, message) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (ok) StudioEmerald else StudioError).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, (if (ok) StudioEmerald else StudioError).copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) StudioEmerald else StudioError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Text(
                        "Security note: Keys entered here stay locally on your device. Do not hardcode production API keys inside APKs, as packaged assets can be decompiled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Default Pack Publisher
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showPublisherDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Default Pack Publisher", style = MaterialTheme.typography.titleSmall)
                        Text(
                            defaultPublisher,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // Storage Management
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Storage, null, tint = StudioMagenta)
                            Text(strings.storage, style = MaterialTheme.typography.titleMedium)
                        }
                        StatusBadge(
                            text = StickerBitmapEngine.formatBytes(stats.totalBytes),
                            color = StudioCyan
                        )
                    }
                    StorageMetricRow("Saved Stickers (${stats.stickerCount})", StickerBitmapEngine.formatBytes(stats.stickersBytes))
                    StorageMetricRow("Pack Tray Icons (${stats.packCount})", StickerBitmapEngine.formatBytes(stats.trayIconsBytes))
                    StorageMetricRow("Cache & Temp", StickerBitmapEngine.formatBytes(stats.cacheBytes))
                    if (stats.orphanFilesCount > 0) {
                        StorageMetricRow("Orphan Files", "${stats.orphanFilesCount} file(s)")
                    }
                    OutlinedButton(
                        onClick = { studioViewModel.clearCacheAndOrphans() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clean_storage_btn")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clean Cache & Orphan Files")
                    }
                }
            }
        }

        // Backup & Restore
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Backup, null, tint = StudioEmerald)
                        Column {
                            Text(strings.backupRestore, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Portable offline ZIP archive of all stickers, packs & ordering",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                backupLauncher.launch("WastickMakerBackup_$stamp.zip")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_backup_btn")
                        ) {
                            Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = {
                                restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_restore_btn")
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Bottom Settings Group: Check for Updates, Privacy Policy, About App
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = strings.checkUpdate,
                        subtitle = "Installed version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        onClick = { showUpdateDialog = true },
                        modifier = Modifier.testTag("settings_check_update_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.privacyPolicy,
                        subtitle = "Local-first data, Photo Picker & direct Gemini API",
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier.testTag("settings_privacy_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Rounded.Info,
                        title = strings.aboutApp,
                        subtitle = "WastickMaker • Version ${BuildConfig.VERSION_NAME}",
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("settings_about_row")
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            icon = { Icon(Icons.Rounded.SystemUpdate, null, tint = StudioEmerald) },
            title = { Text("App Version Check") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "You are running WastickMaker v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "This standalone build does not connect to an external auto-update server. Check your distribution store or release channel for newer APK builds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showUpdateDialog = false }) { Text("OK") }
            }
        )
    }

    if (showPublisherDialog) {
        AlertDialog(
            onDismissRequest = { showPublisherDialog = false },
            title = { Text("Default Pack Publisher") },
            text = {
                OutlinedTextField(
                    value = publisherDraft,
                    onValueChange = { publisherDraft = it },
                    label = { Text("Publisher Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    studioViewModel.setDefaultPublisher(publisherDraft)
                    showPublisherDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPublisherDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StorageMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
