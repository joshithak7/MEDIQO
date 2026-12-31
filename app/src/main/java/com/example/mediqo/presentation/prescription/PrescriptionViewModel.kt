package com.example.mediqo.presentation.prescription

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.data.util.PrescriptionOcrParser
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.Prescription
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.repository.PrescriptionRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import kotlin.coroutines.resume

data class PrescriptionUiState(
    val selectedUri: Uri? = null,
    val selectedFileType: String = "IMAGE",
    val previewBitmap: Bitmap? = null,
    val patientName: String = "",
    val doctorName: String = "",
    val preprocessEnabled: Boolean = true,
    val isProcessing: Boolean = false,
    val processingStage: String = "Preparing document...",
    val errorMessage: String? = null,
    val activePrescription: Prescription? = null,
    val editableItems: List<ExtractedMedicineItem> = emptyList(),
    val pharmacistNotes: String = "",
    val statusMessage: String? = null,
    val scanSessionId: String = ""
)

sealed interface PrescriptionUiEvent {
    data object OpenProcessing : PrescriptionUiEvent
    data class OpenReview(val id: Long) : PrescriptionUiEvent
    data class OpenVerify(val id: Long) : PrescriptionUiEvent
    data object VerifiedDone : PrescriptionUiEvent
}

@HiltViewModel
class PrescriptionViewModel @Inject constructor(
    private val prescriptionRepository: PrescriptionRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val prescriptions: StateFlow<List<Prescription>> = prescriptionRepository.observePrescriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(PrescriptionUiState())
    val uiState: StateFlow<PrescriptionUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PrescriptionUiEvent>()
    val events = _events.asSharedFlow()

    fun updatePatientName(value: String) = _uiState.update { it.copy(patientName = value) }
    fun updateDoctorName(value: String) = _uiState.update { it.copy(doctorName = value) }
    fun togglePreprocess(enabled: Boolean) = _uiState.update { it.copy(preprocessEnabled = enabled) }
    fun updateNotes(value: String) = _uiState.update { it.copy(pharmacistNotes = value) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    fun setPickedDocument(context: Context, uri: Uri, mimeType: String?) {
        val isPdf = mimeType?.contains("pdf", ignoreCase = true) == true || uri.toString().lowercase().endsWith(".pdf")
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                if (isPdf) {
                    PrescriptionOcrParser.renderPdfFirstPage(context, uri)
                } else {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
            }
            val sessionId = java.util.UUID.randomUUID().toString()
            _uiState.update {
                it.copy(
                    selectedUri = uri,
                    selectedFileType = if (isPdf) "PDF" else "IMAGE",
                    previewBitmap = bitmap,
                    activePrescription = null,
                    editableItems = emptyList(),
                    pharmacistNotes = "",
                    statusMessage = null,
                    scanSessionId = sessionId,
                    errorMessage = if (bitmap == null) "Could not preview selected file. Try JPG, PNG, or single-page PDF." else null
                )
            }
        }
    }

    fun setCapturedFile(file: File) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            }
            val sessionId = java.util.UUID.randomUUID().toString()
            _uiState.update {
                it.copy(
                    selectedUri = Uri.fromFile(file),
                    selectedFileType = "IMAGE",
                    previewBitmap = bitmap,
                    activePrescription = null,
                    editableItems = emptyList(),
                    pharmacistNotes = "",
                    statusMessage = null,
                    scanSessionId = sessionId,
                    errorMessage = if (bitmap == null) "Could not decode captured photo. Please retake." else null
                )
            }
            if (bitmap != null) {
                _events.emit(PrescriptionUiEvent.OpenProcessing)
            }
        }
    }

    fun startOcrProcessing(context: Context, useSyntheticSample: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null, processingStage = "Preprocessing prescription...") }
            val result = withContext(Dispatchers.IO) {
                if (useSyntheticSample) {
                    val sampleText = """
                        SYNTHETIC DEMO PRESCRIPTION
                        Patient: Demo Patient
                        Dr. R. Subramanian (Demo)
                        1. Tab Paracetamol 500mg - 1-0-1 x 5 days
                        2. Tab Cetirizine 10mg - 0-0-1 x 3 days
                        3. Tab Pantoprazole 40mg - 1-0-0 x 7 days
                    """.trimIndent()
                    Triple("", "TEXT", sampleText)
                } else {
                    val rawBitmap = _uiState.value.previewBitmap
                        ?: return@withContext null
                    val processed = if (_uiState.value.preprocessEnabled) {
                        PrescriptionOcrParser.preprocessBitmap(rawBitmap)
                    } else {
                        rawBitmap
                    }
                    // Save a compressed local copy for review screen display
                    val dir = File(context.filesDir, "prescriptions").apply { mkdirs() }
                    val savedFile = File(dir, "rx_${System.currentTimeMillis()}.jpg")
                    runCatching {
                        FileOutputStream(savedFile).use { processed.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                    }
                    _uiState.update { it.copy(processingStage = "Running ML Kit Text Recognition...") }
                    val ocrText = runMlKitOcr(processed)
                    Triple(Uri.fromFile(savedFile).toString(), _uiState.value.selectedFileType, ocrText)
                }
            }

            if (result == null) {
                _uiState.update { it.copy(isProcessing = false, errorMessage = "No readable image or PDF selected.") }
                return@launch
            }

            val (savedUri, fileType, ocrText) = result
            _uiState.update { it.copy(processingStage = "Extracting medicines & dosages...") }
            val extracted = PrescriptionOcrParser.parse(ocrText).ifEmpty {
                listOf(ExtractedMedicineItem("", "", "", ""))
            }
            prescriptionRepository.createPrescriptionDraft(
                patientName = _uiState.value.patientName,
                doctorName = _uiState.value.doctorName,
                fileUri = savedUri,
                fileType = fileType,
                rawOcrText = ocrText,
                extractedItems = extracted
            ).onSuccess { draftId ->
                _uiState.update { it.copy(isProcessing = false, errorMessage = null) }
                _events.emit(PrescriptionUiEvent.OpenReview(draftId))
            }.onFailure { err ->
                _uiState.update { it.copy(isProcessing = false, errorMessage = err.message ?: "Failed to save OCR draft.") }
            }
        }
    }

    private suspend fun runMlKitOcr(bitmap: Bitmap): String = suspendCancellableCoroutine { cont ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(inputImage)
            .addOnSuccessListener { result ->
                recognizer.close()
                if (cont.isActive) cont.resume(result.text.orEmpty())
            }
            .addOnFailureListener {
                recognizer.close()
                if (cont.isActive) cont.resume("")
            }
    }

    fun loadPrescription(id: Long) {
        viewModelScope.launch {
            val rx = prescriptionRepository.getPrescription(id)
            if (rx != null) {
                _uiState.update {
                    it.copy(
                        activePrescription = rx,
                        patientName = rx.patientName,
                        doctorName = rx.doctorName,
                        editableItems = rx.extractedItems.ifEmpty { listOf(ExtractedMedicineItem("", "", "", "")) },
                        pharmacistNotes = rx.pharmacistNotes,
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update { it.copy(errorMessage = "Prescription record not found.") }
            }
        }
    }

    fun updateItem(index: Int, updated: ExtractedMedicineItem) {
        _uiState.update { state ->
            state.copy(editableItems = state.editableItems.mapIndexed { i, item -> if (i == index) updated else item })
        }
    }

    fun addEmptyItem() {
        _uiState.update { it.copy(editableItems = it.editableItems + ExtractedMedicineItem("", "", "", "")) }
    }

    fun removeItem(index: Int) {
        _uiState.update { state ->
            val next = state.editableItems.filterIndexed { i, _ -> i != index }
            state.copy(editableItems = next.ifEmpty { listOf(ExtractedMedicineItem("", "", "", "")) })
        }
    }

    fun saveReviewAndProceedToVerify() {
        val rx = _uiState.value.activePrescription ?: return
        val cleaned = _uiState.value.editableItems.filter { it.name.isNotBlank() }
        if (cleaned.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Add at least one medicine name before verification.") }
            return
        }
        viewModelScope.launch {
            prescriptionRepository.updatePrescriptionReview(
                id = rx.id,
                patientName = _uiState.value.patientName,
                doctorName = _uiState.value.doctorName,
                items = cleaned,
                notes = _uiState.value.pharmacistNotes
            ).onSuccess {
                _events.emit(PrescriptionUiEvent.OpenVerify(rx.id))
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun verifyPrescription(id: Long) {
        viewModelScope.launch {
            val user = authRepository.currentSession.firstOrNull()?.pharmacist?.fullName ?: "Authorized Pharmacist"
            prescriptionRepository.verifyPrescription(id, user, _uiState.value.pharmacistNotes)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Prescription verified and saved.") }
                    _events.emit(PrescriptionUiEvent.VerifiedDone)
                }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun rejectPrescription(id: Long) {
        viewModelScope.launch {
            prescriptionRepository.rejectPrescription(id, _uiState.value.pharmacistNotes.ifBlank { "Rejected during pharmacist review" })
                .onSuccess { _events.emit(PrescriptionUiEvent.VerifiedDone) }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }
}
