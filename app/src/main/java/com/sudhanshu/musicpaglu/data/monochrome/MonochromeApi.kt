package com.sudhanshu.musicpaglu.data.monochrome

import com.sudhanshu.musicpaglu.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * The three Monochrome servers, as its own web app talks to them
 * (js/accounts/config.js, authApi.js, auth.js):
 *
 *  - `auth.monochrome.st`, a better-auth server: email sign-in, social
 *    sign-in, and `GET /api/me` to check a session. The session token is sent
 *    back as `Authorization: Bearer`, as the web app does in its native build.
 *  - `data.monochrome.st`: `GET /api/sync` for the whole account, and
 *    `PATCH /api/sync` to replace one field of it.
 *  - `tracks.monochrome.st`: the catalogue search the tracks are matched in.
 */
internal object MonochromeApi {

    const val AUTH_BASE = "https://auth.monochrome.st"
    const val DATA_BASE = "https://data.monochrome.st"
    const val TRACKS_BASE = "https://tracks.monochrome.st"

    /** Where a social sign-in ends: the server turns it into a `monochrome://auth-callback?secret=…` link. */
    const val NATIVE_CALLBACK = "$AUTH_BASE/api/native/oauth/callback"

    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/128.0.0.0 Safari/537.36"

    private val jsonType = "application/json".toMediaType()

