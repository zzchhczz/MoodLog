package com.moodlog.app.ui.extras

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.moodlog.app.R
import com.moodlog.app.data.repo.DiaryRepository
import com.moodlog.app.domain.DayRecord
import com.moodlog.app.ui.components.ScreenScaffoldFixed
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.util.dayLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class GalleryViewModel @Inject constructor(diary: DiaryRepository) : ViewModel() {
    val records: StateFlow<List<DayRecord>> = diary.records.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

private data class Photo(val uri: String, val record: DayRecord)

@Composable
fun GalleryScreen(onBack: () -> Unit, onOpenDay: (Long) -> Unit, vm: GalleryViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val records by vm.records.collectAsStateWithLifecycle()
    val photos = remember(records) { records.flatMap { r -> r.photoUris.map { Photo(it, r) } } } // свежие записи сверху
    var open by remember { mutableStateOf<Photo?>(null) }

    ScreenScaffoldFixed(stringResource(R.string.gallery_title), onBack) {
        if (photos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.gallery_empty), color = c.textSecondary, modifier = Modifier.padding(32.dp))
            }
        } else {
            LazyVerticalGrid(
                GridCells.Fixed(3), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(photos, key = { it.uri + it.record.epochDay }) { p ->
                    AsyncImage(
                        model = p.uri, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).clickable { open = p },
                    )
                }
            }
        }
    }

    open?.let { p ->
        AlertDialog(
            onDismissRequest = { open = null },
            title = { Text(dayLabel(ctx, p.record.epochDay)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(model = p.uri, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).clip(RoundedCornerShape(16.dp)))
                    if (p.record.note.isNotBlank()) Text(p.record.note, maxLines = 4, fontSize = 14.sp)
                }
            },
            confirmButton = { TextButton(onClick = { val d = p.record.epochDay; open = null; onOpenDay(d) }) { Text(stringResource(R.string.gallery_open), fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { open = null }) { Text(stringResource(R.string.common_ok)) } },
        )
    }
}
