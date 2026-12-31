package com.example.mediqo.presentation.settings

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediqo.data.local.prefs.PreferencesManager
import com.example.mediqo.domain.model.AppSettings
import com.example.mediqo.domain.model.Pharmacist
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.model.UserRole
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.repository.SettingsRepository
import com.example.mediqo.domain.usecase.ValidateAuthInputUseCase
import com.example.mediqo.presentation.components.ThemePreviewCard
import com.example.mediqo.theme.ThemeMode
import com.example.mediqo.navigation.Routes
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppConfirmationDialog
import com.example.mediqo.presentation.components.AppDangerButton
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppPasswordField
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val validator: ValidateAuthInputUseCase,
    private val okHttpClient: OkHttpClient,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val themeMode: StateFlow<ThemeMode> = preferencesManager.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesManager.saveThemeMode(mode)
            _message.value = "Appearance set to ${mode.label}."
        }
    }

    val profile: StateFlow<PharmacyProfile> = settingsRepository.pharmacyProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PharmacyProfile())

    val teamMembers: StateFlow<List<Pharmacist>> = authRepository.observeTeamMembers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun saveProfile(updated: PharmacyProfile) {
        viewModelScope.launch {
            settingsRepository.updatePharmacyProfile(updated)
            _message.value = "Pharmacy profile saved."
            _error.value = null
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
            _message.value = "Preferences updated."
        }
    }

    fun testBackendConnection(baseUrl: String) {
        viewModelScope.launch {
            _message.value = null
            _error.value = null
            val healthUrl = "${baseUrl.trimEnd('/')}/health"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder().url(healthUrl).get().build()
                    okHttpClient.newCall(req).execute().use { res ->
                        if (res.isSuccessful) "Connected to Flask API (${res.code})" else "Server returned HTTP ${res.code}"
                    }
                }
            }
            result.onSuccess { _message.value = it }
                .onFailure { _error.value = "Could not reach $healthUrl — Demo Mode remains active." }
        }
    }

    fun toggleMemberActive(member: Pharmacist) {
        viewModelScope.launch {
            authRepository.updateMemberRole(member.id, member.role, !member.isActive)
        }
    }

    fun changePassword(current: String, newPass: String, confirm: String) {
        val passErr = validator.validatePassword(newPass)
        val confErr = validator.validateConfirmPassword(newPass, confirm)
        if (current.isBlank()) { _error.value = "Enter your current password."; return }
        if (passErr != null) { _error.value = passErr; return }
        if (confErr != null) { _error.value = confErr; return }
        viewModelScope.launch {
            authRepository.changePassword(current, newPass)
                .onSuccess { _message.value = "Password updated successfully."; _error.value = null }
                .onFailure { _error.value = it.message }
        }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.logout() }
    }

    fun clearFeedback() { _message.value = null; _error.value = null }
}

@Composable
fun SettingsHubScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onSignOut: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsState()
    var showLogout by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Workspace Settings", subtitle = profile.pharmacyName, onBackClick = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            item {
                AppLavenderCard {
                    Text(profile.pharmacyName, style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                    Text("DL: ${profile.drugLicenseNo} • Owner: ${profile.ownerName}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { SettingsRowItem("Pharmacy Profile", "Business details, GST & license", Icons.Rounded.Store) { onNavigate(Routes.SETTINGS_PROFILE) } }
            item { SettingsRowItem("Team & Permissions", "Pharmacist roles & account status", Icons.Rounded.Groups) { onNavigate(Routes.SETTINGS_TEAM) } }
            item { SettingsRowItem("Notifications & Security", "Alerts, Flask API URL & demo mode", Icons.Rounded.Notifications) { onNavigate(Routes.SETTINGS_SECURITY) } }
            item { SettingsRowItem("Change Password", "Update your salted credential hash", Icons.Rounded.Lock) { onNavigate(Routes.SETTINGS_PASSWORD) } }
            item { SettingsRowItem("Help & Support", "Project docs, backend guide & FAQs", Icons.AutoMirrored.Rounded.HelpOutline) { onNavigate(Routes.SETTINGS_HELP) } }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                AppDangerButton(text = "Sign Out", icon = Icons.AutoMirrored.Rounded.Logout, outlined = true, onClick = { showLogout = true })
            }
        }
    }

    if (showLogout) {
        AppConfirmationDialog(
            title = "Sign Out?",
            message = "This clears your encrypted session token on this device.",
            confirmText = "Sign Out",
            isDestructive = true,
            onConfirm = { showLogout = false; viewModel.signOut(); onSignOut() },
            onDismiss = { showLogout = false }
        )
    }
}

@Composable
private fun SettingsRowItem(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = AppColors.PrimaryPurple)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = AppColors.TextMuted)
        }
    }
}

