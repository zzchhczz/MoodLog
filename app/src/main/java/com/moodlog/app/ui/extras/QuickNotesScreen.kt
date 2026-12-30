package com.moodlog.app.ui.extras

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moodlog.app.R
import com.moodlog.app.data.db.QuickNoteEntity
import com.moodlog.app.data.repo.ExtrasRepository
import com.moodlog.app.ui.components.*
import com.moodlog.app.ui.theme.MoodTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class QuickNotesViewModel @Inject constructor(private val repo: ExtrasRepository) : ViewModel() {
    val notes: StateFlow<List<QuickNoteEntity>> = repo.quickNotes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun add(t: String) { viewModelScope.launch { repo.addQuickNote(t) } }
    fun delete(id: Long) { viewModelScope.launch { repo.deleteQuickNote(id) } }
}

@Composable
fun QuickNotesScreen(onBack: () -> Unit, vm: QuickNotesViewModel = hiltViewModel()) {
    val c = MoodTheme.colors
    val notes by vm.notes.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    var del by remember { mutableStateOf<QuickNoteEntity?>(null) }
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    ScreenScaffold(stringResource(R.string.qn_title), onBack) {
        GlossyCard(Modifier.fillMaxWidth()) {
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().focusRequester(focus), placeholder = { Text(stringResource(R.string.qn_hint)) }, minLines = 2)
            LaunchedEffect(Unit) { focus.requestFocus() }
            TextButton(onClick = { vm.add(text); text = "" }, enabled = text.isNotBlank(), modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.qn_add), color = c.accent) }
        }
        if (notes.isEmpty()) Text(stringResource(R.string.qn_empty), color = c.textSecondary, modifier = Modifier.padding(8.dp))
        notes.forEach { n ->
            GlossyCard(Modifier.fillMaxWidth(), onClick = { del = n }) {
                Text(n.text, color = c.textPrimary, fontSize = 15.sp)
                Text(df.format(Date(n.createdAt)), color = c.textSecondary, fontSize = 12.sp)
            }
        }
    }
    del?.let { n -> ConfirmDialog(n.text.take(60), { del = null }) { vm.delete(n.id) } }
}
