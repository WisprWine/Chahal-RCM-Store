package com.ledgerops.counter.core.prefs

import android.content.Context
import android.content.SharedPreferences
import com.ledgerops.counter.BuildConfig
import com.ledgerops.counter.core.auth.AccountSession
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.ThemePreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class StorePrefsSnapshot(
    val theme: ThemePreference,
    val language: AppLanguage,
    val soundEnabled: Boolean,
    val storeCode: String,
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val lastSyncEpochMillis: Long,
    val glassConfig: GlassNavConfig = GlassNavConfig(),
    val onboardingCompleted: Boolean = false,
    val account: AccountSession = AccountSession(),
    val reAuthRequired: Boolean = false,
)

class StorePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("counter_app_prefs", Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var glassPersistJob: Job? = null

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<StorePrefsSnapshot> = _state.asStateFlow()

    init {
        if (!prefs.contains(KEY_PIN_HASH)) {
            setOwnerPin("1234")
        }
        if (prefs.getInt(KEY_GLASS_PRESET_VER, 0) < 3) {
            persistGlassConfigSync(GlassNavConfig())
            prefs.edit().putInt(KEY_GLASS_PRESET_VER, 3).apply()
            _state.value = readSnapshot()
        }
    }

    private fun readSnapshot(): StorePrefsSnapshot = StorePrefsSnapshot(
        theme = runCatching {
            ThemePreference.valueOf(prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)!!)
        }.getOrDefault(ThemePreference.SYSTEM),
        language = runCatching {
            AppLanguage.valueOf(prefs.getString(KEY_LANG, AppLanguage.EN.name)!!)
        }.getOrDefault(AppLanguage.EN),
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        storeCode = prefs.getString(KEY_STORE_CODE, "CHAHAL-01") ?: "CHAHAL-01",
        supabaseUrl = prefs.getString(KEY_SUPA_URL, null)?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_SUPABASE_URL,
        supabaseAnonKey = prefs.getString(KEY_SUPA_KEY, null)?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_SUPABASE_ANON_KEY,
        lastSyncEpochMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
        glassConfig = GlassNavConfig(
            enabled = prefs.getBoolean(KEY_GLASS_ENABLED, true),
            blurRadiusDp = prefs.getFloat(KEY_GLASS_BLUR, 5.5f).coerceIn(0f, 6f),
            lensHeightDp = prefs.getFloat(KEY_GLASS_LENS_H, 36f),
            lensAmountDp = prefs.getFloat(KEY_GLASS_LENS_A, 40f),
            vibrancy = prefs.getFloat(KEY_GLASS_VIBRANCY, 2.20f),
            surfaceOpacity = prefs.getFloat(KEY_GLASS_SURFACE_OPACITY, 0.16f),
            puckOpacity = prefs.getFloat(KEY_GLASS_PUCK_OPACITY, 0.10f),
            highlightOpacity = prefs.getFloat(KEY_GLASS_HIGHLIGHT_OPACITY, 1.00f),
            pressScale = prefs.getFloat(KEY_GLASS_PRESS_SCALE, 1.30f),
            depthEffect = prefs.getBoolean(KEY_GLASS_DEPTH, true),
            chromaticAberration = prefs.getBoolean(KEY_GLASS_CA, false),
        ),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        reAuthRequired = prefs.getBoolean(KEY_REAUTH_REQUIRED, false),
        account = AccountSession(
            userId = prefs.getString(KEY_ACC_USER_ID, "") ?: "",
            email = prefs.getString(KEY_ACC_EMAIL, "") ?: "",
            displayName = prefs.getString(KEY_ACC_NAME, "") ?: "",
            role = runCatching {
                UserRole.valueOf(prefs.getString(KEY_ACC_ROLE, UserRole.ADMIN.name)!!)
            }.getOrDefault(UserRole.ADMIN),
            storeCode = prefs.getString(KEY_STORE_CODE, "CHAHAL-01") ?: "CHAHAL-01",
            accessToken = prefs.getString(KEY_ACC_ACCESS, "") ?: "",
            refreshToken = prefs.getString(KEY_ACC_REFRESH, "") ?: "",
            expiresAtEpochSec = prefs.getLong(KEY_ACC_EXPIRES, 0L),
            isSignedIn = prefs.getBoolean(KEY_ACC_SIGNED_IN, false),
            isOfflineLocal = prefs.getBoolean(KEY_ACC_LOCAL, true),
        ),
    )

    fun setGlassConfig(config: GlassNavConfig) {
        _state.update { it.copy(glassConfig = config) }
        glassPersistJob?.cancel()
        glassPersistJob = ioScope.launch {
            delay(180L)
            persistGlassConfigSync(config)
        }
    }

    fun resetGlassConfig() {
        glassPersistJob?.cancel()
        val defaults = GlassNavConfig()
        persistGlassConfigSync(defaults)
        _state.update { it.copy(glassConfig = defaults) }
    }

    private fun persistGlassConfigSync(config: GlassNavConfig) {
        prefs.edit()
            .putBoolean(KEY_GLASS_ENABLED, config.enabled)
            .putFloat(KEY_GLASS_BLUR, config.blurRadiusDp)
            .putFloat(KEY_GLASS_LENS_H, config.lensHeightDp)
            .putFloat(KEY_GLASS_LENS_A, config.lensAmountDp)
            .putFloat(KEY_GLASS_VIBRANCY, config.vibrancy)
            .putFloat(KEY_GLASS_SURFACE_OPACITY, config.surfaceOpacity)
            .putFloat(KEY_GLASS_PUCK_OPACITY, config.puckOpacity)
            .putFloat(KEY_GLASS_HIGHLIGHT_OPACITY, config.highlightOpacity)
            .putFloat(KEY_GLASS_PRESS_SCALE, config.pressScale)
            .putBoolean(KEY_GLASS_DEPTH, config.depthEffect)
            .putBoolean(KEY_GLASS_CA, config.chromaticAberration)
            .apply()
    }

    fun setTheme(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        _state.value = readSnapshot()
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANG, language.name).apply()
        _state.value = readSnapshot()
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
        _state.value = readSnapshot()
    }

    fun updateSyncConfig(storeCode: String, url: String, anonKey: String) {
        prefs.edit()
            .putString(KEY_STORE_CODE, storeCode.trim().uppercase())
            .putString(KEY_SUPA_URL, url.trim())
            .putString(KEY_SUPA_KEY, anonKey.trim())
            .apply()
        _state.value = readSnapshot()
    }

    fun markSynced(timestampMillis: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC, timestampMillis).apply()
        _state.value = readSnapshot()
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
        _state.value = readSnapshot()
    }

    fun saveAccountSession(session: AccountSession) {
        prefs.edit()
            .putString(KEY_ACC_USER_ID, session.userId)
            .putString(KEY_ACC_EMAIL, session.email)
            .putString(KEY_ACC_NAME, session.displayName)
            .putString(KEY_ACC_ROLE, session.role.name)
            .putString(KEY_STORE_CODE, session.storeCode.trim().uppercase().ifBlank { "CHAHAL-01" })
            .putString(KEY_ACC_ACCESS, session.accessToken)
            .putString(KEY_ACC_REFRESH, session.refreshToken)
            .putLong(KEY_ACC_EXPIRES, session.expiresAtEpochSec)
            .putBoolean(KEY_ACC_SIGNED_IN, session.isSignedIn)
            .putBoolean(KEY_ACC_LOCAL, session.isOfflineLocal)
            .putBoolean(KEY_REAUTH_REQUIRED, false)
            .apply()
        _state.value = readSnapshot()
    }

    fun markReAuthRequired(required: Boolean) {
        prefs.edit()
            .putBoolean(KEY_REAUTH_REQUIRED, required)
            .apply()
        _state.update { it.copy(reAuthRequired = required) }
    }

    fun switchLocalRole(role: UserRole, displayName: String? = null) {
        val current = _state.value.account
        // Remote signed-in sessions are governed strictly by store_members RLS, never local switching
        if (!current.isOfflineLocal && current.accessToken.isNotBlank()) return
        saveAccountSession(
            current.copy(
                role = role,
                displayName = displayName?.takeIf { it.isNotBlank() }
                    ?: if (role == UserRole.ADMIN) "Store Admin" else "Counter Staff",
                isSignedIn = true,
                isOfflineLocal = true,
            ),
        )
    }

    fun signOut() {
        prefs.edit()
            .remove(KEY_ACC_USER_ID)
            .remove(KEY_ACC_EMAIL)
            .remove(KEY_ACC_NAME)
            .remove(KEY_ACC_ACCESS)
            .remove(KEY_ACC_REFRESH)
            .remove(KEY_ACC_EXPIRES)
            .putLong(KEY_LAST_SYNC, 0L)
            .putBoolean(KEY_ACC_SIGNED_IN, false)
            .putBoolean(KEY_ACC_LOCAL, true)
            .putBoolean(KEY_REAUTH_REQUIRED, false)
            .putString(KEY_ACC_ROLE, UserRole.STAFF.name)
            .apply()
        _state.value = readSnapshot()
    }

    fun setOwnerPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val digest = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, digest)
            .apply()
    }

    fun verifyOwnerPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expected = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = Base64.getDecoder().decode(saltB64)
        return hashPin(pin, salt) == expected
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pin.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(md.digest())
    }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_LANG = "lang"
        const val KEY_SOUND = "sound"
        const val KEY_STORE_CODE = "store_code"
        const val KEY_SUPA_URL = "supa_url"
        const val KEY_SUPA_KEY = "supa_key"
        const val KEY_LAST_SYNC = "last_sync"
        const val KEY_PIN_SALT = "owner_pin_salt"
        const val KEY_PIN_HASH = "owner_pin_hash"
        const val KEY_GLASS_ENABLED = "glass_enabled"
        const val KEY_GLASS_BLUR = "glass_blur"
        const val KEY_GLASS_LENS_H = "glass_lens_h"
        const val KEY_GLASS_LENS_A = "glass_lens_a"
        const val KEY_GLASS_VIBRANCY = "glass_vibrancy"
        const val KEY_GLASS_SURFACE_OPACITY = "glass_surface_opacity"
        const val KEY_GLASS_PUCK_OPACITY = "glass_puck_opacity"
        const val KEY_GLASS_HIGHLIGHT_OPACITY = "glass_highlight_opacity"
        const val KEY_GLASS_PRESS_SCALE = "glass_press_scale"
        const val KEY_GLASS_DEPTH = "glass_depth"
        const val KEY_GLASS_CA = "glass_ca"
        const val KEY_GLASS_PRESET_VER = "glass_preset_ver"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_ACC_USER_ID = "acc_user_id"
        const val KEY_ACC_EMAIL = "acc_email"
        const val KEY_ACC_NAME = "acc_name"
        const val KEY_ACC_ROLE = "acc_role"
        const val KEY_ACC_ACCESS = "acc_access"
        const val KEY_ACC_REFRESH = "acc_refresh"
        const val KEY_ACC_EXPIRES = "acc_expires"
        const val KEY_ACC_SIGNED_IN = "acc_signed_in"
        const val KEY_ACC_LOCAL = "acc_local"
        const val KEY_REAUTH_REQUIRED = "reauth_required"
    }
}
