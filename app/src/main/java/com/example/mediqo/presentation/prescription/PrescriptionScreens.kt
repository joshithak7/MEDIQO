package com.example.mediqo.presentation.prescription

import androidx.compose.material3.MaterialTheme

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.mediqo.domain.model.ExtractedMedicineItem
import com.example.mediqo.domain.model.PrescriptionStatus
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDangerButton
import com.example.mediqo.presentation.components.AppErrorBadge
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppOcrPulseIndicator
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSecondaryButton
import com.example.mediqo.presentation.components.AppSectionHeader
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.presentation.components.AppWarningBadge
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import java.io.File

// SCREEN 11: Prescription Scanner Camera
@Composable
fun PrescriptionCameraScreen(
    onNavigate: (String) -> Unit,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: PrescriptionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prescriptions by viewModel.prescriptions.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PrescriptionUiEvent.OpenProcessing -> onNavigate(Routes.RX_PROCESSING)
                is PrescriptionUiEvent.OpenReview -> onNavigate(Routes.rxReview(event.id))
                else -> Unit
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = "MediScan AI",
            subtitle = "CameraX Prescription Scanner",
            actions = {
                IconButton(onClick = { onNavigate(Routes.RX_UPLOAD) }) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = "Upload prescription", tint = AppColors.Surface)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppDimensions.ScreenPadding,
                end = AppDimensions.ScreenPadding,
                top = AppDimensions.SpaceMD,
                bottom = innerPadding.calculateBottomPadding() + AppDimensions.SpaceLG
            ),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard {
                    if (hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                                .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                                .background(AppColors.DeepPurple)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val future = ProcessCameraProvider.getInstance(ctx)
                                    future.addListener({
                                        runCatching {
                                            val provider = future.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val capture = ImageCapture.Builder()
                                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                                .build()
                                            imageCapture = capture
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                capture
                                            )
                                        }.onFailure { captureError = "Camera preview unavailable on this device. Use Upload instead." }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        AppPrimaryButton(
                            text = "Capture & Scan Prescription",
                            icon = Icons.Rounded.CameraAlt,
                            modifier = Modifier.semantics(mergeDescendants = true) {},
                            onClick = {
                                val cap = imageCapture
                                if (cap == null) {
                                    captureError = "Camera is still initializing."
                                    return@AppPrimaryButton
                                }
                                val dir = File(context.cacheDir, "captures").apply { mkdirs() }
                                val outFile = File(dir, "rx_cap_${System.currentTimeMillis()}.jpg")
                                val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                cap.takePicture(
                                    opts,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            viewModel.setCapturedFile(outFile)
                                        }
                                        override fun onError(exception: ImageCaptureException) {
                                            captureError = "Capture failed: ${exception.message}"
                                        }
                                    }
                                )
                            }
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = AppColors.PrimaryPurple, modifier = Modifier.size(56.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Camera Permission Needed", style = AppTypography.TitleLarge, color = AppColors.DeepPurple)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Allow camera access to scan prescriptions directly, or upload JPG/PNG/PDF files.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(14.dp))
                            AppPrimaryButton(text = "Enable Camera", onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) })
                        }
                    }

                    if (captureError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AppErrorStateCard(message = captureError!!)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppSecondaryButton(
                            text = "Upload File",
                            icon = Icons.Rounded.UploadFile,
                            onClick = { onNavigate(Routes.RX_UPLOAD) },
                            modifier = Modifier.weight(1f)
                        )
                        AppLavenderButton(
                            text = "Demo OCR",
                            onClick = { viewModel.startOcrProcessing(context, useSyntheticSample = true) },
                            modifier = Modifier.weight(1f),
                            height = AppDimensions.ButtonHeight
                        )
                    }
                }
            }

            item {
                AppLavenderCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AppColors.WarningOrange)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "OCR extractions are drafts only. Pharmacist review & verification is mandatory before dispensing.",
                            style = AppTypography.BodySmall,
                            color = AppColors.DeepPurple
                        )
                    }
                }
            }

            item { AppSectionHeader("Recent Prescriptions") }
            items(prescriptions, key = { it.id }) { rx ->
                AppCard(onClick = { onNavigate(Routes.rxReview(rx.id)) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rx.patientName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${rx.prescriptionCode} • ${rx.extractedItems.size} medicine(s)", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when (rx.status) {
                            PrescriptionStatus.VERIFIED -> AppSuccessBadge("Verified")
                            PrescriptionStatus.PENDING_REVIEW -> AppWarningBadge("Review")
                            PrescriptionStatus.REJECTED -> AppErrorBadge("Rejected")
                        }
                    }
                }
            }
        }
    }
}

