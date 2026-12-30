package com.moodlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moodlog.app.R

private val Swatches = listOf(
    0xFF85C48A, 0xFF4CAF50, 0xFFCDDC39, 0xFFF5BC1C, 0xFFFFC107, 0xFFFF9E80, 0xFFFF7043, 0xFFFF5A5F,
    0xFFE53935, 0xFFE91E63, 0xFFBA68C8, 0xFF9575CD, 0xFF7986CB, 0xFF4FC3F7, 0xFF4DD0E1, 0xFF6C7B84,
).map { Color(it) }

/** Выбор цвета: готовые образцы + свои RGB-ползунки. */
@Composable
fun ColorPickerDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var color by remember { mutableStateOf(Color(initial)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.color_pick_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().height(40.dp).clip(CircleShape).background(color))
                Swatches.chunked(8).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { s ->
                            Box(Modifier.size(28.dp).clip(CircleShape).background(s)
                                .border(if (s == color) 2.dp else 0.dp, Color.White, CircleShape).clickable { color = s })
                        }
                    }
                }
                listOf(Triple("R", color.red, { v: Float -> color = color.copy(red = v) }),
                    Triple("G", color.green, { v: Float -> color = color.copy(green = v) }),
                    Triple("B", color.blue, { v: Float -> color = color.copy(blue = v) })).forEach { (n, v, set) ->
                    Row(verticalAlignment = Alignment.CenterVertically) { Text(n, Modifier.width(18.dp)); Slider(v, set, Modifier.weight(1f)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(color.copy(alpha = 1f).toArgbInt()); onDismiss() }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

private fun Color.toArgbInt(): Int = this.toArgb()