@Composable
fun PharmacyProfileScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsState()
    val msg by viewModel.message.collectAsState()
    var name by remember(profile) { mutableStateOf(profile.pharmacyName) }
    var owner by remember(profile) { mutableStateOf(profile.ownerName) }
    var license by remember(profile) { mutableStateOf(profile.drugLicenseNo) }
    var gst by remember(profile) { mutableStateOf(profile.gstNumber) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var address by remember(profile) { mutableStateOf(profile.address) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Pharmacy Profile", subtitle = "Appears on PDF invoices & reports", onBackClick = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(AppDimensions.ScreenPadding), verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)) {
            if (msg != null) item { AppLavenderCard(onClick = viewModel::clearFeedback) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.DeepPurple) } }
            item {
                AppCard {
                    AppTextField(name, { name = it }, "Pharmacy Name")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(owner, { owner = it }, "Owner / Chief Pharmacist")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(license, { license = it }, "Drug License Number")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(gst, { gst = it }, "GST Number")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(phone, { phone = it }, "Phone Number")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(email, { email = it }, "Business Email")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppTextField(address, { address = it }, "Full Address", singleLine = false, maxLines = 3)
                }
            }
            item {
                AppPrimaryButton(text = "Save Profile", onClick = {
                    viewModel.saveProfile(PharmacyProfile(name, owner, license, gst, phone, email, address))
                })
            }
        }
    }
}

@Composable
fun TeamPermissionsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val members by viewModel.teamMembers.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Team & Permissions", subtitle = "${members.size} registered account(s)", onBackClick = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(AppDimensions.ScreenPadding), verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)) {
            items(members, key = { it.id }) { m ->
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.fullName, style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${m.email} • Lic: ${m.licenseNumber}", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            AppLavenderBadge(m.role.displayName)
                        }
                        if (m.role != UserRole.OWNER) {
                            Switch(checked = m.isActive, onCheckedChange = { viewModel.toggleMemberActive(m) }, colors = SwitchDefaults.colors(checkedTrackColor = AppColors.SuccessGreen))
                        } else {
                            AppSuccessBadge("Owner")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsSecurityScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val s by viewModel.settings.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val msg by viewModel.message.collectAsState()
    val err by viewModel.error.collectAsState()
    var serverUrl by remember(s) { mutableStateOf(s.serverBaseUrl) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Notifications & Security", subtitle = "Appearance, alerts & API endpoint", onBackClick = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(AppDimensions.ScreenPadding), verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)) {
            if (msg != null) item { AppLavenderCard(onClick = viewModel::clearFeedback) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.SuccessGreen) } }
            if (err != null) item { AppErrorStateCard(err!!) }
            item {
                AppCard {
                    Text("Appearance", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Choose Light, Dark, or Follow System theme", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            ThemePreviewCard(
                                mode = mode,
                                selected = themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            item {
                AppCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Room Demo Mode", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Uses local Room DB & Keystore tokens when Flask is offline", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = s.offlineDemoMode, onCheckedChange = { v -> viewModel.updateSettings { it.copy(offlineDemoMode = v) } })
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Stock Notifications", style = AppTypography.TitleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Trigger StockPulse alerts automatically", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = s.lowStockAlertsEnabled, onCheckedChange = { v -> viewModel.updateSettings { it.copy(lowStockAlertsEnabled = v) } })
                    }
                }
            }
            item {
                AppCard {
                    Text("Flask REST Backend URL", style = AppTypography.TitleSmall, color = AppColors.DeepPurple)
                    Spacer(modifier = Modifier.height(8.dp))
                    AppTextField(serverUrl, { serverUrl = it }, "API Base URL")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppPrimaryButton(text = "Save URL", onClick = { viewModel.updateSettings { it.copy(serverBaseUrl = serverUrl.trim()) } }, modifier = Modifier.weight(1f))
                        AppPrimaryButton(text = "Test Health", containerColor = AppColors.DeepPurple, onClick = { viewModel.testBackendConnection(serverUrl) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val msg by viewModel.message.collectAsState()
    val err by viewModel.error.collectAsState()
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        AppTopBar(title = "Change Password", subtitle = "Salted PBKDF2-HMAC-SHA256 hashing", onBackClick = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(AppDimensions.ScreenPadding), verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)) {
            if (msg != null) item { AppLavenderCard(onClick = viewModel::clearFeedback) { Text(msg!!, style = AppTypography.BodySmall, color = AppColors.SuccessGreen) } }
            if (err != null) item { AppErrorStateCard(err!!) }
            item {
                AppCard {
                    AppPasswordField(current, { current = it }, "Current Password")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppPasswordField(newPass, { newPass = it }, "New Password")
                    Spacer(modifier = Modifier.height(10.dp))
                    AppPasswordField(confirm, { confirm = it }, "Confirm New Password")
                    Spacer(modifier = Modifier.height(14.dp))
                    AppPrimaryButton(text = "Update Password", onClick = { viewModel.changePassword(current, newPass, confirm) })
                }
            }
        }
    }
}

@Composable
fun HelpSupportScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = "Help & Support", subtitle = "MEDIQO v1.0.0", onBackClick = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(AppDimensions.ScreenPadding), verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)) {
            item {
                AppLavenderCard {
                    Text("MEDIQO – Smart Pharmacy. Smarter Management.", style = AppTypography.TitleMedium, color = AppColors.DeepPurple)
                    Text("All 10 modules (50 screens) operate offline-first with Room Database and can connect to the bundled Python Flask + MySQL backend.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                AppCard {
                    Text("Quick Guide", style = AppTypography.TitleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Prescription OCR: Always verify ML Kit extractions manually before saving.\n• StockPulse: Never auto-places purchase orders without confirmation.\n• ExpiryShield: Expired batches are excluded from saleable stock and billing.\n• Backend Setup: See backend/README.md for Flask + MySQL mediqo_db setup.", style = AppTypography.BodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
