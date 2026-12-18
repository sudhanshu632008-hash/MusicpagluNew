package com.sudhanshu.musicpaglu.auth

import android.annotation.SuppressLint
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.R
import com.sudhanshu.musicpaglu.data.DebugLog as Log
import com.sudhanshu.musicpaglu.data.monochrome.MonochromeApi
import com.sudhanshu.musicpaglu.data.monochrome.MonochromeSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.URLDecoder

/**
 * Monochrome's social sign-in (Google, GitHub, Discord) in an in-app WebView.
 *
 * Done the way Monochrome's own app does it in its native build (auth.js,
 * `_signInSocial` and `handleNativeOAuthCallback`): ask the auth server for
 * the provider's page with the native callback, open that page, and wait for
 * the server to send the browser on to `monochrome://auth-callback?secret=…`.
 * The secret is the session token. The OAuth state cookies the first request
 * set are put in the WebView's jar first, so the callback carries them.
 *
 * Hosted as a root overlay ([MonochromeSocialHost]), like the Spotify and
 * Discord sign-ins: see SpotifyLoginScreen for why a WebView is never put
 * inside the blurred page content.
 */
object MonochromeSocial {

    /** better-auth's provider ids, and the names shown on the buttons. */
    val PROVIDERS = listOf("google" to "Google", "github" to "GitHub", "discord" to "Discord")

    private val _provider = MutableStateFlow<String?>(null)
    val provider: StateFlow<String?> = _provider.asStateFlow()

    fun start(provider: String) {
        _provider.value = provider
    }

    fun close() {
        _provider.value = null
    }
}

private const val CALLBACK_SCHEME = "monochrome"
private val SESSION_COOKIES = listOf("__Secure-better-auth.session_token", "better-auth.session_token")

/** The full-screen sign-in, while [MonochromeSocial.provider] is set. Placed once at the root. */
@Composable
fun MonochromeSocialHost() {
    val provider by MonochromeSocial.provider.collectAsStateWithLifecycle()
    val current = provider ?: return
    BackHandler { MonochromeSocial.close() }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { MonochromeSocial.close() }) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    stringResource(R.string.monochrome_sign_in_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            MonochromeSocialLogin(provider = current, modifier = Modifier.navigationBarsPadding())
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MonochromeSocialLogin(provider: String, modifier: Modifier = Modifier) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    // The provider's page. The WebView is made only once it is known: an
    // empty WebView painted the whole window black on the phone.
    var startUrl by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pageColor = MaterialTheme.colorScheme.background.toArgb()

    fun finish(token: String) {
        if (finished) return
        finished = true
        webView?.visibility = View.GONE
        scope.launch {
            MonochromeSync.signInWithToken(token)
                .onSuccess {
                    MonochromeSync.pollNow()
                    MonochromeSocial.close()
                }
                .onFailure {
                    finished = false
                    error = it.message ?: it.javaClass.simpleName
                }
        }
    }

    /** True when [url] is the callback link; then the sign-in is finished or has failed. */
    fun handleCallback(url: String?): Boolean {
        val uri = url?.let(Uri::parse) ?: return false
        if (uri.scheme != CALLBACK_SCHEME) return false
        val params = callbackParams(uri)
        val secret = params["secret"]
        when {
            params["error"] != null -> error = listOfNotNull(params["error"], params["error_description"]).joinToString(": ")
            !secret.isNullOrBlank() -> finish(secret)
            else -> error = "Monochrome did not send a session"
        }
        return true
    }

    /** The fallback: a session cookie the server set on its own pages. */
    fun sessionFromCookie() {
        val raw = CookieManager.getInstance().getCookie(MonochromeApi.AUTH_BASE) ?: return
        val token = raw.split(";").map { it.trim() }.firstNotNullOfOrNull { cookie ->
            SESSION_COOKIES.firstOrNull { cookie.startsWith("$it=") }?.let { name -> cookie.substringAfter("$name=") }
        }?.let { URLDecoder.decode(it, "UTF-8") }?.takeIf { it.isNotBlank() } ?: return
        finish(token)
    }

    Column(modifier.fillMaxSize()) {
        error?.let {
            Text(
                text = stringResource(R.string.monochrome_social_failed, it),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        val url = startUrl ?: return@Column
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    setBackgroundColor(pageColor)
                    // Google turns away a user agent that says it is a WebView.
                    settings.userAgentString = browserUserAgent(settings.userAgentString)
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val url = request.url.toString()
                            if (handleCallback(url)) return true
                            // Only web pages; an intent:// or app link has no place in a sign-in.
                            return request.url.scheme != "https" && request.url.scheme != "http"
                        }

                        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                            handleCallback(url)
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) handleCallback(request.url.toString())
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            canGoBack = view.canGoBack()
                            if (url?.startsWith(MonochromeApi.AUTH_BASE) == true) sessionFromCookie()
                        }
                    }
                    webView = this
                    loadUrl(url)
                }
            },
            onRelease = { it.destroy() },
        )
    }

    LaunchedEffect(provider) {
        runCatching { MonochromeApi.startSocial(provider) }
            .onSuccess { start ->
                val cookies = CookieManager.getInstance()
                start.cookies.forEach { cookies.setCookie(MonochromeApi.AUTH_BASE, it) }
                cookies.flush()
                startUrl = start.url
            }
            .onFailure {
                Log.w("MonochromeSocial", "social sign-in did not start: ${it.message}")
                error = it.message ?: it.javaClass.simpleName
            }
    }

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }
}

/** The callback's query, or its fragment when the query is empty (as auth.js reads it). */
private fun callbackParams(uri: Uri): Map<String, String> {
    val query = uri.encodedQuery?.takeIf { it.isNotBlank() } ?: uri.encodedFragment.orEmpty()
    return query.split("&").mapNotNull { part ->
        val key = part.substringBefore("=").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        URLDecoder.decode(key, "UTF-8") to URLDecoder.decode(part.substringAfter("=", ""), "UTF-8")
    }.toMap()
}
