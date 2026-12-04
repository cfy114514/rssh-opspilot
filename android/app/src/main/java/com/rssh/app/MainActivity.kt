package com.rssh.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : TauriActivity() {
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private var backNavigationEnabled = false
    private var imeVisible = false
    private lateinit var onBackRequested: () -> Unit
    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            onBackRequested()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, backCallback)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                SshKeepAliveService.sessionsActive.collect { active ->
                    if (active) {
                        SshKeepAliveService.startIfNeeded(this@MainActivity)
                        requestSshNotificationsOnce()
                    }
                }
            }
        }

        val content = findViewById<android.view.View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val caption = insets.getInsets(WindowInsetsCompat.Type.captionBar())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            updateBackCallback()
            val bottom = maxOf(bars.bottom, ime.bottom)
            // The app's top navigation replaces the hidden status bar. Do not
            // reserve that row for the cutout, natively or via CSS safe-area.
            // Keep the window caption, side cutouts, bottom bar and IME clear.
            view.setPadding(bars.left, caption.top, bars.right, bottom)
            WindowInsetsCompat.CONSUMED
        }
        hideStatusBar()
    }

    private fun requestSshNotificationsOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val preferences = getPreferences(MODE_PRIVATE)
        if (preferences.getBoolean("sshNotificationsRequested", false)) return
        preferences.edit().putBoolean("sshNotificationsRequested", true).apply()
        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onWebViewCreate(webView: WebView) {
        super.onWebViewCreate(webView)
        // Match the starting window until the document paints its saved theme.
        webView.setBackgroundColor(getColor(R.color.startup_background))
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    private fun hideStatusBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    fun setBackNavigation(enabled: Boolean, onBack: () -> Unit) {
        onBackRequested = onBack
        backNavigationEnabled = enabled
        updateBackCallback()
    }

    private fun updateBackCallback() {
        // Let the system dismiss the IME before navigating within the app.
        backCallback.isEnabled = backNavigationEnabled && !imeVisible
    }
}
