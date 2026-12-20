package com.vu4ll.monedsa

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.animation.AccelerateInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.vu4ll.monedsa.ui.OnboardingScreen
import androidx.compose.runtime.SideEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vu4ll.monedsa.data.ThemeMode
import com.vu4ll.monedsa.ui.AppNav
import com.vu4ll.monedsa.ui.theme.MonedsaTheme

// AppCompatActivity (not ComponentActivity) so per-app language works on Android < 13.
class MainActivity : AppCompatActivity() {
    // Set once settings have loaded; the coin stays up until then.
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val shownAt = SystemClock.uptimeMillis()
        // Hold the coin briefly even on a fast start so the launch doesn't snap.
        splash.setKeepOnScreenCondition { !ready || SystemClock.uptimeMillis() - shownAt < SPLASH_MIN_MS }
        splash.setOnExitAnimationListener { provider ->
            provider.iconView.animate()
                .scaleX(1.35f).scaleY(1.35f).alpha(0f)
                .setInterpolator(AccelerateInterpolator())
                .setDuration(380)
                .start()
            provider.view.animate()
                .alpha(0f)
                .setStartDelay(120)
                .setDuration(380)
                .withEndAction { provider.remove() }
                .start()
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as MonedsaApp).container
        setContent {
            val settings by container.prefs.settings.collectAsStateWithLifecycle(null)
            val s = settings ?: return@setContent
            if (s.onboardingDone == null) {
                // First launch of this version: people who already use the app skip the welcome
                // screens. Decided before the splash lifts so nothing flashes.
                LaunchedEffect(Unit) {
                    val hasData = container.db.transactions().observeStats().first().total > 0
                    container.prefs.setOnboardingDone(hasData || s.driveConnected)
                }
                return@setContent
            }
            SideEffect { ready = true }
            val dark = when (s.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System bar icons follow the app theme, not only the system one.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            val scope = rememberCoroutineScope()
            MonedsaTheme(dark) {
                Crossfade(s.onboardingDone == true, label = "onboarding") { done ->
                    if (done) AppNav(container, s, onShowWelcome = { scope.launch { container.prefs.setOnboardingDone(false) } })
                    else OnboardingScreen(container, s, onDone = { scope.launch { container.prefs.setOnboardingDone(true) } })
                }
            }
        }
    }

    private companion object {
        const val SPLASH_MIN_MS = 650L
    }
}
