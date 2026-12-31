package com.moodlog.app.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodlog.app.R
import com.moodlog.app.ui.components.PageDots
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.themedBackground

@Composable
fun OnboardingScreen(onFinished: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = MoodTheme.colors
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.finish(onFinished) }
    BackHandler(enabled = s.page > 0) { vm.back() }

    val onNext: () -> Unit = {
        if (s.page < ONBOARDING_LAST_PAGE) vm.next()
        else if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.finish(onFinished)
    }
    val navStyle = TextStyle(color = c.accent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

    Box(Modifier.fillMaxSize().themedBackground(c)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            PageDots(
                ONBOARDING_LAST_PAGE + 1,
                s.page,
                Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp, bottom = 4.dp),
            )
            AnimatedContent(
                targetState = s.page,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val fwd = targetState > initialState
                    (slideInHorizontally(tween(300)) { if (fwd) it else -it } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(300)) { if (fwd) -it else it } + fadeOut(tween(300)))
                },
                label = "onboarding",
            ) { page ->
                when (page) {
                    0 -> WelcomePage(
                        language = s.language,
                        style = s.style,
                        onLanguage = { l ->
                            vm.setLanguage(l)
                            com.moodlog.app.util.AppLocale.apply(context, l)
                        },
                        onStyle = vm::setStyle,
                        onStart = vm::next,
                    )
                    1 -> PalettePage(s.paletteId, s.faceStyle, vm::setPalette, vm::setFaceStyle)
                    2 -> ActivitySetsPage(s.selectedSets, vm::toggleSet)
                    else -> ReminderPage(s.hour, s.minute, vm::setTime)
                }
            }
            if (s.page > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = vm::back) { Text(stringResource(R.string.onb_back), style = navStyle.copy(color = c.textSecondary)) }
                    TextButton(onClick = onNext) { Text(stringResource(R.string.onb_next), style = navStyle) }
                }
            }
        }
    }
}
