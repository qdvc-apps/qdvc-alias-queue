package qdvc.aliasqueue.android.app

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge to edge from the first frame, following the system's mode until the
        // app's own theme setting has been read; AppRoot re-applies it after that.
        applySystemBars(dark = systemIsDark())
        setContent { AppRoot(vm, onDarkResolved = ::applySystemBars) }
    }

    private fun systemIsDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /**
     * Makes both system bars fully transparent, with icons that contrast with the
     * app's theme, so the app's own top and bottom bars show through and the
     * system's back/home/recents buttons sit directly on the app's bottom bar.
     *
     * This app targets SDK 37, and from Android 15 (SDK 35) `window.statusBarColor`
     * and `window.navigationBarColor` — the approach in QDVC Checklists, which
     * targets 34 — are ignored. Two further traps (Cursed Knowledge, "From
     * Android 15, match the navigation bar by turning its scrim off"):
     *  - `enableEdgeToEdge()` with no arguments isn't transparent: its default
     *    navigation style is `SystemBarStyle.auto(…)`, which leaves a translucent
     *    contrast scrim over the three-button navigation bar. Only explicit
     *    `light(…)`/`dark(…)` styles turn it off.
     *  - `isNavigationBarContrastEnforced = false` makes the same intent explicit.
     * Called again whenever the resolved light/dark mode changes, so the icon
     * contrast follows the app's own setting rather than the system's.
     */
    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}
