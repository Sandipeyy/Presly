package com.sandip.presly.feature_profile.ui.component

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

private val TOKEN_EXTRACTION_SCRIPT = """
    (function() {
        try {
            var token = window.localStorage.getItem('token');
            if (!token) {
                alert('');
                return;
            }
            try {
                var parsed = JSON.parse(token);
                if (typeof parsed === 'string') token = parsed;
            } catch (_) {
                // The stored value may already be a raw token.
            }
            alert(token);
        } catch (_) {
            alert('');
        }
    })();
""".trimIndent()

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

            var tokenExtractionStarted = false
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    val isDiscordApp = url.startsWith("https://discord.com/app")
                    if (isDiscordApp && !tokenExtractionStarted) {
                        tokenExtractionStarted = true
                        view.evaluateJavascript(TOKEN_EXTRACTION_SCRIPT, null)
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    view: WebView,
                    url: String,
                    message: String,
                    result: JsResult
                ): Boolean {
                    result.confirm()
                    if (message.isNotBlank()) onLoginCompleted(message)
                    else android.widget.Toast.makeText(
                        view.context,
                        "Could not read the Discord login session. Please sign in again.",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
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
