package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiStickerRepository
import com.example.data.model.AiStickerStyle
import com.example.editor.StickerBitmapEngine
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "AiGeneratorViewModel"

sealed interface AiGenUiState {
    data object Idle : AiGenUiState
    data object Loading : AiGenUiState
    data class Success(val bitmap: Bitmap, val style: AiStickerStyle, val prompt: String) : AiGenUiState
    data class Error(val message: String) : AiGenUiState
}

class AiGeneratorViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository = GeminiStickerRepository()

    private val _genState = MutableStateFlow<AiGenUiState>(AiGenUiState.Idle)
    val genState: StateFlow<AiGenUiState> = _genState.asStateFlow()

    private val _referencePhoto = MutableStateFlow<Bitmap?>(null)
    val referencePhoto: StateFlow<Bitmap?> = _referencePhoto.asStateFlow()

    private val _selectedStyle = MutableStateFlow(AiStickerStyle.CARTOON)
    val selectedStyle: StateFlow<AiStickerStyle> = _selectedStyle.asStateFlow()

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _preserveIdentity = MutableStateFlow(true)
    val preserveIdentity: StateFlow<Boolean> = _preserveIdentity.asStateFlow()

    fun setStyle(style: AiStickerStyle) {
        _selectedStyle.value = style
    }

    fun setPrompt(value: String) {
        _prompt.value = value
    }

    fun setPreserveIdentity(value: Boolean) {
        _preserveIdentity.value = value
    }

    fun clearReferencePhoto() {
        _referencePhoto.value = null
    }

    fun loadReferencePhoto(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                StickerBitmapEngine.loadBitmapFromUri(getApplication(), uri, 1024)
            }
            if (bmp != null) {
                _referencePhoto.value = bmp
            } else {
                _genState.value = AiGenUiState.Error("Could not load the selected reference photo.")
            }
        }
    }

    fun generateSticker() {
        val currentPrompt = _prompt.value.trim()
        val refPhoto = _referencePhoto.value
        val style = _selectedStyle.value
        val keepIdentity = _preserveIdentity.value

        if (currentPrompt.isEmpty() && refPhoto == null) {
            _genState.value = AiGenUiState.Error(
                "Enter a sticker description or upload a reference photo first."
            )
            return
        }

        viewModelScope.launch {
            _genState.value = AiGenUiState.Loading
            try {
                // Realistic 60-second timeout for Gemini image generation
                val resultBitmap = withTimeout(60_000L) {
                    aiRepository.generateSticker(
                        prompt = currentPrompt,
                        style = style,
                        referencePhoto = refPhoto,
                        preserveIdentity = keepIdentity
                    )
                }
                if (resultBitmap != null) {
                    _genState.value = AiGenUiState.Success(
                        bitmap = resultBitmap,
                        style = style,
                        prompt = currentPrompt.ifEmpty { style.label }
                    )
                } else {
                    _genState.value = AiGenUiState.Error(
                        "The model completed without returning an image. Try adjusting your prompt."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI sticker generation timed out after 60s", e)
                _genState.value = AiGenUiState.Error(
                    "Generation timed out after 60 seconds. Please check your connection and try again."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Quota exceeded for AI sticker generation", e)
                _genState.value = AiGenUiState.Error(
                    "Gemini image generation quota exceeded. Verify billing/quota on your Firebase project and try again later."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI sticker generation failed", e)
                // Strict mock ban: surface the real backend error clearly
                _genState.value = AiGenUiState.Error(
                    e.localizedMessage ?: "AI sticker generation failed. Please try again."
                )
            }
        }
    }

    fun resetError() {
        if (_genState.value is AiGenUiState.Error) {
            _genState.value = AiGenUiState.Idle
        }
    }
}
