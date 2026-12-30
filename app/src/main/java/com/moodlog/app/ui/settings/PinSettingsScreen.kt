package com.moodlog.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.lock.PinPad
import com.moodlog.app.ui.lock.biometricAvailable
import com.moodlog.app.ui.theme.MoodTheme

private enum class PinStep { NONE, VERIFY_CHANGE, VERIFY_REMOVE, NEW, CONFIRM }

@Composable
fun PinSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf(PinStep.NONE) }
    var first by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val mismatch = stringResource(R.string.pin_mismatch)
    val wrong = stringResource(R.string.pin_wrong)
    BackHandler(step != PinStep.NONE) { step = PinStep.NONE; error = null }

    if (step != PinStep.NONE) {
        ScreenScaffold(stringResource(R.string.pin_title), { step = PinStep.NONE; error = null }) {
            Spacer(Modifier.height(24.dp))
            PinPad(
                title = stringResource(when (step) {
                    PinStep.VERIFY_CHANGE, PinStep.VERIFY_REMOVE -> R.string.pin_enter_current
                    PinStep.NEW -> R.string.pin_enter_new
                    else -> R.string.pin_confirm
                }),
                error = error,
                onComplete = { pin ->
                    when (step) {
                        PinStep.VERIFY_CHANGE, PinStep.VERIFY_REMOVE ->
                            if (!vm.repo.checkPin(s, pin)) error = wrong
                            else if (step == PinStep.VERIFY_CHANGE) { error = null; step = PinStep.NEW }
                            else { vm.update { clearPin() }; error = null; step = PinStep.NONE }
                        PinStep.NEW -> { first = pin; error = null; step = PinStep.CONFIRM }
                        else -> if (pin == first) { vm.update { setPin(pin) }; error = null; step = PinStep.NONE } else { error = mismatch; step = PinStep.NEW }
                    }
                },
            )
        }
        return
    }

    ScreenScaffold(stringResource(R.string.pin_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            if (!s.hasPin) {
                SettingRow(Icons.Filled.Lock, c.accent, stringResource(R.string.pin_set), stringResource(R.string.pin_set_hint), { first = ""; error = null; step = PinStep.NEW })
            } else {
                SettingRow(Icons.Filled.Lock, c.accent, stringResource(R.string.pin_change), null, { error = null; step = PinStep.VERIFY_CHANGE })
                SettingRow(Icons.Filled.Lock, c.textSecondary, stringResource(R.string.pin_remove), null, { error = null; step = PinStep.VERIFY_REMOVE })
            }
        }
        if (s.hasPin) GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            val bio = biometricAvailable(ctx)
            SwitchRow(stringResource(R.string.pin_biometric), stringResource(if (bio) R.string.pin_biometric_hint else R.string.pin_biometric_unavailable), s.biometric && bio, { v -> vm.update { setBiometric(v) } }, enabled = bio)
            SwitchRow(stringResource(R.string.pin_lock_bg), stringResource(R.string.pin_lock_bg_hint), s.lockOnBackground, { v -> vm.update { setLockOnBackground(v) } })
        }
        GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
            SwitchRow(stringResource(R.string.hide_recents), stringResource(R.string.hide_recents_hint), s.hideInRecents, { v -> vm.update { setHideInRecents(v) } })
            SwitchRow(stringResource(R.string.block_screenshots), stringResource(R.string.block_screenshots_hint), s.blockScreenshots, { v -> vm.update { setBlockScreenshots(v) } })
        }
    }
}
