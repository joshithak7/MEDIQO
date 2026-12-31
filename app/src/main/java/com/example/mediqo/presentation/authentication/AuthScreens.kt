package com.example.mediqo.presentation.authentication

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.mediqo.domain.model.UserRole
import com.example.mediqo.presentation.components.AppCard
import com.example.mediqo.presentation.components.AppDropdownField
import com.example.mediqo.presentation.components.AppErrorStateCard
import com.example.mediqo.presentation.components.AppLavenderBadge
import com.example.mediqo.presentation.components.AppLavenderButton
import com.example.mediqo.presentation.components.AppLavenderCard
import com.example.mediqo.presentation.components.AppPasswordField
import com.example.mediqo.presentation.components.AppPrimaryButton
import com.example.mediqo.presentation.components.AppSecondaryButton
import com.example.mediqo.presentation.components.AppSuccessBadge
import com.example.mediqo.presentation.components.AppTextActionButton
import com.example.mediqo.presentation.components.AppTextField
import com.example.mediqo.presentation.components.AppTopBar
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography

// SCREEN 1: Welcome Screen
@Composable
fun WelcomeScreen(
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit,
    onLoginSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthUiEvent.NavigateToLoginSuccess) onLoginSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.VerticalPurpleHeaderGradient)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(AppDimensions.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(92.dp),
                shape = RoundedCornerShape(28.dp),
                color = AppColors.Surface,
                shadowElevation = AppDimensions.ElevationLG
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LocalPharmacy,
                               contentDescription = "MEDIQO Logo",
                        tint = AppColors.PrimaryPurple,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppDimensions.SpaceLG))
            Text(
                text = "MEDIQO",
                style = AppTypography.DisplayLarge,
                color = AppColors.TextOnPurple
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Smart Pharmacy. Smarter Management.",
                style = AppTypography.TitleMedium,
                color = AppColors.LightLavender,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(AppDimensions.SpaceLG))
            AppCard(containerColor = AppColors.Surface.copy(alpha = 0.14f), borderColor = AppColors.LightLavender.copy(alpha = 0.25f)) {
                WelcomeFeatureRow(Icons.Rounded.VerifiedUser, "AI Prescription OCR with mandatory verification")
                Spacer(modifier = Modifier.height(10.dp))
                WelcomeFeatureRow(Icons.Rounded.HealthAndSafety, "Batch expiry shield, low-stock alerts & billing")
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceSM)
        ) {
            AppPrimaryButton(
                text = "Pharmacist Sign In",
                onClick = onGoToLogin,
                containerColor = AppColors.Surface,
                contentColor = AppColors.DeepPurple
            )
            AppSecondaryButton(
                text = "Create Pharmacist Account",
                onClick = onGoToRegister,
                borderColor = AppColors.LightLavender,
                contentColor = AppColors.Surface
            )
            AppLavenderButton(
                text = if (state.isLoading) "Preparing Demo..." else "Launch Local Demo Workspace",
                onClick = { viewModel.launchLocalDemoWorkspace() },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
                height = AppDimensions.ButtonHeight
            )
            Text(
                text = "Offline demo uses synthetic records & Keystore-encrypted session tokens.",
                style = AppTypography.LabelSmall,
                color = AppColors.LightLavender.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WelcomeFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AppColors.LightLavender, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = AppTypography.BodySmall, color = AppColors.Surface)
    }
}

// SCREEN 2: Pharmacist Login
@Composable
fun PharmacistLoginScreen(
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onGoToRegister: () -> Unit,
    onLoginSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthUiEvent.NavigateToLoginSuccess) onLoginSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(
            title = "Pharmacist Login",
            subtitle = "MediSecure Authentication",
            onBackClick = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            AppLavenderCard {
                AppLavenderBadge("Protected Access", showDot = true)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Welcome back", style = AppTypography.HeadlineLarge, color = AppColors.DeepPurple)
                Text(
                    "Sign in with your registered pharmacist email and password.",
                    style = AppTypography.BodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.infoMessage != null) {
                AppCard(containerColor = AppColors.SuccessGreenBg, borderColor = AppColors.SuccessGreen.copy(alpha = 0.4f)) {
                    Text(state.infoMessage!!, style = AppTypography.BodyMedium, color = AppColors.SuccessGreen)
                }
            }

            if (state.generalError != null) {
                AppErrorStateCard(message = state.generalError!!)
            }

            AppCard {
                AppTextField(
                    value = state.email,
                    onValueChange = viewModel::updateEmail,
                    label = "Email Address",
                    placeholder = "pharmacist@pharmacy.com",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = state.emailError,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                AppPasswordField(
                    value = state.password,
                    onValueChange = viewModel::updatePassword,
                    label = "Password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = state.passwordError,
                    imeAction = ImeAction.Done
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    AppTextActionButton(text = "Forgot Password?", onClick = onForgotPassword)
                }
                Spacer(modifier = Modifier.height(AppDimensions.SpaceXS))
                AppPrimaryButton(
                    text = "Sign In Securely",
                    isLoading = state.isLoading,
                    onClick = viewModel::login
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New pharmacist?", style = AppTypography.BodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppTextActionButton(text = "Register Account", onClick = onGoToRegister)
            }
        }
    }
}

// Helper Screen: Register Pharmacist Account (avoids hardcoded passwords)
@Composable
fun RegisterPharmacistScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthUiEvent.NavigateToLoginSuccess) onLoginSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(
            title = "Create Account",
            subtitle = "Register Pharmacist / Owner",
            onBackClick = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (state.generalError != null) {
                AppErrorStateCard(message = state.generalError!!)
            }
            AppCard {
                AppTextField(value = state.fullName, onValueChange = viewModel::updateFullName, label = "Full Name", leadingIcon = Icons.Rounded.Person)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppTextField(value = state.email, onValueChange = viewModel::updateEmail, label = "Email Address", leadingIcon = Icons.Rounded.Email, errorText = state.emailError, keyboardType = KeyboardType.Email)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppTextField(value = state.phone, onValueChange = viewModel::updatePhone, label = "Phone Number", leadingIcon = Icons.Rounded.Phone, keyboardType = KeyboardType.Phone)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppTextField(value = state.licenseNumber, onValueChange = viewModel::updateLicense, label = "Drug License / Registration No.", leadingIcon = Icons.Rounded.Badge)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppDropdownField(
                    label = "Role",
                    selectedItem = state.selectedRole,
                    items = UserRole.entries,
                    itemLabel = { it.displayName },
                    onItemSelected = viewModel::updateRole
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppPasswordField(value = state.password, onValueChange = viewModel::updatePassword, label = "Create Password", leadingIcon = Icons.Rounded.Lock, errorText = state.passwordError, imeAction = ImeAction.Next)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppPasswordField(value = state.confirmPassword, onValueChange = viewModel::updateConfirmPassword, label = "Confirm Password", leadingIcon = Icons.Rounded.Lock, errorText = state.confirmError)
                Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                AppPrimaryButton(
                    text = "Register & Enter MEDIQO",
                    isLoading = state.isLoading,
                    onClick = viewModel::register
                )
            }
        }
    }
}