// SCREEN 12: Upload Prescription (JPG, PNG, PDF)
@Composable
fun UploadPrescriptionScreen(
    onBack: () -> Unit,
    onStartProcessing: () -> Unit,
    viewModel: PrescriptionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri)
            viewModel.setPickedDocument(context, uri, mime)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PrescriptionUiEvent.OpenProcessing) onStartProcessing()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Upload Prescription", subtitle = "JPG, PNG, or PDF supported", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard {
                    if (state.previewBitmap != null) {
                        Image(
                            bitmap = state.previewBitmap!!.asImageBitmap(),
                            contentDescription = "Selected prescription preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                                .background(AppColors.SurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AppLavenderBadge("${state.selectedFileType} Ready for OCR")
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = AppColors.PrimaryPurple, modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Select JPG, PNG, or PDF", style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Files are processed locally on-device with ML Kit OCR.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    AppSecondaryButton(
                        text = "Choose File from Device",
                        icon = Icons.Rounded.UploadFile,
                        onClick = { filePicker.launch(arrayOf("image/jpeg", "image/png", "application/pdf")) }
                    )
                }
            }

            item {
                AppCard {
                    AppTextField(value = state.patientName, onValueChange = viewModel::updatePatientName, label = "Patient Name (Synthetic / Demo)")
                    Spacer(modifier = Modifier.height(12.dp))
                    AppTextField(value = state.doctorName, onValueChange = viewModel::updateDoctorName, label = "Prescribing Doctor")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Grayscale Contrast Preprocessing", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Improves OCR clarity on dim scans", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.preprocessEnabled,
                            onCheckedChange = viewModel::togglePreprocess,
                            colors = SwitchDefaults.colors(checkedThumbColor = AppColors.Surface, checkedTrackColor = AppColors.PrimaryPurple)
                        )
                    }
                }
            }

            if (state.errorMessage != null) {
                item { AppErrorStateCard(state.errorMessage!!) }
            }

            item {
                AppPrimaryButton(
                    text = "Process with ML Kit OCR",
                    enabled = state.previewBitmap != null,
                    onClick = onStartProcessing
                )
            }
        }
    }
}

// SCREEN 13: OCR Processing
@Composable
fun OcrProcessingScreen(
    onBack: () -> Unit,
    onReviewReady: (Long) -> Unit,
    viewModel: PrescriptionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        if (state.previewBitmap != null && !state.isProcessing) {
            viewModel.startOcrProcessing(context, useSyntheticSample = false)
        }
        viewModel.events.collect { event ->
            if (event is PrescriptionUiEvent.OpenReview) onReviewReady(event.id)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "OCR Processing", subtitle = "Extracting structured draft", onBackClick = onBack)
        Box(
            modifier = Modifier.fillMaxSize().padding(AppDimensions.SpaceXL),
            contentAlignment = Alignment.Center
        ) {
            if (state.errorMessage != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppErrorStateCard(state.errorMessage!!)
                    AppPrimaryButton(text = "Use Synthetic Demo Sample", onClick = {
                        viewModel.startOcrProcessing(context, useSyntheticSample = true)
                    })
                }
            } else {
                AppOcrPulseIndicator(
                    statusText = if (state.isProcessing) state.processingStage else "Ready to scan prescription"
                )
            }
        }
    }
}

