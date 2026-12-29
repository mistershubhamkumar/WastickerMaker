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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiStickerStyle
import com.example.data.model.StickerCategory
import com.example.editor.StickerBitmapEngine
import com.example.ui.components.AiShimmerBox
import com.example.ui.components.CheckerboardBox
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusBadge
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
    modifier: Modifier = Modifier
) {
    val genState by aiViewModel.genState.collectAsStateWithLifecycle()
    val refPhoto by aiViewModel.referencePhoto.collectAsStateWithLifecycle()
    val selectedStyle by aiViewModel.selectedStyle.collectAsStateWithLifecycle()
    val prompt by aiViewModel.prompt.collectAsStateWithLifecycle()
    val preserveIdentity by aiViewModel.preserveIdentity.collectAsStateWithLifecycle()
    val packs by studioViewModel.packs.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var saveCategory by remember { mutableStateOf(StickerCategory.FUNNY) }
    var savePackId by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) aiViewModel.loadReferencePhoto(uri)
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_magic_banner)
    } else null

    val promptIdeas = listOf(
        "Drinking coffee half asleep",
        "Celebration confetti dance",
        "Mind blown shocked reaction",
        "Sending flying heart kiss",
        "Thumbs up boss attitude",
        "Cute laughing tears of joy"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(26.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_ai_magic_banner,
                    contentDescription = "AI Sticker Generator banner",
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
                                colors = listOf(Color.Black.copy(alpha = 0.10f), Color(0xCC0D0920))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    StatusBadge(text = "GEMINI IMAGE AI", color = StudioCyan)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "AI Sticker Generator",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Turn ideas or selfies into expressive die-cut stickers",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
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
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove reference photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Reference Photo Ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.FaceRetouchingNatural,
                                                contentDescription = null,
                                                tint = StudioCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Preserve Identity",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = preserveIdentity,
                                                onCheckedChange = { aiViewModel.setPreserveIdentity(it) }
                                            )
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
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderWidth = 1.2.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Generation Failed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    TextButton(onClick = { aiViewModel.resetError() }) {
                                        Text("Dismiss")
                                    }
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
                                    Text(
                                        "${state.style.emoji} ${state.style.label} Sticker Ready",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusBadge(text = "AI GENERATED", color = StudioEmerald)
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenInEditor(state.bitmap) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ai_edit_button")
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
                                            showSaveDialog = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ai_save_button")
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

        // Reference Photo Button (when idle and no photo loaded yet, or to replace)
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
                    .testTag("ai_upload_ref_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (refPhoto == null) "Upload Reference Photo (Optional)" else "Change Reference Photo")
            }
        }

        // Sticker Style Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose Sticker Style",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(AiStickerStyle.entries) { style ->
                        val selected = style == selectedStyle
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) StudioCyan else Color.White.copy(alpha = 0.14f)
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
                                Text(
                                    style.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Prompt Input
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Describe Your Sticker",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { aiViewModel.setPrompt(it) },
                        placeholder = { Text("e.g., Laughing cat wearing cool sunglasses holding pizza...") },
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
                                modifier = Modifier
                                    .clickable { aiViewModel.setPrompt(idea) }
                            ) {
                                Text(
                                    idea,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                text = if (genState is AiGenUiState.Loading) "Synthesizing..." else "Generate AI Sticker",
                icon = Icons.Rounded.AutoAwesome,
                enabled = genState !is AiGenUiState.Loading,
                colors = listOf(StudioViolet, StudioMagenta, StudioCyan),
                onClick = { aiViewModel.generateSticker() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_generate_button")
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Powered by Firebase AI Logic (Gemini Nano Banana 2.1). Reference photos are sent only to generate your requested sticker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { saveCategory = cat }
                            ) {
                                Text(
                                    "${cat.emoji} ${cat.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    if (packs.isNotEmpty()) {
                        Text("Add to Pack (Optional)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(packs) { pw ->
                                val active = savePackId == pw.pack.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        savePackId = if (active) null else pw.pack.id
                                    }
                                ) {
                                    Text(
                                        pw.pack.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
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
                            val cutout = withContext(Dispatchers.Default) {
                                val bgRemoved = StickerBitmapEngine.removeBackground(successState.bitmap, 0.22f)
                                bgRemoved
                            }
                            val saved = studioViewModel.repository.saveSticker(
                                bitmap = cutout,
                                name = saveName.ifBlank { successState.style.label },
                                category = saveCategory.label,
                                emoji = saveCategory.emoji,
                                isAiGenerated = true,
                                savePngCopy = true,
                                targetPackId = savePackId
                            )
                            studioViewModel.refreshStorageStats()
                            studioViewModel.emitToast(
                                "Saved \"${saved.name}\" (${StickerBitmapEngine.formatBytes(saved.fileSizeBytes)})"
                            )
                            isSaving = false
                            showSaveDialog = false
                        }
                    }
                ) {
                    Text(if (isSaving) "Saving..." else "Save 512×512 WebP")
                }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
