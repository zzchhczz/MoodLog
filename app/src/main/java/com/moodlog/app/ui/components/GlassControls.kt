package com.moodlog.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moodlog.app.ui.theme.MoodTheme
import com.moodlog.app.ui.theme.StyleMode
import kotlin.math.roundToInt

/** Small uppercase pill badge, like "LOCAL · FREE · GPLv3" in GlassAlarm. */
@Composable
fun GlassBadge(text: String, modifier: Modifier = Modifier) {
    val c = MoodTheme.colors
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(c.surface)
            .border(0.8.dp, c.cardBorder, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = c.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** iOS-style segmented toggle with a sliding glass thumb. */
@Composable
fun <T> GlassSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MoodTheme.colors
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 480f),
        label = "segmentedIndex",
    )
    val shape = RoundedCornerShape(50)
    val thumbBrush = when {
        c.isFrosted -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5FD)))
        c.isGlass -> Brush.horizontalGradient(listOf(c.accent, c.accentSecondary))
        else -> Brush.horizontalGradient(listOf(Color.White, Color(0xFFEDEDF2)))
    }
    val thumbText = when {
        c.isFrosted -> Color(0xFF0F1320)
        c.isGlass -> c.onAccent
        else -> Color(0xFF101014)
    }
    val trackColor = when {
        c.isGlass -> c.surface
        else -> if (c.isLight) c.textPrimary.copy(alpha = 0.08f) else Color(0xFF16161B)
    }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(trackColor)
            .border(0.8.dp, c.cardBorder, shape)
            .padding(3.dp),
    ) {
        if (options.isNotEmpty()) {
            val itemWidth = maxWidth / options.size
            val itemWidthPx = with(LocalDensity.current) { itemWidth.toPx() }
            Box(
                Modifier
                    .offset { IntOffset((animatedIndex * itemWidthPx).roundToInt(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 1.dp)
                    .clip(shape)
                    .background(thumbBrush)
                    .border(
                        0.7.dp,
                        when {
                            c.isFrosted -> Color.White.copy(alpha = 0.95f)
                            c.isGlass -> Color.White.copy(alpha = 0.35f)
                            else -> Color.Transparent
                        },
                        shape,
                    ),
            )
            Row(Modifier.fillMaxSize()) {
                options.forEachIndexed { index, (value, label) ->
                    val active = index == selectedIndex
                    val textColor by animateColorAsState(
                        if (active) thumbText else c.textSecondary,
                        tween(180),
                        label = "segmentedText",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(shape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(value) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Square-ish preview tile used for the three appearance styles. */
@Composable
fun StyleTile(
    title: String,
    style: StyleMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MoodTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.55f, stiffness = 620f),
        label = "styleTilePress",
    )
    val tileScale by animateFloatAsState(
        if (selected) 1f else 0.975f,
        spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "styleTileScale",
    )
    val borderColor by animateColorAsState(
        if (selected) c.accent else c.cardBorder,
        tween(220),
        label = "styleTileBorder",
    )
    Column(
        modifier
            .graphicsLayer {
                scaleX = tileScale * press
                scaleY = tileScale * press
            }
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) c.accent.copy(alpha = 0.10f) else c.surface)
            .border(if (selected) 1.4.dp else 0.8.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) { StylePreview(style, Modifier.fillMaxSize()) }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) c.textPrimary else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (selected) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Check, null, tint = c.accent, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
    }
}

@Composable
fun StylePreview(style: StyleMode, modifier: Modifier = Modifier) {
    when (style) {
        StyleMode.MINIMAL -> MinimalPreview(modifier)
        StyleMode.LIQUID_GLASS -> LiquidPreview(modifier)
        StyleMode.FROSTED_GLASS -> FrostPreview(modifier)
    }
}

@Composable
private fun MinimalPreview(modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(Color(0xFF0A0A0F))
            .padding(9.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "07:00",
                    color = Color(0xFFF5F5F7),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.sp,
                )
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFF3B5C)))
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth(0.72f).height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f)))
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth(0.5f).height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f)))
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(4) { i ->
                    Box(
                        Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (i == 0) Color(0xFFFF3B5C) else Color.White.copy(alpha = 0.10f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidPreview(modifier: Modifier = Modifier) {
    Box(
        modifier.background(Brush.linearGradient(listOf(Color(0xFF0A1028), Color(0xFF1B2454), Color(0xFF3A2A6A)))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * 0.82f, size.height * 0.18f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x995FD8FF), Color.Transparent), center = c1, radius = size.width * 0.55f),
                radius = size.width * 0.55f, center = c1,
            )
            val c2 = Offset(size.width * 0.15f, size.height * 0.9f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x88A78BFA), Color.Transparent), center = c2, radius = size.width * 0.5f),
                radius = size.width * 0.5f, center = c2,
            )
        }
        Column(
            Modifier.fillMaxSize().padding(9.dp).clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.8.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                .padding(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("07:00", color = Color.White, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF7DD3FC).copy(alpha = 0.75f)))
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { i ->
                    Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f + 0.08f * i)))
                }
            }
        }
    }
}

@Composable
private fun FrostPreview(modifier: Modifier = Modifier) {
    Box(
        modifier.background(Brush.linearGradient(listOf(Color(0xFFF6F8FE), Color(0xFFD7E2F5)))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * 0.85f, size.height * 0.1f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x99BFD3FF), Color.Transparent), center = c1, radius = size.width * 0.55f),
                radius = size.width * 0.55f, center = c1,
            )
            val c2 = Offset(size.width * 0.1f, size.height * 0.95f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x88D9C6FF), Color.Transparent), center = c2, radius = size.width * 0.5f),
                radius = size.width * 0.5f, center = c2,
            )
        }
        Column(
            Modifier.fillMaxSize().padding(9.dp).clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.62f))
                .border(0.8.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(13.dp))
                .padding(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("07:00", color = Color(0xFF0F1320), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFF3B82F6).copy(alpha = 0.85f)))
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { i ->
                    Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(Color(0xFF0F1320).copy(alpha = 0.07f + 0.04f * i)))
                }
            }
        }
    }
}