    private val client by lazy {
        Http.client.newBuilder()
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /** A refused or failed request, with the server's own message when it gave one. */
    class ApiException(val status: Int, message: String) : IOException(message)

    data class SignedIn(val token: String, val email: String?)

    data class SocialStart(val url: String, val cookies: List<String>)

    // ---- Sign-in -----------------------------------------------------------

    /** `POST /api/auth/sign-in/email`. Answers the bearer token and the account's email. */
    suspend fun signInEmail(email: String, password: String): SignedIn = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString()
        val (response, text) = postAuth("/api/auth/sign-in/email", body)
        val root = runCatching { MonochromeData.json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        if (response.code !in 200..299) throw ApiException(response.code, errorMessage(root, text, response.code))
        // The web app keeps `data.token`; the bearer plugin also sends a signed copy in a header.
        val token = (root?.get("token") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: response.header("set-auth-token")?.takeIf { it.isNotBlank() }
            ?: throw ApiException(response.code, "Monochrome did not send a session token")
        val user = root?.get("user") as? JsonObject
        SignedIn(token, (user?.get("email") as? JsonPrimitive)?.contentOrNull)
    }

    /**
     * `POST /api/auth/sign-in/social` with `disableRedirect`: the provider's
     * sign-in page to open, and the cookies the server set for the OAuth
     * state, which the page's callback must carry back.
     */
    suspend fun startSocial(provider: String): SocialStart = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("provider", provider)
            put("callbackURL", NATIVE_CALLBACK)
            put("errorCallbackURL", NATIVE_CALLBACK)
            put("disableRedirect", true)
        }.toString()
        val (response, text) = postAuth("/api/auth/sign-in/social", body)
        val root = runCatching { MonochromeData.json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        val url = listOf("url", "redirectURL", "redirectUrl")
            .firstNotNullOfOrNull { (root?.get(it) as? JsonPrimitive)?.contentOrNull }
            ?: ((root?.get("data") as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
        if (url == null || !url.startsWith("https://")) {
            throw ApiException(response.code, errorMessage(root, text, response.code))
        }
        SocialStart(url, response.headers("Set-Cookie"))
    }

    /** `GET /api/me`: the account's email, or null when the token is no longer good (401). */
    suspend fun me(token: String): String? = withContext(Dispatchers.IO) { unreachable(auth = true) {
        val request = Request.Builder().url("$AUTH_BASE/api/me")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401) return@withContext null
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw ApiException(response.code, if (response.code >= 500) authDown(response.code) else "Session check failed: HTTP ${response.code}")
            }
            val root = runCatching { MonochromeData.json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            val user = root?.get("user") as? JsonObject ?: root
            (user?.get("email") as? JsonPrimitive)?.contentOrNull ?: ""
        }
    } }

    /** `POST /api/auth/sign-out`. Best effort: the token is forgotten here either way. */
    suspend fun signOut(token: String) = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url("$AUTH_BASE/api/auth/sign-out")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", USER_AGENT)
                .post("{}".toRequestBody(jsonType))
                .build()
            client.newCall(request).execute().close()
        }
    }

    private fun postAuth(path: String, body: String): Pair<Response, String> {
        fun send(origin: String?): Pair<Response, String> = unreachable(auth = true) {
            val request = Request.Builder().url("$AUTH_BASE$path")
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .apply { if (origin != null) header("Origin", origin) }
                .post(body.toRequestBody(jsonType))
                .build()
            client.newCall(request).execute().use { response -> response to response.body?.string().orEmpty() }
        }
        val first = send(origin = null)
        // better-auth checks the origin of a sign-in; the web app's own is a trusted one.
        if (first.first.code == 403 && first.second.contains("origin", ignoreCase = true)) {
            return send(origin = "https://monochrome.st")
        }
        return first
    }

    /** What to show for a server that is down or behind a failing proxy (Cloudflare's 52x). */
    private fun authDown(code: Int?) =
        "Monochrome sign-in server is not answering" + (code?.let { " (HTTP $it)" } ?: "") + ". Try again later."

    private fun serverDown(code: Int?) =
        "Monochrome sync server is not answering" + (code?.let { " (HTTP $it)" } ?: "") + ". Try again later."

    private fun errorMessage(root: JsonObject?, text: String, code: Int): String {
        if (code >= 500) return authDown(code)
        val error = root?.get("error")
        val message = (error as? JsonObject)?.get("message") as? JsonPrimitive
            ?: error as? JsonPrimitive
            ?: root?.get("message") as? JsonPrimitive
        return message?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: text.takeIf { it.isNotBlank() && it.length < 200 && !it.trimStart().startsWith("<") }
            ?: "HTTP $code"
    }

    /** A connection that fails outright (no route, refused, timed out) says which server did not answer. */
    private inline fun <T> unreachable(auth: Boolean, block: () -> T): T = try {
        block()
    } catch (e: ApiException) {
        throw e
    } catch (e: IOException) {
        throw ApiException(-1, if (auth) authDown(null) else serverDown(null))
    }

    // ---- Data ----------------------------------------------------------------

    /** `GET /api/sync`, as text: the backup keeps it exactly as it came. */
    suspend fun getSync(token: String): String = withContext(Dispatchers.IO) { unreachable(auth = false) {
        val request = Request.Builder().url("$DATA_BASE/api/sync")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw ApiException(response.code, if (response.code >= 500) serverDown(response.code) else "Monochrome sync answered HTTP ${response.code}")
            }
            if (text.isBlank()) throw ApiException(response.code, "Monochrome sync sent an empty answer")
            text
        }
    } }

    /** `PATCH /api/sync` with [body] (see [MonochromeData.patchBody]). Answers the updated record. */
    suspend fun patchSync(token: String, body: String): String = withContext(Dispatchers.IO) { unreachable(auth = false) {
        val request = Request.Builder().url("$DATA_BASE/api/sync")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .patch(body.toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw ApiException(response.code, if (response.code >= 500) serverDown(response.code) else "Monochrome did not save the change: HTTP ${response.code}")
            }
            text
        }
    } }

    /** `GET /search/tracks?q=…`. */
    suspend fun searchTracks(query: String, limit: Int = 10): List<MonochromeData.SearchRow> = withContext(Dispatchers.IO) {
        val url = "$TRACKS_BASE/search/tracks".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("limit", limit.coerceIn(1, 25).toString())
            .build()
        val request = Request.Builder().url(url)
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw ApiException(response.code, "Monochrome search answered HTTP ${response.code}")
            MonochromeData.searchRows(response.body?.string().orEmpty())
        }
    }
}
