package com.ledgerops.counter.core.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class UserRole {
    ADMIN,
    STAFF,
}

data class AccountSession(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: UserRole = UserRole.ADMIN,
    val storeCode: String = "CHAHAL-01",
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochSec: Long = 0L,
    val isSignedIn: Boolean = false,
    val isOfflineLocal: Boolean = true,
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

sealed interface RefreshResult {
    data class Success(val session: AccountSession) : RefreshResult
    data object InvalidGrant : RefreshResult
    data object TransientError : RefreshResult
}

sealed interface AuthOutcome {
    data class Success(val session: AccountSession, val message: String = "Signed in") : AuthOutcome
    data class PendingEmailVerification(val email: String) : AuthOutcome
    data class Error(val message: String) : AuthOutcome
}

@Serializable
private data class SupabaseAuthUserDto(
    val id: String = "",
    val email: String? = null,
    @SerialName("user_metadata") val userMetadata: JsonObject? = null,
)

@Serializable
private data class SupabaseTokenResponseDto(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = "",
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    val user: SupabaseAuthUserDto? = null,
)

@Serializable
private data class StoreMemberRowDto(
    val role: String = "staff",
    @SerialName("store_code") val storeCode: String = "CHAHAL-01",
    @SerialName("display_name") val displayName: String = "",
)

/**
 * Lightweight zero-dependency Supabase GoTrue + PostgREST client for email/password accounts,
 * session refresh, and strict store_members role resolution (ADMIN vs STAFF).
 */
object SupabaseAuthClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun signInWithPassword(
        supabaseUrl: String,
        anonKey: String,
        email: String,
        password: String,
        fallbackStoreCode: String,
    ): AuthOutcome = withContext(Dispatchers.IO) {
        val base = supabaseUrl.trim().trimEnd('/')
        val key = anonKey.trim()
        if (base.isBlank() || key.isBlank()) {
            return@withContext AuthOutcome.Error("Supabase URL and Anon Key are not configured yet.")
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            return@withContext AuthOutcome.Error("Enter a valid email and a password of at least 6 characters.")
        }

        val payload = buildJsonObject {
            put("email", cleanEmail)
            put("password", password)
        }.toString()

        val (code, body) = postJson("$base/auth/v1/token?grant_type=password", key, payload)
        if (code !in 200..299) {
            return@withContext AuthOutcome.Error(extractErrorMessage(body, "Sign in failed (HTTP $code)"))
        }

        val dto = runCatching { json.decodeFromString<SupabaseTokenResponseDto>(body) }.getOrNull()
            ?: return@withContext AuthOutcome.Error("Unexpected authentication response.")
        val user = dto.user ?: return@withContext AuthOutcome.Error("Account details missing in response.")
        val resolved = resolveMembership(base, key, dto.accessToken, user, fallbackStoreCode)
            ?: return@withContext AuthOutcome.Error("Could not verify store membership. Check your internet connection and try again.")
        AuthOutcome.Success(
            session = AccountSession(
                userId = user.id,
                email = user.email ?: cleanEmail,
                displayName = resolved.displayName.ifBlank { cleanEmail.substringBefore("@") },
                role = resolved.role,
                storeCode = resolved.storeCode,
                accessToken = dto.accessToken,
                refreshToken = dto.refreshToken,
                expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + dto.expiresIn,
                isSignedIn = true,
                isOfflineLocal = false,
            ),
            message = "Welcome back, ${resolved.displayName.ifBlank { cleanEmail.substringBefore("@") }}",
        )
    }

    suspend fun signUp(
        supabaseUrl: String,
        anonKey: String,
        email: String,
        password: String,
        displayName: String,
        storeCode: String,
    ): AuthOutcome = withContext(Dispatchers.IO) {
        val base = supabaseUrl.trim().trimEnd('/')
        val key = anonKey.trim()
        if (base.isBlank() || key.isBlank()) {
            return@withContext AuthOutcome.Error("Supabase URL and Anon Key are not configured yet.")
        }
        val cleanEmail = email.trim()
        val cleanCode = storeCode.trim().uppercase().ifBlank { "CHAHAL-01" }
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        if (cleanEmail.isBlank() || password.length < 6) {
            return@withContext AuthOutcome.Error("Enter a valid email and password (6+ characters).")
        }

        val payload = buildJsonObject {
            put("email", cleanEmail)
            put("password", password)
            put(
                "data",
                buildJsonObject {
                    put("display_name", cleanName)
                    put("store_code", cleanCode)
                },
            )
        }.toString()

        val (code, body) = postJson("$base/auth/v1/signup", key, payload)
        if (code !in 200..299) {
            return@withContext AuthOutcome.Error(extractErrorMessage(body, "Sign up failed (HTTP $code)"))
        }

        val dto = runCatching { json.decodeFromString<SupabaseTokenResponseDto>(body) }.getOrNull()
        if (dto == null || dto.accessToken.isBlank() || dto.user == null) {
            return@withContext AuthOutcome.PendingEmailVerification(cleanEmail)
        }

        val resolved = resolveMembership(base, key, dto.accessToken, dto.user, cleanCode)
            ?: return@withContext AuthOutcome.PendingEmailVerification(cleanEmail)
        AuthOutcome.Success(
            session = AccountSession(
                userId = dto.user.id,
                email = dto.user.email ?: cleanEmail,
                displayName = resolved.displayName.ifBlank { cleanName },
                role = resolved.role,
                storeCode = resolved.storeCode,
                accessToken = dto.accessToken,
                refreshToken = dto.refreshToken,
                expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + dto.expiresIn,
                isSignedIn = true,
                isOfflineLocal = false,
            ),
            message = "Account created (${if (resolved.role == UserRole.ADMIN) "Store Admin" else "Counter Staff"})",
        )
    }

    suspend fun refreshSessionDetailed(
        supabaseUrl: String,
        anonKey: String,
        current: AccountSession,
    ): RefreshResult = withContext(Dispatchers.IO) {
        val base = supabaseUrl.trim().trimEnd('/')
        val key = anonKey.trim()
        if (base.isBlank() || key.isBlank() || current.refreshToken.isBlank()) {
            return@withContext RefreshResult.InvalidGrant
        }

        val payload = buildJsonObject {
            put("refresh_token", current.refreshToken)
        }.toString()

        val (code, body) = postJson("$base/auth/v1/token?grant_type=refresh_token", key, payload)
        if (code == 400 || code == 401 || code == 403) {
            return@withContext RefreshResult.InvalidGrant
        }
        if (code !in 200..299) return@withContext RefreshResult.TransientError
        val dto = runCatching { json.decodeFromString<SupabaseTokenResponseDto>(body) }.getOrNull()
            ?: return@withContext RefreshResult.TransientError
        if (dto.accessToken.isBlank()) return@withContext RefreshResult.TransientError
        val user = dto.user
        val resolved = if (user != null) {
            resolveMembership(base, key, dto.accessToken, user, current.storeCode)
                ?: return@withContext RefreshResult.TransientError
        } else {
            ResolvedMembership(current.role, current.storeCode, current.displayName)
        }
        RefreshResult.Success(
            current.copy(
                accessToken = dto.accessToken,
                refreshToken = dto.refreshToken.ifBlank { current.refreshToken },
                expiresAtEpochSec = (System.currentTimeMillis() / 1000L) + dto.expiresIn,
                role = resolved.role,
                storeCode = resolved.storeCode,
                displayName = resolved.displayName.ifBlank { current.displayName },
                isSignedIn = true,
                isOfflineLocal = false,
            ),
        )
    }

    suspend fun refreshSession(
        supabaseUrl: String,
        anonKey: String,
        current: AccountSession,
    ): AccountSession? = (refreshSessionDetailed(supabaseUrl, anonKey, current) as? RefreshResult.Success)?.session

    private data class ResolvedMembership(
        val role: UserRole,
        val storeCode: String,
        val displayName: String,
    )

    private fun resolveMembership(
        baseUrl: String,
        anonKey: String,
        accessToken: String,
        user: SupabaseAuthUserDto,
        fallbackStoreCode: String,
    ): ResolvedMembership? {
        val metaName = user.userMetadata?.get("display_name")?.jsonPrimitive?.content ?: ""
        val metaCode = user.userMetadata?.get("store_code")?.jsonPrimitive?.content ?: fallbackStoreCode

        val queryUrl = "$baseUrl/rest/v1/store_members?user_id=eq.${user.id}&select=role,store_code,display_name&limit=1"
        val row = runCatching {
            val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("apikey", anonKey)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code in 200..299) {
                json.decodeFromString<List<StoreMemberRowDto>>(text).firstOrNull()
            } else {
                null
            }
        }.getOrNull() ?: return null

        // Never trust userMetadata["role"]; role is strictly sourced from store_members
        val rawRole = row.role.lowercase()
        val parsedRole = if (rawRole == "admin" || rawRole == "owner") UserRole.ADMIN else UserRole.STAFF
        return ResolvedMembership(
            role = parsedRole,
            storeCode = row.storeCode.ifBlank { metaCode }.uppercase(),
            displayName = row.displayName.ifBlank { metaName },
        )
    }

    private fun postJson(urlStr: String, anonKey: String, body: String): Pair<Int, String> {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("apikey", anonKey)
                setRequestProperty("Authorization", "Bearer $anonKey")
                setRequestProperty("Content-Type", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            code to text
        }.getOrElse { err ->
            0 to (err.message ?: "Network error")
        }
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        val parsed = runCatching { json.decodeFromString<JsonObject>(body) }.getOrNull() ?: return fallback
        return parsed["error_description"]?.jsonPrimitive?.content
            ?: parsed["msg"]?.jsonPrimitive?.content
            ?: parsed["message"]?.jsonPrimitive?.content
            ?: fallback
    }
}
