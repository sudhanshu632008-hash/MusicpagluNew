package com.sudhanshu.musicpaglu.data.plex

import com.sudhanshu.musicpaglu.BuildConfig
import com.sudhanshu.musicpaglu.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Which of the server's addresses Dial reads it at.
 *
 * Tried in [PlexJson.connectionOrder] (same network, internet, relay), each
 * with a short `/identity` call; the first that answers is kept until the
 * network changes or a read through it fails.
 */
object PlexLink {
    @Volatile private var chosen: String? = null
    private val lock = Any()

    fun invalidate() {
        chosen = null
    }

    /** The base address in use, testing the server's addresses when none is. Blocking. */
    fun base(): String {
        chosen?.let { return it }
        synchronized(lock) {
            chosen?.let { return it }
            val token = PlexStore.serverToken ?: throw IOException("Not signed in to Plex")
            val found = firstWorking(PlexStore.connections) { uri -> PlexApi.answers(uri, token) }
                ?: throw IOException("The Plex server did not answer at any of its addresses")
            chosen = found
            return found
        }
    }

    /** The first of [connections], in the order they are tried, for which [test] is true. */
    fun firstWorking(connections: List<PlexConnection>, test: (String) -> Boolean): String? =
        PlexJson.connectionOrder(connections).firstOrNull { runCatching { test(it.uri) }.getOrDefault(false) }?.uri
}

/**
 * Plex's web calls. The token always rides in the `X-Plex-Token` header,
 * never in a URL, so no log line, cache key or error message can carry it.
 */
object PlexApi {
    private const val PLEX_TV = "https://plex.tv/api/v2"

    /** For the address test: a server that is not there is given up on fast. */
    private val quick: OkHttpClient by lazy {
        Http.client.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    fun Request.Builder.plexHeaders(token: String?): Request.Builder = apply {
        header("Accept", "application/json")
        header("X-Plex-Product", PlexConfig.PRODUCT)
        header("X-Plex-Version", BuildConfig.VERSION_NAME)
        header("X-Plex-Client-Identifier", PlexStore.clientId)
        header("X-Plex-Platform", PlexConfig.PLATFORM)
        header("X-Plex-Device", android.os.Build.MODEL.orEmpty().ifBlank { "Android" })
        header("X-Plex-Device-Name", PlexConfig.PRODUCT)
        if (!token.isNullOrBlank()) header("X-Plex-Token", token)
    }

    /** The headers a stream or cover request carries, token included. */
    fun streamHeaders(token: String): Map<String, String> = mapOf(
        "X-Plex-Product" to PlexConfig.PRODUCT,
        "X-Plex-Client-Identifier" to PlexStore.clientId,
        "X-Plex-Platform" to PlexConfig.PLATFORM,
        "X-Plex-Token" to token,
    )

    suspend fun createPin(): PlexPin = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$PLEX_TV/pins?strong=true")
            .plexHeaders(null)
            .post(ByteArray(0).toRequestBody(null))
            .build()
        PlexJson.parsePin(call(Http.client, request))
    }

    suspend fun checkPin(id: Long): PlexPin = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$PLEX_TV/pins/$id").plexHeaders(null).get().build()
        PlexJson.parsePin(call(Http.client, request))
    }

    suspend fun servers(accountToken: String): List<PlexServer> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$PLEX_TV/resources?includeHttps=1&includeRelay=1&includeIPv6=0")
            .plexHeaders(accountToken)
            .get()
            .build()
        PlexJson.parseResources(call(Http.client, request))
    }

    /** Whether the server answers at [base] with [token]. Blocking, a few seconds at most. */
    fun answers(base: String, token: String): Boolean {
        val request = Request.Builder().url("$base/identity").plexHeaders(token).get().build()
        return quick.newCall(request).execute().use { it.isSuccessful }
    }

    /** The music libraries on [server], read at its first address that answers. */
    suspend fun sections(server: PlexServer): List<PlexSection> = withContext(Dispatchers.IO) {
        val base = PlexLink.firstWorking(server.connections) { answers(it, server.accessToken) }
            ?: throw IOException("The Plex server did not answer at any of its addresses")
        val request = Request.Builder().url("$base/library/sections").plexHeaders(server.accessToken).get().build()
        PlexJson.parseSections(call(Http.client, request))
    }

    /**
     * GET [path] on the chosen server. A failure to connect drops the address
     * in use and tries once more, which tests the others. Blocking.
     */
    fun get(path: String, headers: Map<String, String> = emptyMap()): String {
        val token = PlexStore.serverToken ?: throw IOException("Not signed in to Plex")
        repeat(2) { attempt ->
            val base = PlexLink.base()
            val request = Request.Builder().url(base + path).plexHeaders(token)
                .apply { headers.forEach { (k, v) -> header(k, v) } }
                .get()
                .build()
            try {
                return call(Http.client, request)
            } catch (e: PlexHttpException) {
                throw e
            } catch (e: IOException) {
                PlexLink.invalidate()
                if (attempt == 1) throw e
            }
        }
        throw IOException("Plex did not answer")
    }

    /**
     * A change on the chosen server: [method] on [path], with no body. Sent
     * once, as a second try could make the change twice. Blocking.
     */
    fun send(method: String, path: String): String {
        val token = PlexStore.serverToken ?: throw IOException("Not signed in to Plex")
        val body = if (method == "DELETE") null else ByteArray(0).toRequestBody(null)
        val request = Request.Builder().url(PlexLink.base() + path).plexHeaders(token).method(method, body).build()
        return call(Http.client, request)
    }

    /** The file of track [ratingKey], asked of the server. Blocking. */
    fun partKeyOf(ratingKey: String): String? =
        PlexJson.parseTracks(get("/library/metadata/$ratingKey")).items.firstOrNull()?.partKey

    /** Counts a play of [ratingKey] on the server. Blocking. */
    fun scrobble(ratingKey: String) {
        get("/:/scrobble?identifier=com.plexapp.plugins.library&key=$ratingKey")
    }

    private fun call(client: OkHttpClient, request: Request): String =
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw PlexHttpException(response.code)
            response.body?.string().orEmpty()
        }
}

/** An answer from Plex that was not a success; the message is the code only. */
class PlexHttpException(val code: Int) : IOException("Plex answered $code")
