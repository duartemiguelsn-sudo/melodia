package com.metrolist.shared.ui.melodia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Barra fina com bola branca, igual à do leitor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MelodiaSlider(
    state: SliderState,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) = Slider(
    state = state,
    onValueChange = onValueChange,
    onValueChangeFinished = onValueChangeFinished,
    enabled = enabled,
    modifier = modifier,
    thumb = { Box(Modifier.size(16.dp).background(Color.White, CircleShape)) },
    track = {
        val range = it.trackRange
        val fraction = ((it.value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
            val y = size.height / 2
            drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
            drawLine(MelodiaColors.Accent, Offset(0f, y), Offset(size.width * fraction, y), size.height, StrokeCap.Round)
        }
    },
)
