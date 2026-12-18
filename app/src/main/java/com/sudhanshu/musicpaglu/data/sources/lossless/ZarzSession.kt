package com.sudhanshu.musicpaglu.data.sources.lossless

import com.sudhanshu.musicpaglu.data.Http
import com.sudhanshu.musicpaglu.data.TrackLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object LosslessStore {
    var read: (key: String) -> String? = { null }
    var write: (key: String, value: String?) -> Unit = { _, _ -> }
    var manifestFile: (name: String, mpd: String) -> String? = { _, _ -> null }
}

class VerificationRequired(val url: String = "") : Exception("Verification required")

class ZarzException(message: String) : Exception(message)

class ZarzSession(val appVersion: String, private val userAgent: () -> String) {

    @Serializable
    private data class Record(
        @SerialName("install_id") val installId: String = randomHex(16),
        @SerialName("session_id") val sessionId: String = "",
        @SerialName("session_secret") val sessionSecret: String = "",
        @SerialName("expires_at") val expiresAt: String = "",
    ) {
        fun expiry(): Instant? = expiresAt.takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() }
        fun usable(now: Instant): Boolean = sessionId.isNotBlank() && sessionSecret.isNotBlank() && (expiry()?.let { now.isBefore(it) } ?: true)
        fun cleared(): Record = copy(sessionId = "", sessionSecret = "", expiresAt = "")
    }

    private data class RawResponse(val code: Int, val body: String)

    private val key = "zarz_session_" + appVersion.substringBefore('@')
    private val mutex = Mutex()
    private var record: Record = LosslessStore.read(key)
        ?.let { runCatching { json.decodeFromString(Record.serializer(), it) }.getOrNull() }
        ?: Record()
    private val _verified = MutableStateFlow(record.usable(Instant.now()))

    val verified: StateFlow<Boolean> get() = _verified

    private val _expiresAt = MutableStateFlow(record.expiry()?.takeIf { _verified.value }?.toEpochMilli())
    val expiresAtMs: StateFlow<Long?> get() = _expiresAt

    private val _expired = MutableStateFlow(false)
    val expired: StateFlow<Boolean> get() = _expired

    private val _lost = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val lost: SharedFlow<Unit> get() = _lost

    fun check() {
        if (!record.usable(Instant.now())) lose(record)
    }

    suspend fun renewOrCheck() {
        refresh(onlyIfDue = true)
        check()
    }

    suspend fun renewNow(): Long? {
        val renewed = refresh(onlyIfDue = false)
        check()
        return if (renewed) _expiresAt.value else null
    }

    private fun lose(stale: Record) {
        if (record != stale || stale.sessionId.isBlank()) return
        save(stale.cleared())
        _expired.value = true
        _lost.tryEmit(Unit)
    }

    fun reload() {
        record = LosslessStore.read(key)
            ?.let { runCatching { json.decodeFromString(Record.serializer(), it) }.getOrNull() }
            ?: record
        _verified.value = record.usable(Instant.now())
        _expiresAt.value = record.expiry()?.takeIf { _verified.value }?.toEpochMilli()
        if (!_verified.value) lose(record)
    }

    private fun save(next: Record) {
        record = next
        LosslessStore.write(key, json.encodeToString(Record.serializer(), next))
        _verified.value = next.usable(Instant.now())
        _expiresAt.value = next.expiry()?.takeIf { _verified.value }?.toEpochMilli()
        if (_verified.value) _expired.value = false
    }

    fun forget() {
        _expired.value = false
        save(record.cleared())
    }

    suspend fun verificationUrl(callback: String = CALLBACK): String = mutex.withLock {
        val response = send(
            "GET",
            "$BASE/bootstrap?app_version=${encodeQuery(appVersion)}&install_id=${record.installId}",
            null,
            emptyMap(),
        )
        if (response.code !in 200..299) throw ZarzException("Verification service returned HTTP ${response.code}")
        val body = parse(response)
        val session = body.str("session_id")
        if (session.isNotBlank() && body.str("session_secret").isNotBlank()) {
            save(record.copy(sessionId = session, sessionSecret = body.str("session_secret"), expiresAt = body.str("expires_at")))
            return ""
        }
        val url = body.str("auth_url").ifBlank { body.str("challenge_url") }.ifBlank {
            body.str("challenge_id").takeIf { it.isNotBlank() }?.let {
                "$BASE/challenge?id=${encodeQuery(it)}&cb=${encodeQuery("$CALLBACK?cb_version=v2grant")}"
            }
        } ?: throw ZarzException("Verification service returned neither a session nor a challenge")
        if (callback == CALLBACK) return url
        val parsed = (body.str("challenge_url").ifBlank { url }).toHttpUrlOrNull() ?: return url
        parsed.newBuilder().setQueryParameter("cb", callback).build().toString()
    }

    suspend fun completeGrant(grant: String) = mutex.withLock {
        val body = buildJsonObject {
            put("grant", grant)
            put("install_id", record.installId)
            put("app_version", appVersion)
            put("platform", PLATFORM)
        }.toString()
        val response = send("POST", "$BASE/session/exchange", body, mapOf("Content-Type" to "application/json"))
        if (response.code !in 200..299) throw ZarzException("Verification was not accepted (HTTP ${response.code})")
        val fields = parse(response)
        if (fields.str("session_id").isBlank() || fields.str("session_secret").isBlank()) {
            throw ZarzException("Verification response held no session")
        }
        save(record.copy(sessionId = fields.str("session_id"), sessionSecret = fields.str("session_secret"), expiresAt = fields.str("expires_at")))
        TrackLog.d(TAG, "$appVersion: verified")
    }

    suspend fun post(path: String, body: JsonObject, headers: Map<String, String> = emptyMap()): JsonObject =
        call("POST", path, body.toString(), headers)

    suspend fun get(path: String): JsonObject = call("GET", path, null, emptyMap())

    private suspend fun call(method: String, path: String, text: String?, headers: Map<String, String>): JsonObject {
        refresh(onlyIfDue = true)
        var providerRetries = 0
        while (true) {
            val current = record
            if (!current.usable(Instant.now())) {
                mutex.withLock { lose(current) }
                throw VerificationRequired()
            }
            val signed = signedHeaders(
                current, method, "/v2" + path.substringBefore('?'), text.orEmpty(),
                System.currentTimeMillis(), randomHex(12),
            )
            val jsonHeader = if (text != null) mapOf("Content-Type" to "application/json") else emptyMap()
            val response = send(method, BASE + path, text, signed + jsonHeader + headers)
            val error = runCatching { parse(response) }.getOrNull()
            val code = error?.str("code")?.uppercase().orEmpty()
            val origin = error?.str("origin")?.lowercase().orEmpty()
            when {
                response.code in 200..299 -> return parse(response)
                response.code == 503 && origin == "provider" && code == "PROVIDER_UNAVAILABLE" && providerRetries < 2 -> {
                    providerRetries++
                    delay(PROVIDER_RETRY_MS)
                }
                (response.code == 401 && code == "SESSION_INVALID") || (response.code == 428 && code == "VERIFY_REQUIRED") -> {
                    mutex.withLock { lose(current) }
                    throw VerificationRequired()
                }
                else -> throw ZarzException(
                    "HTTP ${response.code} for $path" + (error?.str("error")?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()),
                )
            }
        }
    }

    private suspend fun refresh(onlyIfDue: Boolean): Boolean = mutex.withLock {
        val now = Instant.now()
        val expiry = record.expiry() ?: return@withLock false
        if (!record.usable(now) || (onlyIfDue && Duration.between(now, expiry).toMinutes() > 60L)) return@withLock false
        val text = buildJsonObject { put("install_id", record.installId) }.toString()
        runCatching {
            val signed = signedHeaders(record, "POST", "/v2/session/refresh", text, now.toEpochMilli(), randomHex(12))
            val response = send("POST", "$BASE/session/refresh", text, signed + ("Content-Type" to "application/json"))
            if (response.code in 200..299) {
                val fields = parse(response)
                save(
                    record.copy(
                        sessionId = fields.str("session_id").ifBlank { record.sessionId },
                        sessionSecret = fields.str("session_secret").ifBlank { record.sessionSecret },
                        expiresAt = fields.str("expires_at").ifBlank { record.expiresAt },
                    ),
                )
                TrackLog.d(TAG, "$appVersion: session renewed until ${record.expiresAt}")
                true
            } else {
                TrackLog.w(TAG, "$appVersion: session refresh returned HTTP ${response.code}")
                false
            }
        }.onFailure { TrackLog.w(TAG, "$appVersion: session refresh failed: ${it.message}") }.getOrDefault(false)
    }

    private suspend fun send(method: String, url: String, body: String?, headers: Map<String, String>): RawResponse =
        withContext(Dispatchers.IO) {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", userAgent())
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            if (method == "POST") {
                reqBuilder.post((body.orEmpty()).toRequestBody("application/json; charset=utf-8".toMediaType()))
            } else {
                reqBuilder.get()
            }
            val callClient = Http.client.newBuilder()
                .callTimeout(CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .build()
            callClient.newCall(reqBuilder.build()).execute().use { resp ->
                RawResponse(resp.code, resp.body?.string().orEmpty())
            }
        }

    private fun parse(response: RawResponse): JsonObject = json.parseToJsonElement(response.body).jsonObject

    private fun JsonObject.str(name: String): String =
        this[name]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }.orEmpty()

    private fun signedHeaders(record: Record, method: String, path: String, body: String, nowMs: Long, nonce: String): Map<String, String> =
        signedHeaders(record.sessionId, record.sessionSecret, appVersion, method, path, body, nowMs, nonce)

    companion object {
        const val BASE = "https://api.zarz.moe/v2"
        const val CALLBACK = "mornye://session-grant"
        private const val SCHEME = "ZARZ-HMAC-V1"
        private const val PREFIX = "X-Zarz-"
        private const val PLATFORM = "extension"
        private const val WINDOW_SECONDS = 300L
        private const val CALL_TIMEOUT_MS = 30_000L
        private const val PROVIDER_RETRY_MS = 1_500L
        private const val TAG = "MusicPaglu"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        fun encodeQuery(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

        fun grantFrom(url: String, callback: String = CALLBACK): String? {
            if (!url.startsWith(callback)) return null
            return url.substringAfter('?', "").split('&')
                .firstOrNull { it.startsWith("grant=") }
                ?.removePrefix("grant=")
                ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
                ?.takeIf { it.isNotBlank() }
        }

        fun sha256Hex(text: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(digest.size * 2)
            for (b in digest) sb.append(String.format("%02x", b))
            return sb.toString()
        }

        fun signedHeaders(
            sessionId: String,
            sessionSecret: String,
            appVersion: String,
            method: String,
            path: String,
            body: String,
            nowMs: Long,
            nonce: String,
        ): Map<String, String> {
            val iso = Instant.ofEpochMilli(nowMs).toString()
            val timestamp = iso.substringBefore('.').removeSuffix("Z") + "." + (nowMs % 1000).toString().padStart(3, '0') + "Z"
            val hash = sha256Hex(body)
            val window = (nowMs / 1000) / WINDOW_SECONDS
            val rolling = hmac(sessionSecret, "$window:$sessionId")
            val signing = listOf(SCHEME, method, path, "", hash, timestamp, nonce, sessionId, appVersion, PLATFORM).joinToString("\n")
            return mapOf(
                "Session" to sessionId,
                "Timestamp" to timestamp,
                "Nonce" to nonce,
                "Body-SHA256" to hash,
                "Signature" to hmac(rolling, signing),
                "App-Version" to appVersion,
                "Platform" to PLATFORM,
            ).mapKeys { PREFIX + it.key }
        }

        private fun hmac(key: String, message: String): String {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            val raw = mac.doFinal(message.toByteArray(Charsets.UTF_8))
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw)
        }

        private fun randomHex(bytes: Int): String =
            (UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "")).take(bytes * 2)
    }
}
