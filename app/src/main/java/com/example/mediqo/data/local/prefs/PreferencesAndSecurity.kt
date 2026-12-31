package com.example.mediqo.data.local.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.mediqo.BuildConfig
import com.example.mediqo.domain.model.AppSettings
import com.example.mediqo.domain.model.PharmacyProfile
import com.example.mediqo.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.mediqoDataStore by preferencesDataStore(name = "mediqo_preferences")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val EXPIRY_30 = booleanPreferencesKey("expiry_alert_30")
        val EXPIRY_60 = booleanPreferencesKey("expiry_alert_60")
        val EXPIRY_90 = booleanPreferencesKey("expiry_alert_90")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val LOW_STOCK_ALERTS = booleanPreferencesKey("low_stock_alerts")
        val DEFAULT_TAX = doublePreferencesKey("default_tax")
        val DEFAULT_DISCOUNT = doublePreferencesKey("default_discount")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val SERVER_URL = stringPreferencesKey("server_base_url")
        val OFFLINE_DEMO = booleanPreferencesKey("offline_demo_mode")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")

        val PROFILE_NAME = stringPreferencesKey("profile_pharmacy_name")
        val PROFILE_OWNER = stringPreferencesKey("profile_owner_name")
        val PROFILE_LICENSE = stringPreferencesKey("profile_license")
        val PROFILE_GST = stringPreferencesKey("profile_gst")
        val PROFILE_PHONE = stringPreferencesKey("profile_phone")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_ADDRESS = stringPreferencesKey("profile_address")

        val SESSION_USER_ID = longPreferencesKey("session_user_id")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at")
        val SESSION_IS_DEMO = booleanPreferencesKey("session_is_demo")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<ThemeMode> = context.mediqoDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.mediqoDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    val settingsFlow: Flow<AppSettings> = context.mediqoDataStore.data.map { prefs ->
        AppSettings(
            expiryAlertDays30 = prefs[Keys.EXPIRY_30] ?: true,
            expiryAlertDays60 = prefs[Keys.EXPIRY_60] ?: true,
            expiryAlertDays90 = prefs[Keys.EXPIRY_90] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: true,
            lowStockAlertsEnabled = prefs[Keys.LOW_STOCK_ALERTS] ?: true,
            defaultTaxPercent = prefs[Keys.DEFAULT_TAX] ?: 12.0,
            defaultDiscountPercent = prefs[Keys.DEFAULT_DISCOUNT] ?: 0.0,
            currencySymbol = prefs[Keys.CURRENCY] ?: "₹",
            serverBaseUrl = prefs[Keys.SERVER_URL] ?: BuildConfig.DEFAULT_API_BASE_URL,
            offlineDemoMode = prefs[Keys.OFFLINE_DEMO] ?: true,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: false
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.mediqoDataStore.edit { prefs ->
            prefs[Keys.EXPIRY_30] = settings.expiryAlertDays30
            prefs[Keys.EXPIRY_60] = settings.expiryAlertDays60
            prefs[Keys.EXPIRY_90] = settings.expiryAlertDays90
            prefs[Keys.DAILY_REMINDER] = settings.dailyReminderEnabled
            prefs[Keys.LOW_STOCK_ALERTS] = settings.lowStockAlertsEnabled
            prefs[Keys.DEFAULT_TAX] = settings.defaultTaxPercent
            prefs[Keys.DEFAULT_DISCOUNT] = settings.defaultDiscountPercent
            prefs[Keys.CURRENCY] = settings.currencySymbol
            prefs[Keys.SERVER_URL] = settings.serverBaseUrl
            prefs[Keys.OFFLINE_DEMO] = settings.offlineDemoMode
            prefs[Keys.AUTO_SYNC] = settings.autoSyncEnabled
        }
    }

    val pharmacyProfileFlow: Flow<PharmacyProfile> = context.mediqoDataStore.data.map { prefs ->
        PharmacyProfile(
            pharmacyName = prefs[Keys.PROFILE_NAME] ?: "MediQO Care Pharmacy",
            ownerName = prefs[Keys.PROFILE_OWNER] ?: "Lead Pharmacist",
            drugLicenseNo = prefs[Keys.PROFILE_LICENSE] ?: "DL-KA-2026-08421",
            gstNumber = prefs[Keys.PROFILE_GST] ?: "29AABCM1234F1Z5",
            phone = prefs[Keys.PROFILE_PHONE] ?: "+91 98765 43210",
            email = prefs[Keys.PROFILE_EMAIL] ?: "contact@mediqo-demo.local",
            address = prefs[Keys.PROFILE_ADDRESS] ?: "42 Health Avenue, Indiranagar, Bengaluru 560038"
        )
    }

    suspend fun savePharmacyProfile(profile: PharmacyProfile) {
        context.mediqoDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = profile.pharmacyName
            prefs[Keys.PROFILE_OWNER] = profile.ownerName
            prefs[Keys.PROFILE_LICENSE] = profile.drugLicenseNo
            prefs[Keys.PROFILE_GST] = profile.gstNumber
            prefs[Keys.PROFILE_PHONE] = profile.phone
            prefs[Keys.PROFILE_EMAIL] = profile.email
            prefs[Keys.PROFILE_ADDRESS] = profile.address
        }
    }

    val sessionMetaFlow: Flow<Triple<Long?, Long, Boolean>> = context.mediqoDataStore.data.map { prefs ->
        Triple(prefs[Keys.SESSION_USER_ID], prefs[Keys.SESSION_EXPIRES_AT] ?: 0L, prefs[Keys.SESSION_IS_DEMO] ?: true)
    }

    suspend fun saveSessionMeta(userId: Long, expiresAt: Long, isDemo: Boolean) {
        context.mediqoDataStore.edit { prefs ->
            prefs[Keys.SESSION_USER_ID] = userId
            prefs[Keys.SESSION_EXPIRES_AT] = expiresAt
            prefs[Keys.SESSION_IS_DEMO] = isDemo
        }
    }

    suspend fun clearSessionMeta() {
        context.mediqoDataStore.edit { prefs ->
            prefs.remove(Keys.SESSION_USER_ID)
            prefs.remove(Keys.SESSION_EXPIRES_AT)
            prefs.remove(Keys.SESSION_IS_DEMO)
        }
    }
}

