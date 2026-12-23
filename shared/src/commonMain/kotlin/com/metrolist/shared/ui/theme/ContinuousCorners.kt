package com.metrolist.shared.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Até onde a curva se estende pelo lado: num canto normal é 1 × raio, nos da Apple é 1,53 ×. */
private const val REACH = 1.52866483f

/**
 * Cantos contínuos, como os do iPhone. Num canto normal a reta passa de repente a círculo e nota-se a quina onde
 * se juntam; aqui a curva começa mais cedo e aperta aos poucos.
 */
class ContinuousCornerShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {
    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ) = ContinuousCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(size.toRect())
        val ltr = layoutDirection == LayoutDirection.Ltr
        return continuousOutline(
            size.toRect(),
            topLeft = if (ltr) topStart else topEnd,
            topRight = if (ltr) topEnd else topStart,
            bottomRight = if (ltr) bottomEnd else bottomStart,
            bottomLeft = if (ltr) bottomStart else bottomEnd,
        )
    }

    override fun equals(other: Any?) =
        other is ContinuousCornerShape && topStart == other.topStart && topEnd == other.topEnd &&
            bottomEnd == other.bottomEnd && bottomStart == other.bottomStart

    override fun hashCode() = ((topStart.hashCode() * 31 + topEnd.hashCode()) * 31 + bottomEnd.hashCode()) * 31 + bottomStart.hashCode()
}

fun continuousCorners(radius: Dp) = CornerSize(radius).let { ContinuousCornerShape(it, it, it, it) }

/** Sem espaço para a curva comprida (pílulas, botões baixos), o canto redondo normal é o certo. */
fun continuousOutline(
    rect: Rect,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
): Outline {
    val largest = maxOf(maxOf(topLeft, topRight), maxOf(bottomRight, bottomLeft))
    if (largest * REACH > minOf(rect.width, rect.height) / 2f) {
        return Outline.Rounded(
            RoundRect(rect, CornerRadius(topLeft), CornerRadius(topRight), CornerRadius(bottomRight), CornerRadius(bottomLeft)),
        )
    }
    return Outline.Generic(
        Path().apply {
            moveTo(rect.left + topLeft * REACH, rect.top)
            corner(rect.right, rect.top, topRight, -1f, 0f, 0f, 1f)
            corner(rect.right, rect.bottom, bottomRight, 0f, -1f, -1f, 0f)
            corner(rect.left, rect.bottom, bottomLeft, 1f, 0f, 0f, -1f)
            corner(rect.left, rect.top, topLeft, 0f, 1f, 1f, 0f)
            close()
        },
    )
}

/** Um canto em ([x], [y]): ([inX], [inY]) aponta para o lado por onde se chega e ([outX], [outY]) para o lado por onde se sai. */
private fun Path.corner(
    x: Float,
    y: Float,
    radius: Float,
    inX: Float,
    inY: Float,
    outX: Float,
    outY: Float,
) {
    fun px(
        along: Float,
        across: Float,
    ) = x + radius * (inX * along + outX * across)

    fun py(
        along: Float,
        across: Float,
    ) = y + radius * (inY * along + outY * across)

    fun curve(
        a1: Float,
        b1: Float,
        a2: Float,
        b2: Float,
        a3: Float,
        b3: Float,
    ) = cubicTo(px(a1, b1), py(a1, b1), px(a2, b2), py(a2, b2), px(a3, b3), py(a3, b3))
    lineTo(px(REACH, 0f), py(REACH, 0f))
    curve(1.08849296f, 0f, 0.86840694f, 0f, 0.63149379f, 0.07491139f)
    curve(0.37282383f, 0.16905956f, 0.16905956f, 0.37282383f, 0.07491139f, 0.63149379f)
    curve(0f, 0.86840694f, 0f, 1.08849296f, 0f, REACH)
}
