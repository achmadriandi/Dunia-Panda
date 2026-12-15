package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GameZone
import com.example.data.OutfitColor
import com.example.data.PandaAccessory
import com.example.data.PandaSticker
import com.example.ui.components.CelebrationOverlay
import java.net.URLEncoder

private class Blox3DBridge(
    private val onGoal: (Int) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onGoalReached(starsCollected: Int) {
        mainHandler.post {
            onGoal(starsCollected)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RobloxWeb3DGameScreen(
    pandaName: String,
    equippedAccessory: PandaAccessory,
    outfitColor: OutfitColor,
    onGameCompleted: (GameZone, String, Long, PandaSticker?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isCompleted by remember { mutableStateOf(false) }
    var collectedStars by remember { mutableStateOf(0) }
    var rewardSent by remember { mutableStateOf(false) }

    val startUrl = remember(pandaName, equippedAccessory, outfitColor) {
        val encName = URLEncoder.encode(pandaName.ifBlank { "Poko" }, "UTF-8")
        "https://appassets.androidplatform.net/assets/roblox3d/index.html" +
            "?name=$encName&color=${outfitColor.id}&acc=${equippedAccessory.id}&embedded=1"
    }

    val webView = remember {
        WebView(context).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isFocusable = true
            isFocusableInTouchMode = true
            isLongClickable = false
            setOnLongClickListener { true }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = true
                loadWithOverviewMode = true
            }

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest
                ): WebResourceResponse? {
                    val uri = request.url
                    if (uri.host != "appassets.androidplatform.net") {
                        return super.shouldInterceptRequest(view, request)
                    }
                    val rawPath = uri.path ?: return null
                    val assetPath = rawPath.removePrefix("/assets/").removePrefix("/")
                    return try {
                        val stream = context.assets.open(assetPath)
                        val mime = when {
                            assetPath.endsWith(".html", ignoreCase = true) -> "text/html"
                            assetPath.endsWith(".js", ignoreCase = true) ||
                                assetPath.endsWith(".mjs", ignoreCase = true) -> "application/javascript"
                            assetPath.endsWith(".css", ignoreCase = true) -> "text/css"
                            assetPath.endsWith(".json", ignoreCase = true) -> "application/json"
                            else -> "application/octet-stream"
                        }
                        WebResourceResponse(
                            mime,
                            "UTF-8",
                            200,
                            "OK",
                            mapOf("Access-Control-Allow-Origin" to "*"),
                            stream
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            addJavascriptInterface(
                Blox3DBridge { stars ->
                    collectedStars = stars
                    isCompleted = true
                    if (!rewardSent) {
                        rewardSent = true
                        onGameCompleted(
                            GameZone.BLOX_THREE,
                            "Taklukkan Dunia Three.js 3D ($stars ★)",
                            5L,
                            PandaSticker.OBBY_CHAMP
                        )
                    }
                },
                "AndroidBridge"
            )

            loadUrl(startUrl)
            requestFocus()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView.removeJavascriptInterface("AndroidBridge")
            webView.destroy()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )

        // Compact Back button neatly tucked at top-left beside Reset Character
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Color(0xCC0F172A), shadowElevation = 4.dp) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("blox_three_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White
                    )
                }
            }
        }
    }

    if (isCompleted) {
        CelebrationOverlay(
            title = "Juara Dunia Three.js 3D!",
            subtitle = "Kamu menaklukkan arena fisika Cannon-es dengan $collectedStars bintang!",
            starsEarned = 5,
            unlockedSticker = PandaSticker.OBBY_CHAMP,
            equippedAccessory = equippedAccessory,
            onPlayAgain = {
                isCompleted = false
                rewardSent = false
                webView.loadUrl(startUrl)
                webView.requestFocus()
            },
            onBackHome = onBack
        )
    }
}