// SCREEN 3: Forgot Password
@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onCodeGenerated: (email: String, demoCode: String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthUiEvent.NavigateToReset) {
                onCodeGenerated(event.email, event.demoCode)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(title = "Forgot Password", subtitle = "Verify your email", onBackClick = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            AppLavenderCard {
                Text("Account Recovery", style = AppTypography.HeadlineMedium, color = AppColors.DeepPurple)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Enter your registered email address to generate a time-limited 6-digit reset verification code.",
                    style = AppTypography.BodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.generalError != null) {
                AppErrorStateCard(message = state.generalError!!)
            }
            AppCard {
                AppTextField(
                    value = state.email,
                    onValueChange = viewModel::updateEmail,
                    label = "Registered Email",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = state.emailError,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                AppPrimaryButton(
                    text = "Send Verification Code",
                    isLoading = state.isLoading,
                    onClick = viewModel::requestPasswordReset
                )
            }
        }
    }
}

// SCREEN 4: Reset Password
@Composable
fun ResetPasswordScreen(
    email: String,
    demoCode: String,
    onBack: () -> Unit,
    onPasswordResetDone: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AuthUiEvent.NavigateToLogin) onPasswordResetDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        AppTopBar(title = "Reset Password", subtitle = email, onBackClick = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(AppDimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
        ) {
            if (demoCode.isNotBlank() && demoCode != "NONE") {
                AppLavenderCard {
                    AppLavenderBadge("Demo Mode Verification", showDot = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "No SMTP server is configured in offline mode. Use verification code: $demoCode",
                        style = AppTypography.BodyMedium,
                        color = AppColors.DeepPurple
                    )
                }
            }
            if (state.generalError != null) {
                AppErrorStateCard(message = state.generalError!!)
            }
            AppCard {
                AppTextField(
                    value = state.verificationCode,
                    onValueChange = viewModel::updateVerificationCode,
                    label = "6-Digit Verification Code",
                    leadingIcon = Icons.Rounded.Pin,
                    keyboardType = KeyboardType.Number
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppPasswordField(
                    value = state.password,
                    onValueChange = viewModel::updatePassword,
                    label = "New Password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = state.passwordError,
                    imeAction = ImeAction.Next
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
                AppPasswordField(
                    value = state.confirmPassword,
                    onValueChange = viewModel::updateConfirmPassword,
                    label = "Confirm New Password",
                    leadingIcon = Icons.Rounded.Lock,
                    errorText = state.confirmError
                )
                Spacer(modifier = Modifier.height(AppDimensions.SpaceMD))
                AppPrimaryButton(
                    text = "Verify & Reset Password",
                    isLoading = state.isLoading,
                    onClick = { viewModel.resetPassword(email) }
                )
            }
        }
    }
}

// SCREEN 5: Login Success
@Composable
fun LoginSuccessScreen(
    onEnterDashboard: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val session by viewModel.session.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(AppDimensions.SpaceXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(AppColors.SuccessGreenBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Authenticated",
                tint = AppColors.SuccessGreen,
                modifier = Modifier.size(62.dp)
            )
        }
        Spacer(modifier = Modifier.height(AppDimensions.SpaceLG))
        AppSuccessBadge("Session Encrypted")
        Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
        Text(
            text = "Authentication Successful",
            style = AppTypography.HeadlineLarge.copy(fontWeight = FontWeight.Bold),
            color = AppColors.DeepPurple,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppDimensions.SpaceXS))
        Text(
            text = "Signed in as ${session?.pharmacist?.fullName ?: "Pharmacist"} (${session?.pharmacist?.role?.displayName ?: "Authorized"}).",
            style = AppTypography.BodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (session?.isOfflineDemoSession == true) {
            Spacer(modifier = Modifier.height(AppDimensions.SpaceSM))
            AppLavenderBadge("Offline Room Demo Mode")
        }
        Spacer(modifier = Modifier.height(AppDimensions.SpaceXXL))
        AppPrimaryButton(
            text = "Open MediDashboard",
            onClick = onEnterDashboard
        )
    }
}
