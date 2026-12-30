package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiApiException
import com.example.data.ai.GeminiStickerRepository
import com.example.data.model.AiStickerStyle
import com.example.editor.StickerBitmapEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "AiGeneratorViewModel"

sealed interface AiGenUiState {
    data object Idle : AiGenUiState
    data object Loading : AiGenUiState
    data class Success(val bitmap: Bitmap, val style: AiStickerStyle, val prompt: String) : AiGenUiState
    data class Error(val message: String, val isMissingKey: Boolean = false) : AiGenUiState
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

    private val _connectionTestStatus = MutableStateFlow<Pair<Boolean, String>?>(null)
    val connectionTestStatus: StateFlow<Pair<Boolean, String>?> = _connectionTestStatus.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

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

    fun generateSticker(apiKey: String, modelId: String) {
        val currentPrompt = _prompt.value.trim()
        val refPhoto = _referencePhoto.value
        val style = _selectedStyle.value
        val keepIdentity = _preserveIdentity.value

        if (apiKey.isBlank()) {
            _genState.value = AiGenUiState.Error(
                message = "No Gemini API key configured. Tap Configure API Key below to add your key securely in Settings.",
                isMissingKey = true
            )
            return
        }

        if (currentPrompt.isEmpty() && refPhoto == null) {
            _genState.value = AiGenUiState.Error(
                "Enter a sticker description or upload a reference photo first."
            )
            return
        }

        viewModelScope.launch {
            _genState.value = AiGenUiState.Loading
            try {
                val resultBitmap = withTimeout(75_000L) {
                    aiRepository.generateSticker(
                        apiKey = apiKey,
                        modelId = modelId,
                        prompt = currentPrompt,
                        style = style,
                        referencePhoto = refPhoto,
                        preserveIdentity = keepIdentity
                    )
                }
                _genState.value = AiGenUiState.Success(
                    bitmap = resultBitmap,
                    style = style,
                    prompt = currentPrompt.ifEmpty { style.label }
                )
            } catch (e: GeminiApiException.MissingApiKeyException) {
                _genState.value = AiGenUiState.Error(e.message ?: "Missing API key.", isMissingKey = true)
            } catch (e: GeminiApiException) {
                Log.e(TAG, "Direct Gemini API error", e)
                _genState.value = AiGenUiState.Error(e.message ?: "Gemini API request failed.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI sticker generation timed out", e)
                _genState.value = AiGenUiState.Error("Generation timed out. Please check your connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected AI error", e)
                _genState.value = AiGenUiState.Error(e.localizedMessage ?: "AI sticker generation failed.")
            }
        }
    }

    fun testConnection(apiKey: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _connectionTestStatus.value = null
            val res = aiRepository.testConnection(apiKey)
            _isTestingConnection.value = false
            _connectionTestStatus.value = res.fold(
                onSuccess = { true to it },
                onFailure = { false to (it.localizedMessage ?: "Connection failed") }
            )
        }
    }

    fun clearConnectionStatus() {
        _connectionTestStatus.value = null
    }

    fun resetError() {
        if (_genState.value is AiGenUiState.Error) {
            _genState.value = AiGenUiState.Idle
        }
    }
}
