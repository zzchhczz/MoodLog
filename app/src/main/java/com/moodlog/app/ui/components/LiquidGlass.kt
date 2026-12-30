package com.moodlog.app.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.min

/** Слой с «задником» приложения (фон темы + фото). Кладётся в MainActivity; стеклянные элементы преломляют именно его. */
val LocalBackdrop = compositionLocalOf<GraphicsLayer?> { null }

/** Записывает содержимое в [layer] и рисует его (для контейнера с фоном). */
fun ContentDrawScope.recordInto(layer: GraphicsLayer) {
    val s = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
    layer.record(this, layoutDirection, s) { this@recordInto.drawContent() }
    drawLayer(layer)
}

@RequiresApi(33)
private object GlassShader {
    // AGSL: настоящее преломление по скруглённому прямоугольнику (SDF): у кромки фон сжимается и «втягивается»,
    // хроматическая аберрация по краю, световой блик с верхне-левой стороны, лёгкая белая вуаль.
    private const val SRC = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float strength;
float sdRR(float2 p, float2 hs, float r) {
    float2 q = abs(p) - hs + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}
float2 cl(float2 q) { return clamp(q, float2(0.5), size - float2(0.5)); }
half4 main(float2 fc) {
    float2 hs = size * 0.5;
    float2 p = fc - hs;
    float r = min(radius, min(hs.x, hs.y));
    float d = sdRR(p, hs, r);
    float2 e = float2(1.0, 0.0);
    float2 g = float2(sdRR(p + e.xy, hs, r) - sdRR(p - e.xy, hs, r), sdRR(p + e.yx, hs, r) - sdRR(p - e.yx, hs, r));
    float2 n = g / max(length(g), 0.0001);
    float bevel = min(min(hs.x, hs.y), 34.0);
    float depth = clamp(-d / bevel, 0.0, 1.0);
    float rim = pow(1.0 - depth, 2.0);
    float disp = rim * bevel * 1.25 * strength;
    float2 sp = hs + (fc - hs) * (1.0 - 0.05 * strength) - n * disp;
    float2 ca = n * disp * 0.12;
    half3 col = half3(content.eval(cl(sp - ca)).r, content.eval(cl(sp)).g, content.eval(cl(sp + ca)).b);
    float hl = max(dot(n, float2(-0.7071, -0.7071)), 0.0) * rim * 0.45;
    float hl2 = max(dot(n, float2(0.7071, 0.7071)), 0.0) * rim * 0.18;
    col = mix(col, half3(1.0), 0.07);
    col += half3(hl + hl2);
    return half4(col, 1.0);
}
"""
    fun create(): RuntimeShader = RuntimeShader(SRC)
    fun effect(s: RuntimeShader, w: Float, h: Float, r: Float, strength: Float): androidx.compose.ui.graphics.RenderEffect {
        s.setFloatUniform("size", w, h)
        s.setFloatUniform("radius", r)
        s.setFloatUniform("strength", strength)
        return android.graphics.RenderEffect.createRuntimeShaderEffect(s, "content").asComposeRenderEffect()
    }
}

/**
 * Настоящее «жидкое стекло» (Android 13+): внутри фигуры рисуется преломлённый фон ([LocalBackdrop]), прогнанный через AGSL-шейдер.
 * На Android < 13 или без задника ничего не делает (остаётся обычная полупрозрачная заливка).
 */
@Composable
fun Modifier.liquidGlass(cornerRadius: Dp, strength: Float = 1f): Modifier {
    val backdrop = LocalBackdrop.current
    if (backdrop == null || Build.VERSION.SDK_INT < 33) return this
    val layer = rememberGraphicsLayer()
    val shader = remember { GlassShader.create() }
    var pos by remember { mutableStateOf(Offset.Zero) }
    val rpx = with(LocalDensity.current) { cornerRadius.toPx() }
    val last = remember { floatArrayOf(-1f, -1f) }
    return this
        .onGloballyPositioned { pos = it.positionInRoot() }
        .drawWithContent {
            val w = size.width; val h = size.height
            if (w > 1f && h > 1f) {
                layer.record(this, layoutDirection, IntSize(w.toInt(), h.toInt())) { translate(-pos.x, -pos.y) { drawLayer(backdrop) } }
                if (last[0] != w || last[1] != h) {
                    layer.renderEffect = GlassShader.effect(shader, w, h, rpx, strength)
                    last[0] = w; last[1] = h
                }
                val path = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, min(rpx, min(w, h) / 2f), min(rpx, min(w, h) / 2f))) }
                clipPath(path) { drawLayer(layer) }
            }
            drawContent()
        }
}
