package com.sudhanshu.musicpaglu.jellyfin

import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream
import kotlin.math.PI
import kotlin.math.sin

/**
 * A tiny Jellyfin server for tests, and for looking at the app on a device
 * through `adb reverse` (see [FakeJellyfinServerHold]). It answers the calls
 * Dial makes, the way Jellyfin 10.10 does, from made-up data:
 *
 * - `/System/Info/Public`, `/Users/AuthenticateByName` (user [USER], password [PASSWORD]),
 *   Quick Connect (code [QUICK_CODE], approved after [quickConnectPolls] polls),
 * - `/UserViews` (one music library, one film library), `/Items` paged for
 *   songs and playlists, `/Playlists/{id}/Items`,
 * - `/Audio/{id}/universal` (a short WAV tone), `/Items/{id}/Images/Primary` (a PNG),
 * - `/UserPlayedItems/{id}` and `/Sessions/Logout`.
 *
 * Every call but the public ones needs the `Authorization: MediaBrowser …
 * Token="…"` header; without it the answer is 401. [requests] keeps what came in.
 */
class FakeJellyfinServer(
    /** How many songs the music library has. */
    val songCount: Int = 12,
    /** Songs with fields left out (no run time, no album artist, no pictures), as some servers send. */
    val sparse: Boolean = false,
) : AutoCloseable {
    companion object {
        const val USER = "dial"
        const val PASSWORD = "test"
        const val TOKEN = "fake-token-0123456789"
        const val USER_ID = "u0000000000000000000000000000001"
        const val SERVER_ID = "fakeserver0000000000000000000001"
        const val MUSIC_VIEW = "view0000000000000000000000music"
        const val PLAYLIST_ID = "plist000000000000000000000000001"
        const val QUICK_CODE = "246810"
        const val QUICK_SECRET = "qc-secret-abcdef"

        private val ALBUMS = listOf(
            Triple("Night Drive", "The Test Pattern", 0xE04F5F),
            Triple("Paper Moons", "Quiet Static", 0x3D7ED8),
            Triple("Garden Hours", "Lumen & Co.", 0x4CAF7A),
        )
    }

    val server = MockWebServer()
    val requests = CopyOnWriteArrayList<RecordedRequest>()
    val played = CopyOnWriteArrayList<String>()
    @Volatile var quickConnectPolls = 1
    @Volatile var tokenValid = true
    private val polls = AtomicInteger()
    private val wav: ByteArray by lazy { tone(seconds = 20) }

    fun start(port: Int = 0): FakeJellyfinServer {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                return runCatching { answer(request) }.getOrElse { MockResponse().setResponseCode(500) }
            }
        }
        server.start(java.net.InetAddress.getByName("127.0.0.1"), port)
        return this
    }

    /** `http://127.0.0.1:<port>` */
    val base: String get() = "http://127.0.0.1:${server.port}"

    override fun close() = server.shutdown()

    private fun json(body: String, code: Int = 200) = MockResponse()
        .setResponseCode(code)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .setBody(body)

    private fun authorized(request: RecordedRequest): Boolean {
        val header = request.getHeader("Authorization").orEmpty()
        return tokenValid && header.startsWith("MediaBrowser ") && "Token=\"$TOKEN\"" in header
    }

    private fun answer(request: RecordedRequest): MockResponse {
        val url = request.requestUrl ?: return MockResponse().setResponseCode(400)
        val path = url.encodedPath
        val method = request.method.orEmpty()
        when {
            path == "/System/Info/Public" ->
                return json("""{"LocalAddress":"$base","ServerName":"Fake Jellyfin","Version":"10.10.7","ProductName":"Jellyfin Server","Id":"$SERVER_ID","StartupWizardCompleted":true}""")
            path == "/Users/AuthenticateByName" && method == "POST" -> {
                val body = request.body.clone().readUtf8()
                return if ("\"Username\":\"$USER\"" in body && "\"Pw\":\"$PASSWORD\"" in body) {
                    tokenValid = true
                    json(authResult())
                } else {
                    json("""{"error":"bad"}""", 401)
                }
            }
            path == "/QuickConnect/Enabled" -> return json("true")
            path == "/QuickConnect/Initiate" && method == "POST" -> {
                polls.set(0)
                return json("""{"Authenticated":false,"Secret":"$QUICK_SECRET","Code":"$QUICK_CODE","DeviceId":"x","DeviceName":"x","AppName":"Dial","AppVersion":"1","DateAdded":"2026-01-01T00:00:00Z"}""")
            }
            path == "/QuickConnect/Connect" -> {
                val done = url.queryParameter("secret") == QUICK_SECRET && polls.incrementAndGet() >= quickConnectPolls
                return json("""{"Authenticated":$done,"Secret":"$QUICK_SECRET","Code":"$QUICK_CODE"}""")
            }
            path == "/Users/AuthenticateWithQuickConnect" && method == "POST" -> {
                val ok = QUICK_SECRET in request.body.clone().readUtf8() && polls.get() >= quickConnectPolls
                return if (ok) json(authResult()) else json("{}", 401)
            }
        }
        // Pictures need no sign-in on Jellyfin.
        Regex("^/Items/([^/]+)/Images/Primary$").find(path)?.let { m ->
            return MockResponse()
                .addHeader("Content-Type", "image/png")
                .setBody(Buffer().write(picture(m.groupValues[1])))
        }
        if (!authorized(request)) return json("""{"error":"unauthorized"}""", 401)
        Regex("^/Audio/([^/]+)/universal$").find(path)?.let {
            return MockResponse()
                .addHeader("Content-Type", "audio/wav")
                .addHeader("Accept-Ranges", "none")
                .setBody(Buffer().write(wav))
        }
        Regex("^/UserPlayedItems/([^/]+)$").find(path)?.let { m ->
            if (method == "POST") {
                played += m.groupValues[1]
                return json("""{"Played":true,"PlayCount":1}""")
            }
        }
        if (path == "/Sessions/Logout") return MockResponse().setResponseCode(204)
        if (path == "/UserViews") {
            return json(
                """{"Items":[
                  {"Name":"Music","Id":"$MUSIC_VIEW","CollectionType":"music","Type":"CollectionFolder"},
                  {"Name":"Films","Id":"view-films","CollectionType":"movies","Type":"CollectionFolder"}
                ],"TotalRecordCount":2,"StartIndex":0}""",
            )
        }
        if (path == "/Items") {
            val types = url.queryParameter("includeItemTypes").orEmpty()
            val start = url.queryParameter("startIndex")?.toIntOrNull() ?: 0
            val limit = url.queryParameter("limit")?.toIntOrNull() ?: 100
            if (types == "Playlist") {
                return json(
                    """{"Items":[
                      {"Name":"Road Trip","Id":"$PLAYLIST_ID","Type":"Playlist","MediaType":"Audio","ChildCount":3,"ImageTags":{"Primary":"pl1"}},
                      {"Name":"Clips","Id":"plist-video","Type":"Playlist","MediaType":"Video","ChildCount":9}
                    ],"TotalRecordCount":2,"StartIndex":0}""",
                )
            }
            if (types == "Audio") {
                val rows = (start until minOf(start + limit, songCount)).map(::track)
                return json("""{"Items":[${rows.joinToString(",")}],"TotalRecordCount":$songCount,"StartIndex":$start}""")
            }
        }
        if (path == "/Playlists/$PLAYLIST_ID/Items") {
            val rows = listOf(2, 0, 2).map(::track)
            return json("""{"Items":[${rows.joinToString(",")}],"TotalRecordCount":3,"StartIndex":0}""")
        }
        return json("{}", 404)
    }

    private fun authResult() =
        """{"User":{"Name":"$USER","ServerId":"$SERVER_ID","Id":"$USER_ID"},"SessionInfo":{},"AccessToken":"$TOKEN","ServerId":"$SERVER_ID"}"""

    fun trackId(i: Int) = "song%028d".format(i)

    private fun track(i: Int): String {
        val (album, artist, _) = ALBUMS[i % ALBUMS.size]
        val albumId = "album%027d".format(i % ALBUMS.size)
        val id = trackId(i)
        val name = "Track ${i + 1}"
        if (sparse && i % 2 == 1) {
            // No run time, no album artist, no artists list (only ArtistItems), no pictures, no date.
            return """{"Name":"$name","Id":"$id","Type":"Audio","Album":"$album","ArtistItems":[{"Name":"$artist","Id":"a$i"}]}"""
        }
        val seconds = 150 + i * 7
        return """{"Name":"$name","Id":"$id","ServerId":"$SERVER_ID","Type":"Audio","MediaType":"Audio",
            "RunTimeTicks":${seconds * 10_000_000L},"ProductionYear":${2000 + i % 20},"IndexNumber":${i / ALBUMS.size + 1},
            "ParentIndexNumber":1,"Album":"$album","AlbumId":"$albumId","AlbumPrimaryImageTag":"tag${i % ALBUMS.size}",
            "AlbumArtist":"$artist","AlbumArtists":[{"Name":"$artist","Id":"aa"}],"Artists":["$artist"],
            "ArtistItems":[{"Name":"$artist","Id":"a$i"}],"ImageTags":{},"Container":"wav",
            "DateCreated":"2026-0${1 + i % 9}-1${i % 9}T12:34:56.1234567Z"}"""
    }

    /** A square of the album's colour with a lighter disc, so covers can be told apart. A PNG, written by hand. */
    private fun picture(itemId: String): ByteArray {
        val index = itemId.takeLast(1).toIntOrNull() ?: 0
        val rgb = ALBUMS.getOrNull(index % ALBUMS.size)?.third ?: 0x888888
        val size = 256
        fun lighter(c: Int) = minOf(255, c + (255 - c) / 2)
        val raw = ByteArrayOutputStream()
        for (y in 0 until size) {
            raw.write(0) // no filter
            for (x in 0 until size) {
                val dx = x - 128
                val dy = y - 128
                val inDisc = dx * dx + dy * dy < 80 * 80
                val inHole = dx * dx + dy * dy < 16 * 16
                for (shift in intArrayOf(16, 8, 0)) {
                    val c = (rgb shr shift) and 0xFF
                    raw.write(if (inHole) c / 2 else if (inDisc) lighter(c) else c)
                }
            }
        }
        val idat = ByteArrayOutputStream().also { out -> DeflaterOutputStream(out).use { it.write(raw.toByteArray()) } }.toByteArray()
        val ihdr = ByteBuffer.allocate(13).putInt(size).putInt(size).put(8).put(2).put(0).put(0).put(0).array()
        val png = ByteArrayOutputStream()
        png.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
        fun chunk(type: String, data: ByteArray) {
            png.write(ByteBuffer.allocate(4).putInt(data.size).array())
            val body = type.toByteArray() + data
            png.write(body)
            png.write(ByteBuffer.allocate(4).putInt(CRC32().apply { update(body) }.value.toInt()).array())
        }
        chunk("IHDR", ihdr)
        chunk("IDAT", idat)
        chunk("IEND", ByteArray(0))
        return png.toByteArray()
    }

    /** A soft two-note tone as a 16-bit mono WAV file: something to hear on the device. */
    private fun tone(seconds: Int, rate: Int = 22_050): ByteArray {
        val samples = seconds * rate
        val data = ByteBuffer.allocate(samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (n in 0 until samples) {
            val t = n.toDouble() / rate
            val freq = if ((t.toInt() % 2) == 0) 440.0 else 554.37
            data.putShort((sin(2 * PI * freq * t) * 6000).toInt().toShort())
        }
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + samples * 2); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1); putInt(rate); putInt(rate * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(samples * 2)
        }
        return header.array() + data.array()
    }
}
