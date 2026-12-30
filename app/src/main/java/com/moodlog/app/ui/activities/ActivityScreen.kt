package com.moodlog.app.ui.activities

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.moodlog.app.R
import com.moodlog.app.data.db.ActivityEntity
import com.moodlog.app.ui.components.GlossyButton
import com.moodlog.app.ui.components.GlossyCard
import com.moodlog.app.ui.components.MoodFace
import com.moodlog.app.ui.components.sharedFace
import com.moodlog.app.ui.components.activityIcon
import com.moodlog.app.ui.components.drawGlossyDisc
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.formatDuration

@Composable
fun ActivityScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenNote: (String) -> Unit = {},
    noteResult: String? = null,
    onNoteConsumed: () -> Unit = {},
    vm: ActivityViewModel = hiltViewModel(),
) {
    val ui by vm.uiState.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(noteResult) { noteResult?.let { vm.setNote(it); onNoteConsumed() } }
    val context = LocalContext.current
    val c = MoodTheme.colors
    val moodColor = ui.mood?.let { Color(it.colorArgb) } ?: MoodLogPalette.Accent

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { if (it.isNotEmpty()) vm.addPhotos(it) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startRecording() else Toast.makeText(context, R.string.voice_permission_denied, Toast.LENGTH_SHORT).show()
    }
    val onRecord = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startRecording()
        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) }
            ui.mood?.let { MoodFace(it.level, moodColor, Modifier.size(40.dp).sharedFace("face-${it.id}"), ui.faceStyle) }
            Spacer(Modifier.weight(1f))
            GlossyButton(stringResource(R.string.act_save), { vm.save(onSaved) }, Modifier.width(130.dp), enabled = !ui.saving && ui.mood != null, height = 44.dp, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }
        LazyColumn(Modifier.weight(1f).imePadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Text(stringResource(R.string.act_title), Modifier.fillMaxWidth(), fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
            item {
                GlossyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(4.dp)) {
                    TextField(
                        ui.note, vm::setNote, Modifier.fillMaxWidth(), minLines = 3,
                        placeholder = { Text(stringResource(R.string.note_hint), color = c.textSecondary) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    androidx.compose.material3.TextButton(onClick = { onOpenNote(ui.note) }, Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.note_fullscreen), color = c.accent)
                    }
                }
            }
            item {
                GlossyCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.photo_title), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ui.photos.forEach { uri ->
                            Box(Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))) {
                                AsyncImage(uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                Box(
                                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        .clickable { vm.removePhoto(uri) },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.Close, null, Modifier.size(14.dp), tint = Color.White) }
                            }
                        }
                        Box(
                            Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(c.textSecondary.copy(alpha = 0.18f))
                                .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.AddPhotoAlternate, stringResource(R.string.photo_add), tint = c.textSecondary) }
                    }
                }
            }
            item {
                GlossyCard(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.voice_title), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    VoiceRow(ui, onRecord, vm::stopRecording, vm::togglePlayback, vm::deleteAudio)
                }
            }
        }
    }
}

@Composable
private fun ActivityTile(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val c = MoodTheme.colors
    val scale by animateFloatAsState(if (selected) 1.1f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "tile")
    Column(
        Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(54.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                .then(if (selected) Modifier.drawBehind { drawGlossyDisc(accent, size.minDimension) } else Modifier.background(c.card)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(26.dp), tint = if (selected) Color.White else c.textSecondary) }
        Spacer(Modifier.height(6.dp))
        Text(name, fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 13.sp,
            color = if (selected) c.textPrimary else c.textSecondary)
    }
}

@Composable
private fun VoiceRow(ui: ActivityUiState, onRecord: () -> Unit, onStop: () -> Unit, onPlay: () -> Unit, onDelete: () -> Unit) {
    val c = MoodTheme.colors
    val pulse by rememberInfiniteTransition(label = "rec").animateFloat(0.3f, 1f, infiniteRepeatable(tween(700)), label = "pulse")
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            ui.recording -> {
                Box(Modifier.size(12.dp).alpha(pulse).background(MoodLogPalette.Accent, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.voice_recording, formatDuration(ui.recordSeconds)), Modifier.weight(1f))
                RoundIcon(Icons.Filled.Stop, MoodLogPalette.Accent, onStop)
            }
            ui.audioUri != null -> {
                RoundIcon(if (ui.playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, MoodLogPalette.Accent, onPlay)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.voice_ready), Modifier.weight(1f))
                IconButton(onDelete) { Icon(Icons.Filled.Delete, null, tint = c.textSecondary) }
            }
            else -> {
                RoundIcon(Icons.Filled.Mic, MoodLogPalette.Accent, onRecord)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.voice_tap_record), color = c.textSecondary, modifier = Modifier.clickable(onClick = onRecord))
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).drawBehind { drawGlossyDisc(color, size.minDimension) }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White) }
}
