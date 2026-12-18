package com.sudhanshu.musicpaglu.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sudhanshu.musicpaglu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.File

/**
 * BitChord ships as a sideloaded APK off GitHub Releases rather than through
 * a store, so there's nothing to push an update notice on its own — this
 * polls the repo's "latest release" once per launch and compares its tag
 * against the running build.
 *
 * The update itself is also handled here: the release's `.apk` asset is
 * downloaded into the app's cache and handed to the system package installer,
 * so the whole round trip stays inside the app instead of bouncing out to a
 * browser.
 */
object AppUpdateChecker {

    /**
     * Whether the notice for [latest] comes up by itself: always, unless the
     * listener skipped a version ([skipped]) and [latest] is not newer than it.
     * Settings' Check for updates shows it whatever this says.
     */
    fun noticeWanted(latest: String, skipped: String?): Boolean = skipped.isNullOrBlank() || isNewer(latest, skipped)

    /** Skips [version]: no notice comes up by itself again until a newer one is out. */
    fun skip(version: String) = com.sudhanshu.musicpaglu.data.settings.CustomizationSettings.setSkippedUpdate(version)

    /** The first picture in a release's Markdown or HTML notes, or null with none. */
    fun releaseHeaderImage(notes: String?): String? {
        if (notes.isNullOrBlank()) return null
        MARKDOWN_IMAGE.find(notes)?.let { return it.groupValues[1].trim() }
        return HTML_IMAGE.find(notes)?.groupValues?.get(1)?.trim()
    }

    /** [notes] with the picture at [url] taken out (it heads the notice instead). */
    internal fun withoutImage(notes: String, url: String?): String {
        if (url == null) return notes
        val md = MARKDOWN_IMAGE.find(notes)?.takeIf { it.groupValues[1].trim() == url }
        if (md != null) return notes.removeRange(md.range).trim()
        val html = HTML_IMAGE_TAG.find(notes)?.takeIf { it.value.contains(url) }
        return if (html != null) notes.removeRange(html.range).trim() else notes
    }

