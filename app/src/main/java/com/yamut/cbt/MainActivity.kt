package com.yamut.cbt

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    companion object {
        private const val EXAM_URL = "file:///android_asset/index.html"
    }

    private lateinit var webView: WebView

    @Volatile
    private var sedangUjian: Boolean = false

    private var isResettingInProgress: Boolean = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Blokir screenshot, screen recording, dan sembunyikan pratinjau di Recent Apps
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
            }
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(AndroidBridge(), "AndroidApp")
        }

        setContentView(webView)
        setupBackHandler()

        if (savedInstanceState == null) {
            webView.loadUrl(EXAM_URL)
        }
    }

    override fun onStop() {
        super.onStop()
        // Otomatis reset ujian jika pengguna keluar ke Home, Recent Apps, atau aplikasi lain
        // Tidak memakai onWindowFocusChanged atau onUserLeaveHint agar status bar (WiFi/data/kecerahan) tetap bebas dipakai
        if (sedangUjian && !isChangingConfigurations) {
            resetExamAndReloadLogin()
        }
    }

    override fun onDestroy() {
        webView.apply {
            stopLoading()
            removeJavascriptInterface("AndroidApp")
            destroy()
        }
        super.onDestroy()
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isExamActive()) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Konfirmasi Keluar")
                        .setMessage("Apakah Anda yakin ingin keluar? Ujian pengayaan akan di-reset dan kembali ke halaman login.")
                        .setCancelable(false)
                        .setPositiveButton("Ya") { dialog, _ ->
                            dialog.dismiss()
                            resetExamAndReloadLogin()
                        }
                        .setNegativeButton("Tidak") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .show()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Keluar Aplikasi")
                        .setMessage("Apakah Anda yakin ingin keluar dari aplikasi CBT YAMUT?")
                        .setPositiveButton("Ya") { dialog, _ ->
                            dialog.dismiss()
                            finish()
                        }
                        .setNegativeButton("Tidak") { dialog, _ ->
                            dialog.dismiss()
                        }
                        .show()
                }
            }
        })
    }

    private fun isExamActive(): Boolean {
        if (sedangUjian) return true

        val latch = CountDownLatch(1)
        var examViewVisible = false

        webView.post {
            webView.evaluateJavascript(
                "(function(){ var el = document.getElementById('view-exam'); return el ? !el.classList.contains('hidden') : false; })()"
            ) { result ->
                examViewVisible = result == "true"
                latch.countDown()
            }
        }

        return try {
            latch.await(250, TimeUnit.MILLISECONDS)
            examViewVisible
        } catch (_: InterruptedException) {
            false
        }
    }

    private fun resetExamAndReloadLogin() {
        if (isResettingInProgress) return
        isResettingInProgress = true
        sedangUjian = false

        webView.post {
            try {
                webView.stopLoading()
                webView.evaluateJavascript(
                    """
                    (function() {
                        try { localStorage.clear(); } catch (e) {}
                        try { sessionStorage.clear(); } catch (e) {}
                    })();
                    """.trimIndent(),
                    null
                )
                webView.loadUrl(EXAM_URL)
            } finally {
                isResettingInProgress = false
            }
        }
    }

    private inner class AndroidBridge {
        @JavascriptInterface
        fun mulaiUjian() {
            runOnUiThread {
                sedangUjian = true
            }
        }

        @JavascriptInterface
        fun selesaiUjian() {
            runOnUiThread {
                sedangUjian = false
            }
        }
    }
}