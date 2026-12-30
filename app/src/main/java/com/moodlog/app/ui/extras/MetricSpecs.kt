package com.moodlog.app.ui.extras

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.moodlog.app.R
import com.moodlog.app.domain.MetricKind
import java.util.Locale

/** Описание числового трекера для UI. [chips] = выбор 1..5 кнопками вместо шага. */
data class MetricSpec(
    val kind: String, val labelRes: Int, val unitRes: Int, val min: Double, val max: Double, val step: Double,
    val default: Double, val decimals: Int, val icon: ImageVector, val color: Color, val chips: Boolean = false,
)

object MetricSpecs {
    val all = listOf(
        MetricSpec(MetricKind.SLEEP, R.string.metric_sleep, R.string.unit_hours, 0.0, 24.0, 0.5, 7.5, 1, Icons.Filled.Bedtime, Color(0xFF7E57C2)),
        MetricSpec(MetricKind.WATER, R.string.metric_water, R.string.unit_glasses, 0.0, 30.0, 1.0, 6.0, 0, Icons.Filled.WaterDrop, Color(0xFF29B6F6)),
        MetricSpec(MetricKind.STEPS, R.string.metric_steps, R.string.unit_steps, 0.0, 100000.0, 500.0, 5000.0, 0, Icons.Filled.DirectionsWalk, Color(0xFF66BB6A)),
        MetricSpec(MetricKind.WEIGHT, R.string.metric_weight, R.string.unit_kg, 20.0, 400.0, 0.1, 70.0, 1, Icons.Filled.MonitorWeight, Color(0xFFFFA726)),
        MetricSpec(MetricKind.ENERGY, R.string.metric_energy, R.string.unit_scale, 1.0, 5.0, 1.0, 3.0, 0, Icons.Filled.Bolt, Color(0xFFFFCA28), chips = true),
        MetricSpec(MetricKind.ANXIETY, R.string.metric_anxiety, R.string.unit_scale, 1.0, 5.0, 1.0, 3.0, 0, Icons.Filled.Psychology, Color(0xFFEF5350), chips = true),
    )
    fun byKind(k: String) = all.firstOrNull { it.kind == k }
    fun format(spec: MetricSpec, v: Double): String =
        if (spec.decimals == 0) String.format(Locale.getDefault(), "%d", Math.round(v)) else String.format(Locale.getDefault(), "%.${spec.decimals}f", v)
}
