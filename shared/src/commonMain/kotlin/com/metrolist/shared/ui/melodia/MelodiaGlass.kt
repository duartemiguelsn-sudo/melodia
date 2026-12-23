package com.metrolist.shared.ui.melodia

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * O que está por trás de uma folha de vidro: uma fotografia pequena e já desfocada, tirada uma só vez quando a folha
 * abre. Desfocar o ecrã inteiro em cada imagem da animação fazia os menus andar aos saltos no iPhone.
 */
class MelodiaBackdrop {
    internal var photo by mutableStateOf<ImageBitmap?>(null)
    internal var requests by mutableIntStateOf(0)
    internal var users = 0

    companion object {
        /** A app inteira, para as folhas que abrem por cima de tudo. */
        val App = MelodiaBackdrop()
    }
}

private const val PHOTO_SCALE = 8

@Composable
fun Modifier.glassBackdrop(backdrop: MelodiaBackdrop): Modifier {
    val blurred = rememberGraphicsLayer()
    val flat = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val vivid = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.5f) }) }
    val taken = remember { intArrayOf(backdrop.requests) }
    return drawWithContent {
        drawContent()
        val request = backdrop.requests
        if (request == taken[0]) return@drawWithContent
        taken[0] = request
        val small =
            IntSize((size.width / PHOTO_SCALE).roundToInt().coerceAtLeast(1), (size.height / PHOTO_SCALE).roundToInt().coerceAtLeast(1))
        val radius = 24.dp.toPx() / PHOTO_SCALE
        blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        blurred.colorFilter = vivid
        blurred.record(size = small) {
            scale(1f / PHOTO_SCALE, Offset.Zero) { this@drawWithContent.drawContent() }
        }
        flat.record(size = small) { drawLayer(blurred) }
        scope.launch {
            val photo = flat.toImageBitmap()
            if (backdrop.users > 0) backdrop.photo = photo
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
        backdrop.requests++
        onDispose { if (--backdrop.users == 0) backdrop.photo = null }
    }
    return drawWithContent {
        val amount = solid().coerceIn(0f, 1f)
        val photo = backdrop.photo
        if (photo != null && amount < 1f) {
            val at = origin()
            translate(-at.x, -at.y) {
                drawImage(
                    photo,
                    dstSize = IntSize(photo.width * PHOTO_SCALE, photo.height * PHOTO_SCALE),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
        drawRect(color.copy(alpha = if (photo == null) 1f else 0.72f + 0.28f * amount))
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
    }.graphicsLayer() // O conteúdo fica gravado: mexer a folha não o volta a desenhar.
}
