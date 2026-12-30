package com.moodlog.app.ui.lock

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.moodlog.app.R
import com.moodlog.app.domain.AppSettings
import com.moodlog.app.ui.theme.MoodTheme

fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

fun biometricAvailable(ctx: Context) =
    BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

fun showBiometric(ctx: Context, onOk: () -> Unit) {
    val a = ctx.findFragmentActivity() ?: return
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(ctx.getString(R.string.app_name)).setSubtitle(ctx.getString(R.string.pin_biometric_prompt))
        .setNegativeButtonText(ctx.getString(R.string.common_cancel))
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK).build()
    BiometricPrompt(a, ContextCompat.getMainExecutor(ctx), object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onOk()
    }).authenticate(info)
}

/** Полноэкранная блокировка поверх приложения. */
@Composable
fun LockScreen(settings: AppSettings, checkPin: (String) -> Boolean, onUnlocked: () -> Unit) {
    val ctx = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    val wrong = stringResource(R.string.pin_wrong)
    val bio = settings.biometric && biometricAvailable(ctx)
    LaunchedEffect(bio) { if (bio) showBiometric(ctx, onUnlocked) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PinPad(
            title = stringResource(R.string.pin_enter), error = error,
            onComplete = { if (checkPin(it)) onUnlocked() else error = wrong },
            onBiometric = if (bio) ({ showBiometric(ctx, onUnlocked) }) else null,
        )
    }
}
