package com.zacksimpson.composer

import android.annotation.SuppressLint
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class EditorMessage(
    val type: String,
    val markdown: String = "",
    val scrollTop: Float = 0f,
    val scrollHeight: Float = 0f,
    val clientHeight: Float = 0f,
)

private val messageJson = Json { ignoreUnknownKeys = true }

// the only thing the page can call
private class EditorHost(private val onMessage: (String) -> Unit) {
    @JavascriptInterface
    fun postMessage(message: String) = onMessage(message)
}

// calls back once the new text is on screen
fun WebView.setMarkdown(markdown: String, onDrawn: () -> Unit) =
    evaluateJavascript("window.composerBridge.setContent(${Json.encodeToString(markdown)})") {
        postVisualStateCallback(
            0,
            object : WebView.VisualStateCallback() {
                override fun onComplete(requestId: Long) = onDrawn()
            },
        )
    }

// the keyboard can only be asked for once the page has taken focus
fun WebView.focusEditor(onFocused: () -> Unit) {
    requestFocus()
    evaluateJavascript("window.composerBridge.focus()") { onFocused() }
}

// y is in page pixels, the same as the scroll messages
fun WebView.scrollPageTo(y: Float) = evaluateJavascript("window.scrollTo(0, $y)", null)

fun WebView.blurEditor() = evaluateJavascript("document.activeElement?.blur()", null)

// no network, file or content access, and no navigation
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MarkdownWebView(
    html: String,
    background: Color,
    onCreated: (WebView) -> Unit,
    onReleased: () -> Unit,
    onMessage: (WebView, EditorMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                // both needed for the viewport scale in the page to apply
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.textZoom = 100
                overScrollMode = View.OVER_SCROLL_NEVER
                isVerticalScrollBarEnabled = false
                setBackgroundColor(background.toArgb())
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                }
                val webView = this
                addJavascriptInterface(
                    EditorHost { raw ->
                        // called off the main thread
                        webView.post { onMessage(webView, messageJson.decodeFromString(raw)) }
                    },
                    "composerHost",
                )
                loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                onCreated(this)
            }
        },
        onRelease = {
            onReleased()
            it.destroy()
        },
    )
}
