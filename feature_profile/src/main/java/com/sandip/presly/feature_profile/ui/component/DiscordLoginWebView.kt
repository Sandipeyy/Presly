package com.sandip.presly.feature_profile.ui.component

import android.annotation.SuppressLint
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Keep the original Kizzy WebView handoff: after Discord navigates to /app,
 * run the iframe localStorage snippet and receive its alert through WebChromeClient.
 */
private const val JS_SNIPPET =
    "javascript:(function()%7Bvar%20i%3Ddocument.createElement('iframe')%3Bdocument.body.appendChild(i)%3Balert(i.contentWindow.localStorage.token.slice(1,-1))%7D)()"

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

            if (android.os.Build.MANUFACTURER.equals(MOTOROLA, ignoreCase = true)) {
                settings.userAgentString = SAMSUNG_USER_AGENT
            }

            var loginDelivered = false

            fun handleDiscordNavigation(url: String): Boolean {
                val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
                if (!uri.host.equals("discord.com", ignoreCase = true)) return false
                if (!uri.path.orEmpty().endsWith("/app")) return false

                stopLoading()
                loadUrl(JS_SNIPPET)
                visibility = View.GONE
                return false
            }

            webViewClient = object : WebViewClient() {
                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                    return handleDiscordNavigation(url)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    view: WebView,
                    url: String,
                    message: String,
                    result: JsResult
                ): Boolean {
                    val host = runCatching { Uri.parse(url).host }.getOrNull()
                    if (!host.equals("discord.com", ignoreCase = true)) {
                        result.confirm()
                        return true
                    }

                    val token = message.trim()
                    if (token.isNotEmpty() && !loginDelivered) {
                        loginDelivered = true
                        onLoginCompleted(token)
                    } else if (token.isEmpty()) {
                        Toast.makeText(
                            context,
                            "Discord did not return a session token. Please sign in again.",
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
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.1 Mobile Safari/537.363"