/**
 * Encrypts and stores JWT session tokens using Android Keystore AES/GCM.
 * No plaintext token is written to disk or logs.
 */
@Singleton
class SecureTokenStorage @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    @Volatile
    private var cachedToken: String? = null

    fun saveToken(token: String) {
        cachedToken = token
        val encrypted = encrypt(token)
        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_TOKEN_ENC, encrypted.first)
                .putString(KEY_TOKEN_IV, encrypted.second)
                .apply()
        }
    }

    fun getToken(): String? {
        cachedToken?.let { return it }
        val enc = prefs.getString(KEY_TOKEN_ENC, null) ?: return null
        val iv = prefs.getString(KEY_TOKEN_IV, null) ?: return null
        return decrypt(enc, iv)?.also { cachedToken = it }
    }

    fun clearToken() {
        cachedToken = null
        prefs.edit().remove(KEY_TOKEN_ENC).remove(KEY_TOKEN_IV).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): Pair<String, String>? {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decrypt(cipherBase64: String, ivBase64: String): String? {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plainBytes = cipher.doFinal(Base64.decode(cipherBase64, Base64.NO_WRAP))
            String(plainBytes, Charsets.UTF_8)
        }.getOrNull()
    }

    private companion object {
        const val PREFS_NAME = "mediqo_secure_tokens"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "mediqo_session_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_TOKEN_ENC = "enc_token"
        const val KEY_TOKEN_IV = "enc_token_iv"
    }
}
