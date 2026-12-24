package com.sandip.presly.feature_profile.ui.component

import android.annotation.SuppressLint
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Discord's WebView login follows the original Kizzy navigation-triggered
 * session handoff. Discord's app is a single-page application, so waiting
 * for onPageFinished and polling localStorage can miss the login transition.
 */
private const val READ_SESSION_SCRIPT = """
    (function () {
        var frame = document.createElement('iframe');
        frame.style.display = 'none';
        document.body.appendChild(frame);

        var rawToken = null;
        try {
            rawToken = frame.contentWindow.localStorage.getItem('token');
        } catch (error) {
            rawToken = null;
        }

        if (!rawToken) {
            window.alert('');
            return;
        }

        var token = rawToken;
        try {
            token = JSON.parse(rawToken);
        } catch (error) {
            // Some Discord clients may store the token without JSON quoting.
        }

        window.alert(typeof token === 'string' ? token : '');
    })();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun DiscordLoginWebView(onLoginCompleted: (String) -> Unit) {
    AndroidView(factory = { context ->
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)

            if (android.os.Build.MANUFACTURER.equals(MOTOROLA, ignoreCase = true)) {
                settings.userAgentString = SAMSUNG_USER_AGENT
            }

            var extractionRequested = false
            var loginDelivered = false

            fun interceptDiscordAppNavigation(url: String): Boolean {
                val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
                if (!uri.host.equals("discord.com", ignoreCase = true)) return false

                val path = uri.path.orEmpty()
                val reachedDiscordApp = path == "/app" || path.startsWith("/channels/")
                if (!reachedDiscordApp || extractionRequested || loginDelivered) return false

                extractionRequested = true
                stopLoading()
                evaluateJavascript(READ_SESSION_SCRIPT, null)
                return true
            }

            webViewClient = object : WebViewClient() {
                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                    return interceptDiscordAppNavigation(url)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    return interceptDiscordAppNavigation(request.url.toString())
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    view: WebView,
                    url: String,
                    message: String,
                    result: JsResult
                ): Boolean {
                    val origin = runCatching { Uri.parse(url).host }.getOrNull()
                    if (!origin.equals("discord.com", ignoreCase = true)) {
                        result.confirm()
                        return true
                    }

                    val token = message.trim()
                    if (token.isNotEmpty() && !loginDelivered) {
                        loginDelivered = true
                        visibility = View.GONE
                        onLoginCompleted(token)
                    } else if (token.isEmpty()) {
                        Toast.makeText(
                            context,
                            "Discord signed in, but Presly could not read the session. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    result.confirm()
                    return true
                }
            }

            loadUrl("https://discord.com/login")
        }
    })
}

private const val MOTOROLA = "motorola"
private const val SAMSUNG_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.363"
