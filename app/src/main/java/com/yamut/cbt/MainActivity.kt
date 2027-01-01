package com.yamut.cbt

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var violationOverlay: LinearLayout
    private lateinit var btnResumeExam: Button

    @Volatile
    private var isExamActive = false

    private var volUpPressed = false
    private var volDownPressed = false

    private val proctorPin = "2026"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        violationOverlay = findViewById(R.id.violationOverlay)
        btnResumeExam = findViewById(R.id.btnResumeExam)

        btnResumeExam.setOnClickListener {
            if (isExamActive) {
                violationOverlay.visibility = View.GONE
                enforceExamLockMode()
            }
        }

        setupBackHandler()
        setupWebView()
        webView.loadUrl("file:///android_asset/index.html")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }

        webView.addJavascriptInterface(AndroidBridge(), "AndroidApp")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url == null) return false
                if (url.startsWith("file:///android_asset/")) {
                    return false
                }
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                if (isFinishing || isDestroyed) {
                    result?.cancel()
                    return true
                }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("CBT YAMUT")
                    .setMessage(message ?: "")
                    .setCancelable(false)
                    .setPositiveButton("OK") { _, _ -> result?.confirm() }
                    .show()
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                if (isFinishing || isDestroyed) {
                    result?.cancel()
                    return true
                }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Konfirmasi")
                    .setMessage(message ?: "")
                    .setCancelable(false)
                    .setPositiveButton("Ya") { _, _ -> result?.confirm() }
                    .setNegativeButton("Batal") { _, _ -> result?.cancel() }
                    .show()
                return true
            }
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isExamActive) {
                    Toast.makeText(
                        this@MainActivity,
                        "Tombol Kembali dinonaktifkan selama ujian berlangsung.",
                        Toast.LENGTH_SHORT
                    ).show()
                    enforceExamLockMode()
                } else if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun enforceExamLockMode() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        applyImmersiveFullscreen()

        try {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val isLocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
            } else {
                @Suppress("DEPRECATION")
                activityManager.isInLockTaskMode
            }
            if (!isLocked) {
                startLockTask()
            }
        } catch (_: Exception) {
            // Abaikan jika perangkat membatasi startLockTask tanpa Device Owner
        }
    }

    private fun releaseExamLockMode() {
        isExamActive = false
        violationOverlay.visibility = View.GONE

        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        restoreNormalSystemBars()

        try {
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val isLocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
            } else {
                @Suppress("DEPRECATION")
                activityManager.isInLockTaskMode
            }
            if (isLocked) {
                stopLockTask()
            }
        } catch (_: Exception) {
            // Abaikan jika sudah tidak dalam lock task mode
        }
    }

    private fun applyImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }

    private fun restoreNormalSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!isExamActive) return

        if (!hasFocus) {
            violationOverlay.visibility = View.VISIBLE
            enforceExamLockMode()
        } else {
            violationOverlay.visibility = View.GONE
            enforceExamLockMode()
        }
    }

    override fun onPause() {
        super.onPause()
        if (isExamActive) {
            violationOverlay.visibility = View.VISIBLE
        }
    }

    override fun onResume() {
        super.onResume()
        if (isExamActive) {
            enforceExamLockMode()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            volUpPressed = true
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            volDownPressed = true
        }

        if (isExamActive && volUpPressed && volDownPressed) {
            volUpPressed = false
            volDownPressed = false
            showEmergencyPinDialog()
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            volUpPressed = false
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            volDownPressed = false
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun showEmergencyPinDialog() {
        if (isFinishing || isDestroyed) return

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Masukkan PIN Pengawas"
        }

        AlertDialog.Builder(this)
            .setTitle("Keluar Darurat (Pengawas)")
            .setMessage("Masukkan PIN pengawas untuk membuka kunci ujian:")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("Buka Kunci") { _, _ ->
                val enteredPin = input.text.toString().trim()
                if (enteredPin == proctorPin) {
                    releaseExamLockMode()
                    Toast.makeText(this, "Kunci ujian dibuka oleh pengawas.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "PIN pengawas salah!", Toast.LENGTH_SHORT).show()
                    enforceExamLockMode()
                }
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
                enforceExamLockMode()
            }
            .show()
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun mulaiUjian() {
            runOnUiThread {
                isExamActive = true
                violationOverlay.visibility = View.GONE
                enforceExamLockMode()
            }
        }

        @JavascriptInterface
        fun selesaiUjian() {
            runOnUiThread {
                releaseExamLockMode()
            }
        }
    }
}
