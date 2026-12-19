package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class YouTubePlayerController {
    internal var webView: WebView? = null

    fun play() {
        webView?.evaluateJavascript("if (window.ytPlayer) ytPlayer.playVideo();", null)
    }

    fun pause() {
        webView?.evaluateJavascript("if (window.ytPlayer) ytPlayer.pauseVideo();", null)
    }

    fun seekToMs(ms: Long) {
        val sec = (ms / 1000.0).coerceAtLeast(0.0)
        webView?.evaluateJavascript("if (window.ytPlayer) ytPlayer.seekTo($sec, true);", null)
    }
}

/**
 * Official YouTube IFrame Player API embed inside Android WebView.
 * Adheres strictly to YouTube API Services Terms: never extracts audio, hides ads,
 * or bypasses YouTube playback controls/restrictions.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    controller: YouTubePlayerController = remember { YouTubePlayerController() },
    onTimeUpdate: (positionMs: Long, durationMs: Long) -> Unit,
    onPlayerStateChanged: (stateCode: Int) -> Unit,
    onPlayerError: (errorCode: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeVideoId = remember(videoId) { videoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "") }

    val html = remember(safeVideoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            * { margin: 0; padding: 0; box-sizing: border-box; }
            html, body, #player { width: 100%; height: 100%; background: #000; overflow: hidden; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            var ytPlayer = null;
            var tickTimer = null;

            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                height: '100%',
                width: '100%',
                videoId: '$safeVideoId',
                playerVars: {
                  'playsinline': 1,
                  'rel': 0,
                  'modestbranding': 1,
                  'controls': 1,
                  'fs': 1
                },
                events: {
                  'onReady': function() {
                    if (tickTimer) clearInterval(tickTimer);
                    tickTimer = setInterval(function() {
                      if (ytPlayer && ytPlayer.getCurrentTime && ytPlayer.getDuration) {
                        var pos = Math.round(ytPlayer.getCurrentTime() * 1000);
                        var dur = Math.round(ytPlayer.getDuration() * 1000);
                        if (window.AndroidYT) AndroidYT.onTime(pos, dur);
                      }
                    }, 400);
                  },
                  'onStateChange': function(e) {
                    if (window.AndroidYT) AndroidYT.onState(e.data);
                  },
                  'onError': function(e) {
                    if (window.AndroidYT) AndroidYT.onError(e.data);
                  }
                }
              });
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onTime(posMs: Long, durMs: Long) {
                                post { onTimeUpdate(posMs, durMs) }
                            }

                            @JavascriptInterface
                            fun onState(code: Int) {
                                post { onPlayerStateChanged(code) }
                            }

                            @JavascriptInterface
                            fun onError(code: Int) {
                                post { onPlayerError(code) }
                            }
                        },
                        "AndroidYT"
                    )
                    loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
                    controller.webView = this
                }
            },
            update = { webView ->
                controller.webView = webView
            },
            modifier = Modifier.fillMaxSize()
        )
    }

    DisposableEffect(safeVideoId) {
        onDispose {
            controller.webView?.stopLoading()
            controller.webView?.destroy()
            controller.webView = null
        }
    }
}
