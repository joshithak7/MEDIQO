package com.example.mediqo.data.repository

import com.example.mediqo.data.local.MediQODatabase
import com.example.mediqo.data.local.entity.PharmacistEntity
import com.example.mediqo.data.local.prefs.PreferencesManager
import com.example.mediqo.data.local.prefs.SecureTokenStorage
import com.example.mediqo.data.mapper.toDomain
import com.example.mediqo.data.remote.LoginRequest
import com.example.mediqo.data.remote.MediQOApiService
import com.example.mediqo.data.remote.RegisterRequest
import com.example.mediqo.data.util.PasswordHasher
import com.example.mediqo.domain.model.AppSettings
import com.example.mediqo.domain.model.AuthSession
import com.example.mediqo.domain.model.Pharmacist
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.domain.model.UserRole
import com.example.mediqo.domain.repository.AuthRepository
import com.example.mediqo.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val db: MediQODatabase,
    private val prefs: PreferencesManager,
    private val tokenStorage: SecureTokenStorage,
    private val apiService: MediQOApiService
) : AuthRepository {

    override val currentSession: Flow<AuthSession?> = prefs.sessionMetaFlow.map { (userId, expiresAt, isDemo) ->
        if (userId == null || expiresAt < System.currentTimeMillis() || tokenStorage.getToken().isNullOrBlank()) {
            null
        } else {
            val entity = db.pharmacistDao().getById(userId)
            entity?.takeIf { it.isActive }?.let {
                AuthSession(
                    pharmacist = it.toDomain(),
                    tokenExpiresAt = expiresAt,
                    isOfflineDemoSession = isDemo
                )
            }
        }
    }

    override suspend fun hasRegisteredAccounts(): Boolean {
        return db.pharmacistDao().count() > 0
    }

    override suspend fun login(email: String, password: String): Result<AuthSession> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val settings = prefs.settingsFlow.first()
        if (!settings.offlineDemoMode) {
            val response = apiService.login(LoginRequest(cleanEmail, password))
            val data = response.data ?: throw IllegalStateException(response.message ?: "Login failed")
            tokenStorage.saveToken(data.token)
            val existing = db.pharmacistDao().getByEmail(cleanEmail)
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hash(password, salt)
            val localId = existing?.id ?: db.pharmacistDao().insert(
                PharmacistEntity(
                    fullName = data.pharmacist.full_name,
                    email = data.pharmacist.email,
                    phone = data.pharmacist.phone,
                    licenseNumber = data.pharmacist.license_number,
                    passwordHash = hash,
                    passwordSalt = salt,
                    role = data.pharmacist.role,
                    isActive = data.pharmacist.is_active
                )
            )
            val expiresAt = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(data.expires_in_seconds)
            prefs.saveSessionMeta(localId, expiresAt, isDemo = false)
            val saved = db.pharmacistDao().getById(localId)!!
            return@runCatching AuthSession(saved.toDomain(), expiresAt, isOfflineDemoSession = false)
        }

        val user = db.pharmacistDao().getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("No account found for $cleanEmail. Register or start a local demo workspace.")
        if (!user.isActive) {
            throw IllegalStateException("This account is deactivated. Contact the pharmacy owner.")
        }
        if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            throw IllegalArgumentException("Invalid email or password.")
        }
        val token = PasswordHasher.generateSessionToken()
        tokenStorage.saveToken(token)
        val expiresAt = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24)
        prefs.saveSessionMeta(user.id, expiresAt, isDemo = true)
        AuthSession(user.toDomain(), expiresAt, isOfflineDemoSession = true)
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        licenseNumber: String,
        password: String,
        role: UserRole
    ): Result<AuthSession> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val settings = prefs.settingsFlow.first()
        if (!settings.offlineDemoMode) {
            val response = apiService.register(
                RegisterRequest(fullName.trim(), cleanEmail, phone.trim(), licenseNumber.trim(), password, role.name)
            )
            val data = response.data ?: throw IllegalStateException(response.message ?: "Registration failed")
            tokenStorage.saveToken(data.token)
            val salt = PasswordHasher.generateSalt()
            val id = db.pharmacistDao().insert(
                PharmacistEntity(
                    fullName = data.pharmacist.full_name,
                    email = data.pharmacist.email,
                    phone = data.pharmacist.phone,
                    licenseNumber = data.pharmacist.license_number,
                    passwordHash = PasswordHasher.hash(password, salt),
                    passwordSalt = salt,
                    role = data.pharmacist.role,
                    isActive = true
                )
            )
            val expiresAt = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(data.expires_in_seconds)
            prefs.saveSessionMeta(id, expiresAt, isDemo = false)
            return@runCatching AuthSession(db.pharmacistDao().getById(id)!!.toDomain(), expiresAt, false)
        }

        if (db.pharmacistDao().getByEmail(cleanEmail) != null) {
            throw IllegalArgumentException("An account with this email already exists.")
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash(password, salt)
        val id = db.pharmacistDao().insert(
            PharmacistEntity(
                fullName = fullName.trim(),
                email = cleanEmail,
                phone = phone.trim(),
                licenseNumber = licenseNumber.trim().ifBlank { "REG-PENDING" },
                passwordHash = hash,
                passwordSalt = salt,
                role = role.name,
                isActive = true
            )
        )
        val token = PasswordHasher.generateSessionToken()
        tokenStorage.saveToken(token)
        val expiresAt = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24)
        prefs.saveSessionMeta(id, expiresAt, isDemo = true)
        AuthSession(db.pharmacistDao().getById(id)!!.toDomain(), expiresAt, isOfflineDemoSession = true)
    }

    override suspend fun initializeLocalDemoSession(displayName: String, email: String): Result<AuthSession> = runCatching {
        val cleanEmail = email.trim().lowercase().ifBlank { "owner@mediqo-demo.local" }
        val cleanName = displayName.trim().ifBlank { "Dr. Ananya Rao" }
        val existing = db.pharmacistDao().getByEmail(cleanEmail)
        val userId = if (existing != null) {
            existing.id
        } else {
            // Generate random non-reusable credential for local demo session (no hardcoded password literal).
            val salt = PasswordHasher.generateSalt()
            val randomSecret = PasswordHasher.generateSessionToken()
            db.pharmacistDao().insert(
                PharmacistEntity(
                    fullName = cleanName,
                    email = cleanEmail,
                    phone = "+91 98765 43210",
                    licenseNumber = "DL-KA-2026-08421",
                    passwordHash = PasswordHasher.hash(randomSecret, salt),
                    passwordSalt = salt,
                    role = UserRole.OWNER.name,
                    isActive = true
                )
            )
        }
        val token = PasswordHasher.generateSessionToken()
        tokenStorage.saveToken(token)
        val expiresAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(7)
        prefs.saveSessionMeta(userId, expiresAt, isDemo = true)
        AuthSession(db.pharmacistDao().getById(userId)!!.toDomain(), expiresAt, isOfflineDemoSession = true)
    }

    override suspend fun requestPasswordReset(email: String): Result<String> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val settings = prefs.settingsFlow.first()
        if (!settings.offlineDemoMode) {
            val res = apiService.forgotPassword(mapOf("email" to cleanEmail))
            return@runCatching res.message ?: "If the email is registered, a verification code has been sent."
        }
        val user = db.pharmacistDao().getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("No account registered with $cleanEmail")
        val code = PasswordHasher.generateVerificationCode()
        val codeHash = PasswordHasher.hash(code, user.passwordSalt)
        val expiresAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(15)
        db.pharmacistDao().setResetCode(cleanEmail, codeHash, expiresAt, System.currentTimeMillis())
        // Demo mode returns the generated verification code because no SMTP server is connected.
        code
    }

    override suspend fun resetPassword(email: String, verificationCode: String, newPassword: String): Result<Unit> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val settings = prefs.settingsFlow.first()
        if (!settings.offlineDemoMode) {
            val res = apiService.resetPassword(
                mapOf("email" to cleanEmail, "code" to verificationCode.trim(), "new_password" to newPassword)
            )
            if (!res.success) throw IllegalStateException(res.message ?: "Password reset failed")
            return@runCatching
        }
        val user = db.pharmacistDao().getByEmail(cleanEmail)
            ?: throw IllegalArgumentException("Account not found")
        val expectedHash = user.resetCodeHash
            ?: throw IllegalStateException("Request a password reset code first.")
        if ((user.resetExpiresAt ?: 0L) < System.currentTimeMillis()) {
            throw IllegalStateException("Verification code expired. Request a new code.")
        }
        if (!PasswordHasher.verify(verificationCode.trim(), user.passwordSalt, expectedHash)) {
            throw IllegalArgumentException("Invalid verification code.")
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hash(newPassword, newSalt)
        db.pharmacistDao().updatePassword(user.id, newHash, newSalt, System.currentTimeMillis())
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = runCatching {
        val (userId, _, _) = prefs.sessionMetaFlow.first()
        val user = userId?.let { db.pharmacistDao().getById(it) }
            ?: throw IllegalStateException("No active session")
        if (!PasswordHasher.verify(currentPassword, user.passwordSalt, user.passwordHash)) {
            throw IllegalArgumentException("Current password is incorrect.")
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hash(newPassword, newSalt)
        db.pharmacistDao().updatePassword(user.id, newHash, newSalt, System.currentTimeMillis())
    }

    override suspend fun logout() {
        tokenStorage.clearToken()
        prefs.clearSessionMeta()
    }

    override fun observeTeamMembers(): Flow<List<Pharmacist>> =
        db.pharmacistDao().observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun updateMemberRole(pharmacistId: Long, role: UserRole, isActive: Boolean): Result<Unit> = runCatching {
        db.pharmacistDao().updateRole(pharmacistId, role.name, isActive, System.currentTimeMillis())
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val prefs: PreferencesManager
) : SettingsRepository {
    override val settingsFlow: Flow<AppSettings> = prefs.settingsFlow
    override val pharmacyProfileFlow: Flow<PharmacyProfile> = prefs.pharmacyProfileFlow

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = prefs.settingsFlow.first()
        prefs.saveSettings(transform(current))
    }

    override suspend fun updatePharmacyProfile(profile: PharmacyProfile) {
        prefs.savePharmacyProfile(profile)
    }
}
