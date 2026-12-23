package com.metrolist.shared.ui.melodia

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** O que está por trás de uma folha de vidro. Só se grava enquanto houver vidro no ecrã. */
class MelodiaBackdrop {
    internal var layer: GraphicsLayer? = null
    internal var users by mutableIntStateOf(0)

    companion object {
        /** A app inteira, para as folhas que abrem por cima de tudo. */
        val App = MelodiaBackdrop()
    }
}

@Composable
fun Modifier.glassBackdrop(backdrop: MelodiaBackdrop): Modifier {
    val layer = rememberGraphicsLayer()
    DisposableEffect(backdrop, layer) {
        backdrop.layer = layer
        onDispose { if (backdrop.layer === layer) backdrop.layer = null }
    }
    return drawWithContent {
        if (backdrop.users > 0) {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        } else {
            drawContent()
        }
    }
}

/**
 * Vidro como o dos menus do iPhone: o fundo desfocado e mais vivo, escurecido para o texto se ler, com um fio de luz
 * na borda. [solid] vai de 0 (vidro) a 1 (cor cheia, quando a folha ocupa o ecrã todo).
 */
@Composable
fun Modifier.melodiaGlass(
    backdrop: MelodiaBackdrop,
    shape: () -> Shape,
    origin: () -> Offset,
    color: Color = MelodiaColors.Card,
    solid: () -> Float = { 0f },
): Modifier {
    DisposableEffect(backdrop) {
        backdrop.users++
        onDispose { backdrop.users-- }
    }
    val blurred = rememberGraphicsLayer()
    val vivid = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.5f) }) }
    return drawWithContent {
        val amount = solid().coerceIn(0f, 1f)
        val source = backdrop.layer
        if (source != null && !source.isReleased && amount < 1f) {
            val at = origin()
            val radius = 24.dp.toPx()
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.colorFilter = vivid
            blurred.record(IntSize(size.width.roundToInt(), size.height.roundToInt())) {
                translate(-at.x, -at.y) { drawLayer(source) }
            }
            drawLayer(blurred)
        }
        drawRect(color.copy(alpha = if (source == null) 1f else 0.72f + 0.28f * amount))
        drawContent()
        val light = 1f - amount
        if (light > 0f) {
            drawOutline(
                shape().createOutline(size, layoutDirection, this),
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.34f * light),
                    0.35f to Color.White.copy(alpha = 0.10f * light),
                    1f to Color.White.copy(alpha = 0.18f * light),
                    start = Offset.Zero,
                    end = Offset(Size(size.width, size.height).width, size.height),
                ),
                // Metade do traço fica fora do recorte.
                style = Stroke(1.5.dp.toPx()),
            )
        }
    }
}
