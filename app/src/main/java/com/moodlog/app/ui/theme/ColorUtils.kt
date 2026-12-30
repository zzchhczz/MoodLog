package com.moodlog.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

fun Color.lighten(f: Float): Color = lerp(this, Color.White, f)
fun Color.darken(f: Float): Color = lerp(this, Color.Black, f)
