package com.sandip.presly.feature_profile.ui.component

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONTokener

private const val SESSION_POLL_INTERVAL_MS = 500L
private const val SESSION_POLL_ATTEMPTS = 60

private const val READ_SESSION_SCRIPT = """
    (function() {
        try {
            var value = window.localStorage.getItem('token');
            if (!value) return null;
            try {
                var parsed = JSON.parse(value);
                if (typeof parsed === 'string') value = parsed;
            } catch (_) {
                // Discord may store the token as a raw string.
            }
            return value || null;
        } catch (_) {
            return null;
        }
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

            val handler = Handler(Looper.getMainLooper())
            var attempts = 0
            var extractionStarted = false
            var loginDelivered = false

            val readSession = object : Runnable {
                override fun run() {
                    if (!isAttachedToWindow || loginDelivered) return
                    evaluateJavascript(READ_SESSION_SCRIPT) { result ->
                        if (!isAttachedToWindow || loginDelivered) return@evaluateJavascript

                        val token = runCatching {
                            JSONTokener(result).nextValue() as? String
                        }.getOrNull()

                        if (!token.isNullOrBlank()) {
                            loginDelivered = true
                            onLoginCompleted(token)
                        } else if (++attempts < SESSION_POLL_ATTEMPTS) {
                            handler.postDelayed(this, SESSION_POLL_INTERVAL_MS)
                        } else {
                            Toast.makeText(
                                context,
                                "Discord session could not be read. Please finish signing in and try again.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    val uri = runCatching { android.net.Uri.parse(url) }.getOrNull()
                    val isDiscordApp = uri?.host == "discord.com" &&
                        (uri.path == "/app" || uri.path?.startsWith("/channels/") == true)

                    if (isDiscordApp && !extractionStarted && !loginDelivered) {
                        extractionStarted = true
                        attempts = 0
                        handler.post(readSession)
                    }
                }
            }

            loadUrl("https://discord.com/login")
        }
    })
}

private const val MOTOROLA = "motorola"
private const val SAMSUNG_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.363"