// SCREEN 14: Extracted Prescription Review
@Composable
fun ExtractedPrescriptionReviewScreen(
    prescriptionId: Long,
    onBack: () -> Unit,
    onProceedToVerify: (Long) -> Unit,
    viewModel: PrescriptionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(prescriptionId) { viewModel.loadPrescription(prescriptionId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PrescriptionUiEvent.OpenVerify) onProceedToVerify(event.id)
        }
    }

    val rx = state.activePrescription
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(
            title = "Review OCR Extraction",
            subtitle = rx?.prescriptionCode ?: "Loading...",
            onBackClick = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppLavenderCard {
                    Text("Mandatory Verification Required", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                    Text("Compare every medicine name, dosage, frequency, and duration against the original document before approving.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (rx != null && rx.fileUri.isNotBlank()) {
                item {
                    AppCard {
                        Text("Original Prescription", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        AsyncImage(
                            model = rx.fileUri,
                            contentDescription = "Original prescription scan",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(AppDimensions.RadiusMD))
                                .background(AppColors.SurfaceVariant)
                        )
                    }
                }
            }
            item {
                AppCard {
                    AppTextField(value = state.patientName, onValueChange = viewModel::updatePatientName, label = "Patient Name")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(value = state.doctorName, onValueChange = viewModel::updateDoctorName, label = "Doctor Name")
                }
            }
            item {
                AppSectionHeader("Extracted Medicines (Editable)", actionText = "+ Add Row", onActionClick = viewModel::addEmptyItem)
            }
            items(state.editableItems.size) { index ->
                val item = state.editableItems[index]
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Medicine #${index + 1}", style = AppTypography.TitleSmall, color = AppColors.PrimaryPurple)
                        IconButton(onClick = { viewModel.removeItem(index) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove row", tint = AppColors.ErrorRed)
                        }
                    }
                    AppTextField(
                        value = item.name,
                        onValueChange = { viewModel.updateItem(index, item.copy(name = it)) },
                        label = "Medicine Name"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(
                            value = item.dosage,
                            onValueChange = { viewModel.updateItem(index, item.copy(dosage = it)) },
                            label = "Dosage",
                            modifier = Modifier.weight(1f)
                        )
                        AppTextField(
                            value = item.duration,
                            onValueChange = { viewModel.updateItem(index, item.copy(duration = it)) },
                            label = "Duration",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AppTextField(
                        value = item.frequency,
                        onValueChange = { viewModel.updateItem(index, item.copy(frequency = it)) },
                        label = "Frequency (e.g., 1-0-1)"
                    )
                }
            }
            if (rx != null && rx.rawOcrText.isNotBlank()) {
                item {
                    AppCard {
                        Text("Raw OCR Text Output", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(rx.rawOcrText, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (state.errorMessage != null) {
                item { AppErrorStateCard(state.errorMessage!!) }
            }
            item {
                AppPrimaryButton(
                    text = "Continue to Pharmacist Verification",
                    icon = Icons.Rounded.VerifiedUser,
                    onClick = viewModel::saveReviewAndProceedToVerify
                )
            }
        }
    }
}

// SCREEN 15: Pharmacist Verification
@Composable
fun PharmacistVerificationScreen(
    prescriptionId: Long,
    onBack: () -> Unit,
    onCompleted: () -> Unit,
    viewModel: PrescriptionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(prescriptionId) { viewModel.loadPrescription(prescriptionId) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is PrescriptionUiEvent.VerifiedDone) onCompleted()
        }
    }

    var checkOriginal by remember { mutableStateOf(false) }
    var checkDosage by remember { mutableStateOf(false) }
    var checkSafety by remember { mutableStateOf(false) }
    val allChecked = checkOriginal && checkDosage && checkSafety

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Pharmacist Verification", subtitle = "Final approval gate", onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            item {
                AppCard {
                    Text(state.patientName.ifBlank { "Patient" }, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                    Text("Doctor: ${state.doctorName}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    state.editableItems.filter { it.name.isNotBlank() }.forEach { med ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(med.name, style = AppTypography.BodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                            Text("${med.dosage} • ${med.frequency}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                AppCard {
                    Text("Verification Checklist", style = AppTypography.TitleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    CheckRow("I matched every item against the original prescription.", checkOriginal) { checkOriginal = it }
                    CheckRow("Dosage strength, frequency, and duration are accurate.", checkDosage) { checkDosage = it }
                    CheckRow("No obvious contraindications or illegible entries remain.", checkSafety) { checkSafety = it }
                    Spacer(modifier = Modifier.height(8.dp))
                    AppTextField(
                        value = state.pharmacistNotes,
                        onValueChange = viewModel::updateNotes,
                        label = "Pharmacist Notes",
                        singleLine = false,
                        maxLines = 3
                    )
                }
            }
            item {
                AppPrimaryButton(
                    text = "Approve & Save Verified Prescription",
                    enabled = allChecked,
                    onClick = { viewModel.verifyPrescription(prescriptionId) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                AppDangerButton(
                    text = "Reject Prescription",
                    outlined = true,
                    onClick = { viewModel.rejectPrescription(prescriptionId) }
                )
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = AppColors.SuccessGreen)
        )
        Text(label, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}
