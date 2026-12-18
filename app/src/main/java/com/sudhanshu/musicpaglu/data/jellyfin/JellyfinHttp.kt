package com.sudhanshu.musicpaglu.data.jellyfin

import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * The HTTP client for Jellyfin, and only for Jellyfin: API calls, streams
 * and covers all go through [client].
 *
 * Plain http. The app forbids it (the network security config), and many
 * home servers have nothing else. This client may reach ONE server over
 * http: the one the listener typed with `http://` and said yes to after the
 * "not encrypted" warning ([allowPlainHttp]). A request to it is sent to
 * the name [PLAIN_ALIAS] (a `.invalid` name nothing else can resolve, the one
 * name the security config lets through in plain text), which this client's
 * own [Dns] turns into that server's address; the `Host` header keeps the
 * real name. Every other client in the app, and this one for every other
 * address, stays https only.
 *
 * Also here: the `Authorization` header with the token (only to the server
 * signed in to), a log line for each failed request (path only, see
 * [JellyfinLog]), and a 401 on a signed-in call signs out ([JellyfinStore.markExpired]).
 */
object JellyfinHttp {
    const val PLAIN_ALIAS = "jellyfin-http.invalid"

    /** The device and app named in the `Authorization` header; set at start-up. */
    @Volatile var device: String = "Android"
    @Volatile var version: String = "0"

    /** The host and port allowed over plain http, or null. */
    @Volatile private var plain: Pair<String, Int>? = null

    /** Lets [base] (an `http://` address the listener said yes to) be reached; null to allow none. */
    fun allowPlainHttp(base: String?) {
        plain = base?.takeIf(JellyfinConfig::isPlainHttp)?.toHttpUrlOrNull()?.let { it.host to it.port }
    }

    fun plainHttpAllowedFor(base: String): Boolean {
        val url = base.toHttpUrlOrNull() ?: return false
        return url.scheme == "http" && plain == (url.host to url.port)
    }

    private val dns = Dns { hostname ->
        if (hostname == PLAIN_ALIAS) {
            val host = plain?.first ?: throw UnknownHostException("No plain http Jellyfin server is allowed")
            Dns.SYSTEM.lookup(host)
        } else {
            Dns.SYSTEM.lookup(hostname)
        }
    }

    /** [request] as it is sent: on the alias when it is to the allowed plain http server. */
    fun route(request: Request): Request {
        val url = request.url
        val allowed = plain ?: return request
        if (url.scheme != "http" || url.host != allowed.first || url.port != allowed.second) return request
        return request.newBuilder()
            .url(url.newBuilder().host(PLAIN_ALIAS).build())
            .header("Host", hostHeader(url))
            .build()
    }

    private fun hostHeader(url: HttpUrl): String {
        val host = if (':' in url.host) "[${url.host}]" else url.host
        return if (url.port == HttpUrl.defaultPort(url.scheme)) host else "$host:${url.port}"
    }

    /** The account's token, for a request to the account's own server only. */
    private fun tokenFor(url: HttpUrl): String? {
        val account = JellyfinStore.account ?: return null
        val base = account.base.toHttpUrlOrNull() ?: return null
        if (base.scheme != url.scheme || base.host != url.host || base.port != url.port) return null
        return account.token.takeIf { it.isNotBlank() }
    }

    private val interceptor = Interceptor { chain ->
        val original = chain.request()
        val token = if (original.header("Authorization") == null) tokenFor(original.url) else null
        val signed = if (original.header("Authorization") == null) {
            original.newBuilder()
                .header("Authorization", JellyfinConfig.authorization(device, JellyfinStore.deviceId, version, token))
                .build()
        } else {
            original
        }
        val path = original.url.encodedPath
        val response: Response = try {
            chain.proceed(route(signed))
        } catch (e: IOException) {
            JellyfinLog.failed(original.method, path, 0, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
            throw e
        }
        if (!response.isSuccessful) {
            JellyfinLog.failed(original.method, path, response.code, reasonFor(response.code))
            if (response.code == 401 && token != null) JellyfinStore.markExpired()
        }
        response
    }

    private fun reasonFor(code: Int): String = when (code) {
        400 -> "bad request"
        401 -> "not signed in, or the token was turned down"
        403 -> "not allowed for this user"
        404 -> "not found (another server version?)"
        in 500..599 -> "server error"
        else -> "HTTP error"
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
            .dns(dns)
            .addInterceptor(interceptor)
            .build()
    }

    /** For trying an address while signing in: a server that is not there is given up on fast. */
    val quick: OkHttpClient by lazy {
        client.newBuilder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    /** For tests: resolves [alias] the same way, without the network. */
    internal fun resolveForTest(hostname: String): List<InetAddress> = dns.lookup(hostname)
}
