/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * DiscordLoginWebView.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_profile.ui.component

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

private const val TOKEN_EXTRACTION_SCRIPT = """
    (function() {
        var frame = document.createElement('iframe');
        document.body.appendChild(frame);
        var token = frame.contentWindow.localStorage.getItem('token');
        frame.remove();
        if (!token) {
            alert('');
            return;
        }
        try {
            var parsed = JSON.parse(token);
            if (typeof parsed === 'string') token = parsed;
        } catch (_) {
            // Discord may store the token as a raw string rather than JSON.
        }
        alert(token);
    })()
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun DiscordLoginWebView(
    onLoginCompleted: (String) -> Unit,
) {
    val url = "https://discord.com/login"
    AndroidView(factory = {
        WebView(it).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            webViewClient = object : WebViewClient() {

                @Deprecated("Deprecated in Java")
                override fun shouldOverrideUrlLoading(
                    webView: WebView,
                    url: String,
                ): Boolean {
                    stopLoading()
                    if (url.endsWith("/app")) {
                        evaluateJavascript(TOKEN_EXTRACTION_SCRIPT, null)
                        visibility = View.GONE
                    }
                    return false
                }
            }
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true

            /*
                Motorola users are not able to sign into discord in a WebView:
                This issue is the fault of how Motorola phones (on every model) form the WebKit UA,
                which breaks Discord's UA parsing. This makes the browser unidentifiable.

                see https://github.com/dead8309/Kizzy/issues/345#issuecomment-2699729072
             */
            if (android.os.Build.MANUFACTURER.equals(MOTOROLA, ignoreCase = true)) {
                settings.userAgentString = SAMSUNG_USER_AGENT
            }
            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    view: WebView,
                    url: String,
                    message: String,
                    result: JsResult,
                ): Boolean {
                    if (message.isNotBlank()) {
                        onLoginCompleted(message)
                        visibility = View.GONE
                    } else {
                        android.widget.Toast.makeText(
                            view.context,
                            "Could not read the Discord login session. Please try signing in again.",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                    result.confirm()
                    return true
                }
            }
            loadUrl(url)
        }
    })
}
private const val MOTOROLA = "motorola"
private const val SAMSUNG_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.363"