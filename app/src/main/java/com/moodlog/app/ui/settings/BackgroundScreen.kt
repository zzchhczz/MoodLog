package com.moodlog.app.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.moodlog.app.R
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import kotlinx.coroutines.launch

/** «Больше → Фон приложения»: своё фото на задний фон (с затемнением и размытием). */
@Composable
fun BackgroundScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val scope = rememberCoroutineScope()
    val s by vm.settings.collectAsStateWithLifecycle()
    var failed by remember { mutableStateOf(false) }
    var dim by remember(s.bgDim) { mutableFloatStateOf(s.bgDim) }
    var blur by remember(s.bgBlur) { mutableFloatStateOf(s.bgBlur) }
    val blurOk = Build.VERSION.SDK_INT >= 31

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val name = vm.backgroundStorage.import(uri)
            if (name == null) failed = true
            else { failed = false; vm.update { setBackgroundImage(name) }; vm.backgroundStorage.cleanup(name) }
        }
    }
    val has = s.bgImage != null
    ScreenScaffold(stringResource(R.string.bg_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(20.dp)).background(c.background), contentAlignment = Alignment.Center) {
                if (has) {
                    AsyncImage(
                        model = vm.backgroundStorage.file(s.bgImage!!), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(if (blurOk && blur > 0f) Modifier.blur((blur / 2f).dp) else Modifier),
                    )
                    Box(Modifier.fillMaxSize().background((if (c.isDark) Color.Black else Color.White).copy(alpha = dim)))
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Image, null, tint = c.textSecondary, modifier = Modifier.size(40.dp))
                        Text(stringResource(R.string.bg_none), Modifier.padding(12.dp), color = c.textSecondary, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlossyButton(stringResource(if (has) R.string.bg_change else R.string.bg_choose), { vm.lock.expectReturn(); picker.launch(arrayOf("image/*")) }, Modifier.fillMaxWidth())
            if (has) TextButton({ vm.update { setBackgroundImage(null) }; vm.backgroundStorage.cleanup(null) }, Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.bg_remove))
            }
            if (failed) Text(stringResource(R.string.bg_failed), color = c.accent, fontSize = 13.sp)
        }
        if (has) GlossyCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.bg_dim), color = c.textPrimary, fontWeight = FontWeight.SemiBold)
            Slider(dim, { dim = it }, valueRange = 0f..0.85f, onValueChangeFinished = { vm.update { setBgDim(dim) } })
            Text(stringResource(R.string.bg_blur), color = if (blurOk) c.textPrimary else c.textSecondary, fontWeight = FontWeight.SemiBold)
            Slider(blur, { blur = it }, enabled = blurOk, valueRange = 0f..25f, onValueChangeFinished = { vm.update { setBgBlur(blur) } })
            if (!blurOk) Text(stringResource(R.string.bg_blur_unavailable), color = c.textSecondary, fontSize = 12.sp)
        }
        Text(stringResource(R.string.bg_hint), Modifier.padding(horizontal = 8.dp), color = c.textSecondary, fontSize = 13.sp)
    }
}