    private val MARKDOWN_IMAGE = Regex("""!\[[^\]]*]\(\s*([^)\s]+)[^)]*\)""")
    private val HTML_IMAGE = Regex("""<img[^>]*\bsrc\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val HTML_IMAGE_TAG = Regex("""<img[^>]*>""", RegexOption.IGNORE_CASE)

    data class UpdateInfo(
        val version: String,
        val releaseUrl: String,
        val apkUrl: String?,
        /** The release's own Markdown body, shown as this update's "what's new". */
        val notes: String?,
        /** The first picture in the release's notes, shown at the head of the notice; null for the built-in one. */
        val headerImage: String? = null,
    )

    private const val CACHE_SUBDIR = "updates"

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/sudhanshu632008-hash/MusicpagluNew/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available = _available.asStateFlow()

    /** Where this update's APK download currently stands, for the dialog's progress row. */
    sealed interface DownloadState {
        data object Idle : DownloadState
        data class Downloading(val fraction: Float) : DownloadState
        data class Ready(val file: File) : DownloadState
        data class Failed(val message: String) : DownloadState
    }

    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download = _download.asStateFlow()

    /** Set from the UI thread when the user cancels; polled between network reads. */
    @Volatile
    private var downloadCancelled = false

    /** What asking for the latest release came back with. */
    enum class CheckResult { UPDATE, UP_TO_DATE, NO_RELEASES, FAILED }

    suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .build()
            val (code, body) = Http.client.newCall(request).execute().use { response ->
                response.code to if (response.isSuccessful) response.body?.string() else null
            }
            // No release published yet answers 404.
            if (code == 404) return@runCatching CheckResult.NO_RELEASES
            body ?: return@runCatching CheckResult.FAILED
            val release = json.parseToJsonElement(body) as? JsonObject ?: return@runCatching CheckResult.FAILED
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: return@runCatching CheckResult.FAILED
            val url = release["html_url"]?.jsonPrimitive?.contentOrNull ?: return@runCatching CheckResult.FAILED
            val apkUrl = apkAssetUrl(release)
            val notesBody = release["body"]?.jsonPrimitive?.contentOrNull
            val header = releaseHeaderImage(notesBody)
            // The picture heads the notice; the notes go on without it.
            val notes = notesBody?.let { withoutImage(it, header) }?.let(::dialReleaseNotes)?.let(::withoutVersionTitle)?.takeIf { it.isNotBlank() }
            val latest = tag.removePrefix("v").removePrefix("V")
            if (isNewer(latest, BuildConfig.VERSION_NAME)) {
                _available.value = UpdateInfo(latest, url, apkUrl, notes, header)
                CheckResult.UPDATE
            } else {
                CheckResult.UP_TO_DATE
            }
        }.getOrDefault(CheckResult.FAILED)
    }

    /**
     * Wipes any APK left over from a previous run. Called once at cold start
     * so a downloaded update is only ever "Install Now" for the session that
     * downloaded it — the next launch starts clean rather than trying to work
     * out whether a leftover file is still good.
     */
    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        File(context.cacheDir, CACHE_SUBDIR).listFiles()?.forEach { it.delete() }
    }

    /**
     * The direct download URL of the release's `.apk` for this phone: a
     * release carries one for each ABI (see [pickUpdateApk]). A release with
     * none that fits leaves [UpdateInfo.apkUrl] null and the UI falls back to
     * opening the releases page.
     */
    private fun apkAssetUrl(release: JsonObject): String? = runCatching {
        val assets = release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.filter { it["state"]?.jsonPrimitive?.contentOrNull == "uploaded" }
            .orEmpty()
        val name = pickUpdateApk(
            assets.mapNotNull { it["name"]?.jsonPrimitive?.contentOrNull },
            Build.SUPPORTED_ABIS.toList(),
        )
        assets.firstOrNull { it["name"]?.jsonPrimitive?.contentOrNull == name }
            ?.get("browser_download_url")
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()

    /**
     * Streams the current update's APK into the app cache, reporting progress
     * through [download]. A finished file survives a cancelled dialog: until
     * the state is reset, "Install Now" comes straight back without a second
     * download.
     */
    suspend fun downloadApk(context: Context): Unit = withContext(Dispatchers.IO) {
        val info = _available.value ?: return@withContext
        val url = info.apkUrl ?: return@withContext
        downloadCancelled = false
        _download.value = DownloadState.Downloading(0f)

        runCatching {
            val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
            // Drop anything left over from an earlier attempt.
            dir.listFiles()?.forEach { it.delete() }
            val temp = File(dir, "musicpaglu-${info.version}.apk.tmp")
            val target = File(dir, "musicpaglu-${info.version}.apk")

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/octet-stream")
                .build()
            var expectedLength: Long? = null
            var downloadedBytes = 0L
            Http.client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "Download failed: HTTP ${response.code}" }
                val body = response.body ?: error("Empty download body")
                expectedLength = body.contentLength().takeIf { it > 0 }

                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (downloadCancelled) {
                                temp.delete()
                                _download.value = DownloadState.Idle
                                return@withContext
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            expectedLength?.let { total ->
                                _download.value =
                                    DownloadState.Downloading((downloadedBytes.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (expectedLength != null && downloadedBytes != expectedLength) {
                temp.delete()
                error("Incomplete APK download ($downloadedBytes / $expectedLength bytes)")
            }
            if (downloadedBytes < 1_000_000L || !hasZipMagic(temp)) {
                temp.delete()
                error("Downloaded file is not a valid APK package")
            }
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(temp.absolutePath, 0)
            }
            if (archiveInfo == null) {
                temp.delete()
                error("Downloaded APK could not be parsed by Android")
            }
            if (target.exists()) target.delete()
            check(temp.renameTo(target)) { "Could not finalize APK file" }
            _download.value = DownloadState.Ready(target)
        }.onFailure { error ->
            _download.value = if (downloadCancelled) {
                DownloadState.Idle
            } else {
                DownloadState.Failed(error.message ?: "Download failed")
            }
        }
    }

    /** Stops an in-flight download; the next read loop sees this and bails. */
    fun cancelDownload() {
        downloadCancelled = true
    }

    /** Back to square one after a failure, so the dialog offers Download again. */
    fun resetDownload() {
        _download.value = DownloadState.Idle
    }

    /**
     * Hands a downloaded APK to the system installer.
     *
     * Sideloaded apps need the user's blessing per app ("install unknown apps");
     * without it the installer intent silently does nothing on most ROMs, so
     * the user is sent to that one switch first and taps Install again after.
     */
    fun installApk(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                    .setData(Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        if (!file.exists() || file.length() < 1_000_000L) {
            _download.value = DownloadState.Failed("Update file missing or incomplete. Please download again.")
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("", uri)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK,
            )
        }
        context.startActivity(intent)
    }

    private fun hasZipMagic(file: File): Boolean = runCatching {
        file.inputStream().use { ins ->
            val header = ByteArray(4)
            ins.read(header) == 4 &&
                header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }
    }.getOrDefault(false)

    /** A version split into its numeric dotted parts and whether it carries a "-suffix" (e.g. "-beta2"). */
    private data class ParsedVersion(val parts: List<Int>, val isPreRelease: Boolean)

    private fun parseVersion(raw: String): ParsedVersion {
        val dash = raw.indexOf('-')
        val base = if (dash >= 0) raw.substring(0, dash) else raw
        return ParsedVersion(base.split(".").map { it.toIntOrNull() ?: 0 }, dash >= 0)
    }

    /**
     * Numeric, dot-separated comparison — "1.10" outranks "1.9" — with one
     * extra rule: a "-betaN" build (see the debug build type's
     * `versionNameSuffix` in app/build.gradle.kts) is treated as older than a
     * plain release of the same numbers, since the beta by definition predates
     * the tag it was testing toward. Without this, a beta and the release it
     * matches compare equal and testers never get nudged onto the real build.
     */
    internal fun isNewer(latest: String, current: String): Boolean {
        val l = parseVersion(latest)
        val c = parseVersion(current)
        for (i in 0 until maxOf(l.parts.size, c.parts.size)) {
            val a = l.parts.getOrElse(i) { 0 }
            val b = c.parts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return c.isPreRelease && !l.isPreRelease
    }
}
