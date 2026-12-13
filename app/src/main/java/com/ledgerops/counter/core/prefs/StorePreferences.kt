package com.ledgerops.counter.core.prefs

import android.content.Context
import android.content.SharedPreferences
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
)

class StorePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("counter_app_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<StorePrefsSnapshot> = _state.asStateFlow()

    init {
        if (!prefs.contains(KEY_PIN_HASH)) {
            setOwnerPin("1234")
        }
        if (prefs.getInt(KEY_GLASS_PRESET_VER, 0) < 3) {
            setGlassConfig(GlassNavConfig())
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
        storeCode = prefs.getString(KEY_STORE_CODE, "STORE-01") ?: "STORE-01",
        supabaseUrl = prefs.getString(KEY_SUPA_URL, "") ?: "",
        supabaseAnonKey = prefs.getString(KEY_SUPA_KEY, "") ?: "",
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
    )

    fun setGlassConfig(config: GlassNavConfig) {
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
        _state.value = readSnapshot()
    }

    fun resetGlassConfig() {
        setGlassConfig(GlassNavConfig())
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
    }
}
