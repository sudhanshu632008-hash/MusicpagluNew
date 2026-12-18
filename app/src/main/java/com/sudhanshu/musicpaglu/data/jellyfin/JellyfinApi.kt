package com.sudhanshu.musicpaglu.data.jellyfin

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder

/** An answer from Jellyfin that was not a success; the message is the code only. */
class JellyfinHttpException(val code: Int) : IOException("Jellyfin answered $code")

/**
 * Jellyfin's web calls. Blocking: called from IO. The token rides in the
 * `Authorization` header ([JellyfinHttp]), never in a URL. Read-only but
 * for the sign-in, Quick Connect, the played mark and the sign-out.
 */
object JellyfinApi {
    private val jsonType = "application/json".toMediaType()

    // ── Sign-in (to an address given, before an account is saved) ──

    /** Whether a Jellyfin server answers at [base], and what it is. */
    fun publicInfo(base: String): JellyfinServerInfo {
        val text = call(JellyfinHttp.quick, Request.Builder().url("$base/System/Info/Public").get().build())
        return JellyfinJson.parseServerInfo(text) ?: throw IOException("Not a Jellyfin server")
    }

    fun authenticate(base: String, username: String, password: String): JellyfinAuthResult {
        val body = buildJsonObject {
            put("Username", username)
            put("Pw", password)
        }.toString().toRequestBody(jsonType)
        val request = Request.Builder().url("$base/Users/AuthenticateByName").signIn().post(body).build()
        return JellyfinJson.parseAuth(call(JellyfinHttp.client, request))
    }

    fun quickConnectEnabled(base: String): Boolean = runCatching {
        JellyfinJson.parseBool(call(JellyfinHttp.quick, Request.Builder().url("$base/QuickConnect/Enabled").signIn().get().build()))
    }.getOrDefault(false)

    fun quickConnectStart(base: String): JellyfinQuickConnect {
        val request = Request.Builder().url("$base/QuickConnect/Initiate").signIn().post(ByteArray(0).toRequestBody(null)).build()
        return JellyfinJson.parseQuickConnect(call(JellyfinHttp.client, request)) ?: throw IOException("No Quick Connect code")
    }

    /** Whether the code was typed in on the server yet. */
    fun quickConnectDone(base: String, secret: String): Boolean {
        val request = Request.Builder().url("$base/QuickConnect/Connect?secret=${enc(secret)}").signIn().get().build()
        return JellyfinJson.parseQuickConnect(call(JellyfinHttp.client, request))?.authenticated == true
    }

    fun authenticateQuickConnect(base: String, secret: String): JellyfinAuthResult {
        val body = buildJsonObject { put("Secret", secret) }.toString().toRequestBody(jsonType)
        val request = Request.Builder().url("$base/Users/AuthenticateWithQuickConnect").signIn().post(body).build()
        return JellyfinJson.parseAuth(call(JellyfinHttp.client, request))
    }

    /** A sign-in call carries the app's name and no token, whatever account is saved. */
    private fun Request.Builder.signIn(): Request.Builder =
        header(
            "Authorization",
            JellyfinConfig.authorization(JellyfinHttp.device, JellyfinStore.deviceId, JellyfinHttp.version, null),
        )

    // ── The signed-in account ──

    /** The user's music libraries. `/UserViews` on Jellyfin 10.9 and newer, the older address before. */
    fun musicViews(): List<JellyfinView> {
        val a = account()
        val text = try {
            get("/UserViews?userId=${enc(a.userId)}")
        } catch (e: JellyfinHttpException) {
            if (e.code != 404) throw e
            get("/Users/${enc(a.userId)}/Views")
        }
        return JellyfinJson.parseMusicViews(text)
    }

    /** One page of the songs under [parentId] (a music library), newest first. */
    fun tracksPage(parentId: String?, start: Int, limit: Int): JellyfinPage<JellyfinTrack> =
        JellyfinJson.parseTracks(get(tracksPath(account().userId, parentId, start, limit)))

    fun tracksPath(userId: String, parentId: String?, start: Int, limit: Int): String =
        "/Items?userId=${enc(userId)}" +
            (parentId?.let { "&parentId=${enc(it)}" } ?: "") +
            "&includeItemTypes=Audio&recursive=true&fields=DateCreated" +
            "&sortBy=DateCreated,SortName&sortOrder=Descending" +
            "&enableImageTypes=Primary&imageTypeLimit=1&enableUserData=false&enableTotalRecordCount=true" +
            "&startIndex=$start&limit=$limit"

