package com.moodlog.app

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.moodlog.app.data.BackgroundStorage
import com.moodlog.app.data.SeedLocalizer
import kotlinx.coroutines.launch
import com.moodlog.app.security.LockState
import com.moodlog.app.data.prefs.SettingsRepository
import com.moodlog.app.domain.UiPrefs
import com.moodlog.app.ui.lock.LockScreen
import javax.inject.Inject
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.domain.ThemeMode
import com.moodlog.app.ui.AppViewModel
import com.moodlog.app.ui.navigation.MoodLogNavHost
import com.moodlog.app.ui.navigation.Routes
import com.moodlog.app.ui.theme.MoodLogTheme
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.PaletteKey
import com.moodlog.app.ui.theme.StyleMode
import com.moodlog.app.ui.theme.themedBackground
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.draw.drawWithContent
import com.moodlog.app.ui.components.recordInto
import androidx.compose.ui.graphics.Color
import com.moodlog.app.ui.theme.resolveDark
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() { // AppCompat нужен для смены языка приложения (AppCompatDelegate.setApplicationLocales); он же FragmentActivity для BiometricPrompt
    @Inject lateinit var lockState: LockState
    @Inject lateinit var settingsRepo: SettingsRepository
    @Inject lateinit var backgroundStorage: BackgroundStorage
    @Inject lateinit var seedLocalizer: SeedLocalizer
    private var lockOnBg = false

    override fun onStop() {
        super.onStop()
        if (lockOnBg && !isChangingConfigurations) lockState.onBackgrounded()
    }

    override fun onStart() { super.onStart(); lockState.onForegrounded() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Стартовые настроения/занятия/шаблоны, которые пользователь не переименовывал, показываем на текущем языке.
        lifecycleScope.launch { seedLocalizer.relocalize(this@MainActivity) }
        setContent {
            val vm: AppViewModel = hiltViewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val s0 = settings
            val style = s0?.style ?: StyleMode.LIQUID_GLASS
            val palette = s0?.palette ?: PaletteKey.CRIMSON
            val modeDark = (s0?.themeMode ?: ThemeMode.DARK).resolveDark()
            // Liquid Glass is always a deep-dark look, Frosted Glass is always airy light,
            // Minimalism follows the chosen colour mode (dark / light / AMOLED).
            val dark = when (style) {
                StyleMode.FROSTED_GLASS -> false
                StyleMode.LIQUID_GLASS -> true
                StyleMode.MINIMAL -> modeDark
            }
            val amoled = style == StyleMode.MINIMAL && modeDark && s0?.themeMode == ThemeMode.AMOLED
            val locked by lockState.locked.collectAsStateWithLifecycle()
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            if (s0 != null) {
                UiPrefs.update(s0, android.text.format.DateFormat.is24HourFormat(this@MainActivity))
                lockOnBg = s0.hasPin && s0.lockOnBackground
            }
            LaunchedEffect(s0?.hasPin) { if (s0 != null && !s0.hasPin) lockState.unlock() }
            LaunchedEffect(s0?.blockScreenshots, s0?.hideInRecents) {
                if (s0 != null) {
                    val secure = s0.blockScreenshots || (s0.hideInRecents && android.os.Build.VERSION.SDK_INT < 33)
                    if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!s0.hideInRecents && !s0.blockScreenshots)
                }
            }
            DisposableEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
                )
                onDispose { }
            }
            val start = rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(settings != null) {
                val s = settings
                if (start.value == null && s != null) start.value = if (s.onboardingDone || getSharedPreferences("moodlog_boot", MODE_PRIVATE).getBoolean("onboarded", false)) Routes.ENTRIES else Routes.ONBOARDING
            }
            MoodLogTheme(
                dark, amoled = amoled, dynamic = settings?.dynamicColor == true,
                fontKey = settings?.fontKey ?: "default", customFontsJson = settings?.customFontsJson ?: "", fontScale = settings?.fontScale ?: 1f,
                style = style, palette = palette, glassDepth = s0?.glassDepth ?: 0.5f,
            ) {
                val backdrop = androidx.compose.ui.graphics.rememberGraphicsLayer()
                val driftTransition = rememberInfiniteTransition(label = "backgroundDrift")
                val driftState = driftTransition.animateFloat(
                    initialValue = -1f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(18000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "backgroundDriftValue",
                )
                val drift = if (s0?.animations != false) driftState.value else 0f
                Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().drawWithContent { recordInto(backdrop) }.themedBackground(MoodTheme.colors, drift)) {
                // Своё фото на заднем фоне: поверх фона темы, с затемнением и (Android 12+) размытием.
                val bg = settings?.bgImage
                if (bg != null) {
                    AsyncImage(
                        model = backgroundStorage.file(bg), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31 && (settings?.bgBlur ?: 0f) > 0f) Modifier.blur(((settings?.bgBlur ?: 0f) / 2f).dp) else Modifier),
                    )
                    Box(Modifier.fillMaxSize().background((if (MoodTheme.colors.isDark) Color.Black else Color.White).copy(alpha = (settings?.bgDim ?: 0.35f).coerceIn(0f, 0.9f))))
                }
                }
                androidx.compose.runtime.CompositionLocalProvider(com.moodlog.app.ui.components.LocalBackdrop provides backdrop) {
                Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
                    val route = start.value
                    if (route != null && s0 != null) {
                        if (locked && s0.hasPin) LockScreen(s0, { settingsRepo.checkPin(s0, it) }, { lockState.unlock() })
                        else MoodLogNavHost(route)
                    } else Box(Modifier.fillMaxSize())
                }
                }
                }
            }
        }
    }
}
