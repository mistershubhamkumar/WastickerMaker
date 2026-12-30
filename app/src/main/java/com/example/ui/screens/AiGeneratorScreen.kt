package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiStickerStyle
import com.example.data.model.StickerCategory
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.AiShimmerBox
import com.example.ui.components.CheckerboardBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.AiGenUiState
import com.example.ui.viewmodel.AiGeneratorViewModel
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AiGeneratorScreen(
    aiViewModel: AiGeneratorViewModel,
    studioViewModel: StudioViewModel,
    onOpenInEditor: (android.graphics.Bitmap) -> Unit,
    onOpenApiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val genState by aiViewModel.genState.collectAsStateWithLifecycle()
    val refPhoto by aiViewModel.referencePhoto.collectAsStateWithLifecycle()
    val selectedStyle by aiViewModel.selectedStyle.collectAsStateWithLifecycle()
    val prompt by aiViewModel.prompt.collectAsStateWithLifecycle()
    val preserveIdentity by aiViewModel.preserveIdentity.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()
    val apiKey by studioViewModel.geminiApiKey.collectAsStateWithLifecycle()
    val modelId by studioViewModel.geminiModelId.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var saveCategory by remember { mutableStateOf(StickerCategory.FUNNY) }
    var saveModeNewPack by remember { mutableStateOf(false) }
    var newPackName by remember { mutableStateOf("") }
    var savePackId by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) aiViewModel.loadReferencePhoto(uri)
    }

    val promptIdeas = listOf(
        "Drinking coffee half asleep",
        "Celebration confetti dance",
        "Mind blown shocked reaction",
        "Sending flying heart kiss",
        "Boss attitude cool sunglasses",
        "Cute laughing tears of joy"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Direct Gemini AI Studio Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF28195A), Color(0xFF561B52), Color(0xFF153268))))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(text = "DIRECT GEMINI API", color = StudioCyan)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (apiKey.isNotBlank()) StudioEmerald.copy(alpha = 0.2f) else StudioAmber.copy(alpha = 0.22f),
                            modifier = Modifier.clickable(onClick = onOpenApiSettings)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Key,
                                    null,
                                    tint = if (apiKey.isNotBlank()) StudioEmerald else StudioAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    if (apiKey.isNotBlank()) "Key Set" else "Configure Key",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (apiKey.isNotBlank()) StudioEmerald else StudioAmber
                                )
                            }
                        }
                    }
                    Text(
                        "AI Sticker Studio",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        "Model: $modelId • Direct Google GenAI REST (no Firebase)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Missing API Key Prompt Card
        if (apiKey.isBlank()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Key, null, tint = StudioAmber, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gemini API Key Needed", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Add your own Google Gemini API key in Settings to generate stickers directly. Offline Image to Sticker Packs needs no key!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = onOpenApiSettings, shape = RoundedCornerShape(12.dp)) {
                            Text("Setup")
                        }
                    }
                }
            }
        }

        // Result / Preview Stage
        item {
            AnimatedContent(targetState = genState, label = "ai_result_stage") { state ->
                when (state) {
                    is AiGenUiState.Idle -> {
                        if (refPhoto != null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(modifier = Modifier.size(84.dp)) {
                                        Image(
                                            bitmap = refPhoto!!.asImageBitmap(),
                                            contentDescription = "Reference photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(18.dp))
                                        )
                                        IconButton(
                                            onClick = { aiViewModel.clearReferencePhoto() },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Reference Photo Attached", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.FaceRetouchingNatural, null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Preserve Identity", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Switch(checked = preserveIdentity, onCheckedChange = { aiViewModel.setPreserveIdentity(it) })
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is AiGenUiState.Loading -> {
                        AiShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            label = "Generating ${selectedStyle.label} Sticker..."
                        )
                    }

                    is AiGenUiState.Error -> {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderWidth = 1.2.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = "Error", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Generation Failed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (state.isMissingKey) {
                                        Button(onClick = onOpenApiSettings, shape = RoundedCornerShape(12.dp)) {
                                            Text("Configure API Key")
                                        }
                                    } else {
                                        Button(onClick = { aiViewModel.generateSticker(apiKey, modelId) }, shape = RoundedCornerShape(12.dp)) {
                                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Retry")
                                        }
                                    }
                                    TextButton(onClick = { aiViewModel.resetError() }) { Text("Dismiss") }
                                }
                            }
                        }
                    }

                    is AiGenUiState.Success -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${state.style.emoji} ${state.style.label} Sticker Ready", style = MaterialTheme.typography.titleMedium)
                                    StatusBadge(text = "GEMINI AI", color = StudioEmerald)
                                }
                                CheckerboardBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(20.dp)),
                                    cellSize = 12.dp
                                ) {
                                    Image(
                                        bitmap = state.bitmap.asImageBitmap(),
                                        contentDescription = "Generated AI Sticker",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenInEditor(state.bitmap) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Edit")
                                    }
                                    Button(
                                        onClick = {
                                            saveName = state.prompt.take(22)
                                            saveCategory = state.style.defaultCategory
                                            savePackId = packs.firstOrNull()?.pack?.id
                                            saveModeNewPack = false
                                            newPackName = ""
                                            showSaveDialog = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upload Reference Photo
        item {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (refPhoto == null) "Upload Reference Photo (Optional)" else "Change Reference Photo")
            }
        }

        // Styles (Cartoon, 3D, Anime, Chibi, Meme, Reaction, Romantic, Attitude, Funny)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sticker Style", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiStickerStyle.entries) { style ->
                        val selected = style == selectedStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) StudioMagenta else Color.White.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier
                                .clickable { aiViewModel.setStyle(style) }
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(style.emoji)
                                Text(style.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Prompt Input
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Describe Your Sticker", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { aiViewModel.setPrompt(it) },
                        placeholder = { Text("e.g., Laughing cartoon boss wearing cool sunglasses...") },
                        minLines = 3,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        promptIdeas.forEach { idea ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.clickable { aiViewModel.setPrompt(idea) }
                            ) {
                                Text(
                                    idea,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generate CTA
        item {
            GradientActionButton(
                text = if (genState is AiGenUiState.Loading) "Generating..." else "Generate Sticker",
                icon = Icons.Rounded.AutoAwesome,
                enabled = genState !is AiGenUiState.Loading,
                colors = listOf(StudioViolet, StudioMagenta, StudioBlue),
                onClick = { aiViewModel.generateSticker(apiKey, modelId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_generate_button")
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSaveDialog && genState is AiGenUiState.Success) {
        val successState = genState as AiGenUiState.Success
        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = { Text("Save AI Sticker") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        label = { Text("Sticker Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StickerCategory.entries) { cat ->
                            val active = cat == saveCategory
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { saveCategory = cat }
                            ) {
                                Text("${cat.emoji} ${cat.label}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!saveModeNewPack) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { saveModeNewPack = false }
                        ) {
                            Text("My Stickers / Existing", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (saveModeNewPack) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { saveModeNewPack = true }
                        ) {
                            Text("+ New Pack", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                        }
                    }
                    if (saveModeNewPack) {
                        OutlinedTextField(
                            value = newPackName,
                            onValueChange = { newPackName = it },
                            label = { Text("New Pack Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (packs.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(packs) { pw ->
                                val active = savePackId == pw.pack.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { savePackId = if (active) null else pw.pack.id }
                                ) {
                                    Text(pw.pack.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            val targetPackId = if (saveModeNewPack && newPackName.isNotBlank()) {
                                studioViewModel.repository.createPack(
                                    name = newPackName.trim(),
                                    publisher = "WastickMaker",
                                    category = saveCategory.label
                                ).id
                            } else if (saveModeNewPack) {
                                null
                            } else {
                                savePackId
                            }
                            val cutout = withContext(Dispatchers.Default) {
                                StickerBitmapEngine.removeBackground(successState.bitmap, 0.22f)
                            }
                            val saved = studioViewModel.repository.saveSticker(
                                bitmap = cutout,
                                name = saveName.ifBlank { successState.style.label },
                                category = saveCategory.label,
                                emoji = saveCategory.emoji,
                                isAiGenerated = true,
                                savePngCopy = true,
                                targetPackId = targetPackId
                            )
                            studioViewModel.refreshStorageStats()
                            studioViewModel.emitToast("Saved \"${saved.name}\" (${StickerBitmapEngine.formatBytes(saved.fileSizeBytes)})")
                            isSaving = false
                            showSaveDialog = false
                        }
                    }
                ) { Text(if (isSaving) "Saving..." else "Save 512×512 WebP") }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}