    /** One page of the user's favourite songs under [parentId]: [tracksPath] with the favourite filter. */
    fun favoriteTracksPage(parentId: String?, start: Int, limit: Int): JellyfinPage<JellyfinTrack> =
        JellyfinJson.parseTracks(get(tracksPath(account().userId, parentId, start, limit) + "&filters=IsFavorite"))

    fun playlistsPage(start: Int, limit: Int): JellyfinPage<JellyfinPlaylist> =
        JellyfinJson.parsePlaylists(
            get(
                "/Items?userId=${enc(account().userId)}&includeItemTypes=Playlist&recursive=true&fields=ChildCount" +
                    "&sortBy=SortName&enableTotalRecordCount=true&startIndex=$start&limit=$limit",
            ),
        )

    fun playlistTracksPage(playlistId: String, start: Int, limit: Int): JellyfinPage<JellyfinTrack> =
        JellyfinJson.parseTracks(
            get(
                "/Playlists/${enc(playlistId)}/Items?userId=${enc(account().userId)}&fields=DateCreated" +
                    "&enableImageTypes=Primary&imageTypeLimit=1&enableUserData=false&startIndex=$start&limit=$limit",
            ),
        )

    /**
     * Marks [itemId] played for the user, so the server's play count and
     * "played" tick agree with Dial. `/UserPlayedItems` on 10.9 and newer,
     * the older address before.
     */
    fun markPlayed(itemId: String) {
        val a = account()
        try {
            post("/UserPlayedItems/${enc(itemId)}?userId=${enc(a.userId)}")
        } catch (e: JellyfinHttpException) {
            if (e.code != 404) throw e
            post("/Users/${enc(a.userId)}/PlayedItems/${enc(itemId)}")
        }
    }

    /** Ends [account]'s session on the server (Sign out). Best effort. */
    fun logout(account: JellyfinStore.Account) {
        if (account.token.isBlank()) return
        runCatching {
            val request = Request.Builder().url(account.base + "/Sessions/Logout")
                .header(
                    "Authorization",
                    JellyfinConfig.authorization(JellyfinHttp.device, JellyfinStore.deviceId, JellyfinHttp.version, account.token),
                )
                .post(ByteArray(0).toRequestBody(null))
                .build()
            call(JellyfinHttp.quick, request)
        }
    }

    /**
     * Every row of a paged listing, [JellyfinConfig.PAGE_SIZE] at a time:
     * stops on an empty or short page, at the total, or when a server that
     * ignores the start answers the same page again.
     */
    fun <T> readAll(pageSize: Int = JellyfinConfig.PAGE_SIZE, idOf: (T) -> String, page: (start: Int, limit: Int) -> JellyfinPage<T>): List<T> {
        val out = ArrayList<T>()
        val seen = HashSet<String>()
        var start = 0
        repeat(MAX_PAGES) {
            val p = page(start, pageSize)
            val fresh = p.items.filter { seen.add(idOf(it)) }
            out += fresh
            start += pageSize
            if (p.rows == 0 || p.rows < pageSize || start >= p.total) return out
            if (p.items.isNotEmpty() && fresh.isEmpty()) return out
        }
        return out
    }

    /** 400 pages of 500: far past any music library, and a stop for a server that never ends. */
    private const val MAX_PAGES = 400

    fun get(path: String): String = call(JellyfinHttp.client, Request.Builder().url(account().base + path).get().build())

    private fun post(path: String) {
        call(JellyfinHttp.client, Request.Builder().url(account().base + path).post(ByteArray(0).toRequestBody(null)).build())
    }

    /** A change on the server: [method] on [path], with [json] as the body where there is one. Blocking. */
    fun send(method: String, path: String, json: String? = null): String {
        val body = when {
            json != null -> json.toRequestBody("application/json".toMediaType())
            method == "DELETE" -> null
            else -> ByteArray(0).toRequestBody(null)
        }
        return call(JellyfinHttp.client, Request.Builder().url(account().base + path).method(method, body).build())
    }

    /** The signed-in user's id. */
    fun userId(): String = account().userId

    private fun account(): JellyfinStore.Account =
        JellyfinStore.account?.takeIf { it.token.isNotBlank() } ?: throw IOException("Not signed in to Jellyfin")

    private fun call(client: OkHttpClient, request: Request): String =
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw JellyfinHttpException(response.code)
            response.body.string()
        }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
