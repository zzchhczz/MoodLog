package com.moodlog.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.R
import com.moodlog.app.domain.DockAddMode
import com.moodlog.app.domain.DockSettings
import com.moodlog.app.domain.DockStyle
import com.moodlog.app.ui.navigation.Routes
import com.moodlog.app.ui.theme.Dimens
import com.moodlog.app.ui.theme.MoodLogPalette
import com.moodlog.app.ui.theme.MoodTheme
import kotlin.math.abs

private data class TabDef(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val tabs = listOf(
    TabDef(Routes.ENTRIES, R.string.nav_entries, Icons.AutoMirrored.Filled.List),
    TabDef(Routes.STATS, R.string.nav_stats, Icons.Filled.BarChart),
    TabDef(Routes.CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth),
    TabDef(Routes.MORE, R.string.nav_more, Icons.Filled.MoreHoriz),
)

private sealed interface Slot {
    data class Tab(val tab: TabDef) : Slot
    data object Add : Slot // кнопка «+» внутри панели
    data object Gap : Slot // место под выступающую «+»
}

/**
 * Нижняя панель (док): Записи | Статистика | [+] | Календарь | Больше.
 * Активный пункт подсвечивает одна «пилюля», которая плавно скользит по иконкам и подписям.
 * Вид настраивается через [dock] (стиль, прозрачность, «капсула», высота, подписи, цвет пилюли, кнопка «+»).
 * [preview] = предпросмотр в настройках: без отступа под системную навигацию.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MoodBottomBar(currentRoute: String?, onTab: (String) -> Unit, onAdd: () -> Unit, onAddLong: () -> Unit = {}, dock: DockSettings = DockSettings(), preview: Boolean = false) {
    val c = MoodTheme.colors
    val navInset = if (preview) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barH = dock.heightDp.dp
    val raised = dock.addMode == DockAddMode.RAISED
    val overhang = if (raised) Dimens.AddButtonSize / 2 else 0.dp
    val floating = dock.floating
    val slots = remember(dock.addMode) {
        buildList<Slot> {
            add(Slot.Tab(tabs[0])); add(Slot.Tab(tabs[1]))
            when (dock.addMode) { DockAddMode.RAISED -> add(Slot.Gap); DockAddMode.INLINE -> add(Slot.Add); DockAddMode.HIDDEN -> Unit }
            add(Slot.Tab(tabs[2])); add(Slot.Tab(tabs[3]))
        }
    }
    val containerH = if (floating) barH else barH + navInset
    val total = overhang + containerH + if (floating) 8.dp + navInset else 0.dp
    val shape = if (floating) RoundedCornerShape(30.dp) else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    val fill: Color = when (dock.style) {
        DockStyle.TRANSPARENT -> Color.Transparent
        DockStyle.GLASS -> c.navBackground.copy(alpha = (c.navBackground.alpha * (0.72f + dock.opacity.coerceIn(0f, 1f) * 0.45f)).coerceIn(0f, 1f))
        DockStyle.SOLID -> c.card.copy(alpha = dock.opacity.coerceIn(0.1f, 1f))
    }
    val border = if (dock.style == DockStyle.GLASS) BorderStroke(
        0.8.dp, Brush.linearGradient(listOf(c.cardBorderStrong, c.cardBorder, c.cardBorderSoft)),
    ) else null

    val pillColor = if (dock.pillColor != 0) Color(dock.pillColor) else c.navSelected
    val pillContent = if (dock.pillColor != 0) (if (pillColor.luminance() > 0.55f) Color(0xFF1B1B1B) else Color.White)
    else if (c.isFrosted) c.accent else c.accentSecondary

    Box(Modifier.fillMaxWidth().height(total)) {
        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(horizontal = if (floating) 12.dp else 0.dp)
                .padding(bottom = if (floating) 8.dp + navInset else 0.dp)
                .fillMaxWidth().height(containerH)
                .then(if (dock.style != DockStyle.TRANSPARENT) Modifier.shadow(10.dp, shape) else Modifier)
                .clip(shape).background(fill, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(barH).padding(horizontal = if (floating) 8.dp else 4.dp)) {
                val slotW = maxWidth / slots.size
                val sel = slots.indexOfFirst { it is Slot.Tab && it.tab.route == currentRoute }
                val target = if (sel >= 0) slotW * sel else 0.dp
                // Пилюля скользит пружиной; пока едет — слегка растягивается по направлению движения.
                val x by animateDpAsState(target, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow), label = "pillX")
                val visible by animateFloatAsState(if (sel >= 0) 1f else 0f, label = "pillVisible")
                val stretch = 16.dp * (abs((x - target).value) / slotW.value).coerceAtMost(1f)
                val padX = 4.dp
                Box(
                    Modifier.offset(x = x + padX - stretch / 2, y = 6.dp)
                        .width((slotW - padX * 2 + stretch).coerceAtLeast(0.dp)).height(barH - 12.dp)
                        .alpha(visible).clip(RoundedCornerShape(50)).background(pillColor)
                        .then(
                            if (dock.style != DockStyle.SOLID) Modifier.border(
                                0.8.dp,
                                if (c.isGlass) c.accent.copy(alpha = 0.35f) else c.cardBorder,
                                RoundedCornerShape(50),
                            ) else Modifier,
                        ),
                )
                val iconSize = (if (dock.labels) barH.value * 0.40f else barH.value * 0.50f).coerceIn(20f, 30f).dp
                Row(Modifier.fillMaxSize()) {
                    slots.forEachIndexed { i, slot ->
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            when (slot) {
                                is Slot.Tab -> TabCell(slot.tab, i == sel, pillContent, dock.labels, iconSize) { onTab(slot.tab.route) }
                                Slot.Add -> AddButton(onAdd, onAddLong, Modifier, size = (barH - 14.dp).coerceAtMost(Dimens.AddButtonSize), iconSize = 26.dp)
                                Slot.Gap -> Unit
                            }
                        }
                    }
                }
            }
        }
        if (raised) AddButton(onAdd, onAddLong, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun TabCell(tab: TabDef, selected: Boolean, selectedTint: Color, labels: Boolean, iconSize: Dp, onClick: () -> Unit) {
    val c = MoodTheme.colors
    val tint by animateColorAsState(if (selected) selectedTint else c.textTertiary, label = "tabTint")
    Box(
        Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(tab.icon, if (labels) null else stringResource(tab.label), tint = tint, modifier = Modifier.size(iconSize))
            if (labels) Text(stringResource(tab.label), color = tint, fontSize = 11.sp, maxLines = 1, softWrap = false,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AddButton(onClick: () -> Unit, onLong: () -> Unit, modifier: Modifier, size: Dp = Dimens.AddButtonSize, iconSize: Dp = 34.dp) {
    val c = MoodTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "addScale")
    Box(
        modifier.size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(12.dp, CircleShape, ambientColor = c.accent, spotColor = c.accent)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.accent, c.accentSecondary)))
            .border(0.8.dp, Color.White.copy(alpha = 0.42f), CircleShape)
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLong),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Add, stringResource(R.string.nav_add), tint = c.onAccent, modifier = Modifier.size(iconSize))
    }
}
