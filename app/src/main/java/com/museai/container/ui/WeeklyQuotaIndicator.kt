package com.museai.container.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun remainingWeeklyQuota(usedPercent: Int?): Int? =
    usedPercent?.let { 100 - it.coerceIn(0, 100) }

internal fun isWeeklyQuotaLow(remaining: Int): Boolean = remaining <= 20

/** A visual companion to the existing numeric label, not a separate screen-reader stop. */
@Composable
internal fun WeeklyQuotaIndicator(
    remaining: Int,
    onGradient: Boolean = false,
    expanded: Boolean = false,
    normalColor: Color? = null
) {
    val amber = Color(0xFFF0A43A)
    val blue = normalColor ?: if (onGradient) Color(0xFF94C3FF) else MuseColors.BarBlue
    val track = when {
        onGradient -> Color(0xFF172339).copy(alpha = 0.60f)
        remaining == 0 -> amber.copy(alpha = 0.30f)
        else -> MuseColors.SurfaceMuted
    }
    Box(
        modifier = Modifier
            .then(if (expanded) Modifier else Modifier.widthIn(max = if (onGradient) 118.dp else 92.dp))
            .fillMaxWidth()
            .height(if (expanded) 7.dp else 3.dp)
            .clip(CircleShape)
            .background(track)
    ) {
        if (remaining > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(remaining.coerceIn(0, 100) / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (isWeeklyQuotaLow(remaining)) amber else blue)
            )
        }
    }
}
