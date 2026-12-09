package com.chahal.rcmstore.core.prefs

import android.content.Context
import android.content.SharedPreferences
import com.chahal.rcmstore.core.designsystem.AppLanguage
import com.chahal.rcmstore.core.designsystem.ThemePreference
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
)

class StorePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("chahal_rcm_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<StorePrefsSnapshot> = _state.asStateFlow()

    init {
        if (!prefs.contains(KEY_PIN_HASH)) {
            setOwnerPin("1234")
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
        supabaseUrl = prefs.getString(KEY_SUPA_URL, "") ?: "",
        supabaseAnonKey = prefs.getString(KEY_SUPA_KEY, "") ?: "",
        lastSyncEpochMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
    )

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
    }
}
