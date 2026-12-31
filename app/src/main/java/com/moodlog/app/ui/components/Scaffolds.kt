package com.moodlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.moodlog.app.R
import com.moodlog.app.ui.theme.MoodTheme
import kotlin.math.roundToInt

/** Экран второго уровня: заголовок, «назад», прокручиваемое содержимое. */
@Composable
fun ScreenScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MoodTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SubHeaderButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), onBack)
            Text(
                title,
                Modifier.weight(1f).padding(horizontal = 8.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary,
                maxLines = 1,
            )
            trailing()
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content(); Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SubHeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = MoodTheme.colors
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(0.8.dp, c.cardBorder, CircleShape)
            .pressClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = c.textPrimary, modifier = Modifier.size(19.dp))
    }
}

/** Как [ScreenScaffold], но содержимое НЕ прокручивается само (для экранов со своими списками/сетками). */
@Composable
fun ScreenScaffoldFixed(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SubHeaderButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), onBack)
            Text(
                title,
                Modifier.weight(1f).padding(horizontal = 8.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MoodTheme.colors.textPrimary,
                maxLines = 1,
            )
            trailing()
        }
        Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(), content = content)
    }
}

@Composable
fun IconCircle(icon: ImageVector, color: Color, size: Dp = 40.dp) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp)
    Box(
        Modifier.size(size).clip(shape).background(color.copy(alpha = 0.15f)).border(0.75.dp, color.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.50f))
    }
}

/** Строка списка с цветной круглой иконкой. */
@Composable
fun SettingRow(
    icon: ImageVector, color: Color, title: String, subtitle: String? = null,
    onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null,
) {
    val c = MoodTheme.colors
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(icon, color)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = c.textSecondary, fontSize = 12.sp)
        }
        trailing?.invoke() ?: if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.textTertiary) else Unit
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = MoodTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) c.textPrimary else c.textSecondary, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = c.textSecondary, fontSize = 13.sp)
        }
        Switch(
            checked, onChange, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.accent,
                checkedThumbColor = if (c.isFrosted) Color.White else c.onAccent,
                uncheckedTrackColor = if (c.isLight) c.textPrimary.copy(alpha = 0.14f) else c.surfaceHigh,
                uncheckedBorderColor = c.cardBorder,
                uncheckedThumbColor = if (c.isLight) Color.White else Color(0xFFD4D4D8),
            ),
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
        color = MoodTheme.colors.textTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.5.sp,
    )
}

@Composable
fun TextInputDialog(
    title: String, initial: String = "", label: String? = null, singleLine: Boolean = true,
    onDismiss: () -> Unit, onOk: (String) -> Unit,
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(v, { v = it }, singleLine = singleLine, label = label?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { if (v.isNotBlank()) onOk(v) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
fun ConfirmDialog(text: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onOk(); onDismiss() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/**
 * Список с перетаскиванием (долгое нажатие на ручку). Строки фиксированной высоты [rowHeight].
 * [row] получает элемент и Modifier для ручки перетаскивания.
 */
@Composable
fun <T> ReorderableList(
    items: List<T>, itemKey: (T) -> Any, rowHeight: Dp, onMove: (from: Int, to: Int) -> Unit,
    row: @Composable (item: T, handle: Modifier) -> Unit,
) {
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val h = with(LocalDensity.current) { rowHeight.toPx() }
    val target = if (dragIndex < 0) -1 else (dragIndex + (dragOffset / h).roundToInt()).coerceIn(0, items.lastIndex)
    val curTarget by rememberUpdatedState(target)
    val curMove by rememberUpdatedState(onMove)
    Column {
        items.forEachIndexed { i, item ->
            key(itemKey(item)) {
                val shift = when {
                    dragIndex < 0 -> 0f
                    i == dragIndex -> dragOffset
                    dragIndex < target && i in (dragIndex + 1)..target -> -h
                    dragIndex > target && i in target until dragIndex -> h
                    else -> 0f
                }
                Box(Modifier.fillMaxWidth().height(rowHeight).zIndex(if (i == dragIndex) 1f else 0f).graphicsLayer { translationY = shift }) {
                    row(
                        item,
                        Modifier.pointerInput(i) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragIndex = i; dragOffset = 0f },
                                onDrag = { change, d -> change.consume(); dragOffset += d.y },
                                onDragEnd = { val t = curTarget; val f = dragIndex; dragIndex = -1; dragOffset = 0f; if (t >= 0 && t != f) curMove(f, t) },
                                onDragCancel = { dragIndex = -1; dragOffset = 0f },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun DragHandleIcon(modifier: Modifier) {
    Icon(Icons.Filled.DragHandle, null, modifier.padding(8.dp), tint = MoodTheme.colors.textSecondary)
}
