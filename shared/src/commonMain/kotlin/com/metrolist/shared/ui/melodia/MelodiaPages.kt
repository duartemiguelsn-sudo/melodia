package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val EdgeWidth = 32.dp
private const val DISMISS_FRACTION = 0.35f
private const val DISMISS_VELOCITY = 800f
private const val OPEN_MILLIS = 340
private const val BACK_MILLIS = 290
private const val TAB_MILLIS = 240
private const val UNDER_SHIFT = 0.25f
private const val UNDER_DIM = 0.6f

/** Travagem suave, parecida com a dos ecrãs do iPhone: arranca depressa e pousa devagar. */
private val PageEasing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)

@Stable
private class PageEntry<T>(
    val key: Any,
    target: T,
    visible: Boolean,
) {
    var target by mutableStateOf(target)
    val visibility = MutableTransitionState(visible)
}

/** Uma ou duas páginas: a de baixo (primeira) e a de cima, que sai para a direita. */
@Stable
private class PagesState<T>(
    first: PageEntry<T>,
) {
    val pages = mutableStateListOf(first)
    var current = first

    /** Quanto a página de cima já saiu: 0 tapa tudo, 1 está fora do ecrã. */
    var away by mutableFloatStateOf(0f)
    var fade by mutableFloatStateOf(1f)
    var swiping = false

    fun settle() {
        pages.removeAll { it !== current }
        away = 0f
        fade = 1f
        swiping = false
    }

    suspend fun move(
        to: Float,
        spec: AnimationSpec<Float>,
        velocity: Float = 0f,
    ) = animate(away, to, velocity, spec) { value, _ -> away = value.coerceIn(0f, 1f) }
}

/**
 * As páginas do telemóvel. Abrir entra da direita por cima; voltar faz o caminho contrário, mais depressa.
 * Entre separadores a nova aparece num instante, porque se faz muitas vezes.
 * Arrastar da margem esquerda move a mesma página com o dedo e mostra por baixo a anterior, no sítio onde estava.
 */
@Composable
fun <T : Any> MelodiaPages(
    target: T,
    previous: T?,
    depth: (T) -> Int,
    contentKey: (T) -> Any,
    animated: Boolean,
    onBack: () -> Unit,
    content: @Composable AnimatedVisibilityScope.(T) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { PagesState(PageEntry(contentKey(target), target, visible = true)) }
    val currentPrevious by rememberUpdatedState(previous)
    val currentOnBack by rememberUpdatedState(onBack)
    var release by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(target) {
        release?.cancel()
        state.swiping = false
        val key = contentKey(target)
        val old = state.current
        val known = state.pages.firstOrNull { it.key == key }
        if (known != null) {
            known.target = target
            state.current = known
        } else {
            val page = PageEntry(key, target, visible = false)
            state.settle()
            state.current = page
            val step = depth(target) - depth(old.target)
            if (step > 0) {
                state.away = 1f
                state.pages.add(page)
            } else if (step < 0) {
                state.pages.add(0, page)
            } else {
                state.fade = 0f
                state.pages.add(page)
                state.pages.remove(old)
            }
        }
        state.pages.forEach { it.visibility.targetState = it === state.current }
        if (animated) {
            // A página nova monta-se primeiro: o movimento só arranca quando ela já está pronta.
            if (known == null) withFrameNanos {}
            if (state.pages.size > 1) {
                val back = state.pages.first() === state.current
                state.move(if (back) 1f else 0f, tween(if (back) BACK_MILLIS else OPEN_MILLIS, easing = PageEasing))
            }
            if (state.fade < 1f) animate(state.fade, 1f, animationSpec = tween(TAB_MILLIS)) { value, _ -> state.fade = value }
        }
        state.settle()
    }

    Box(
        Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
            val velocity = VelocityTracker()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val to = currentPrevious
                if (to == null || state.swiping || state.pages.size > 1 || down.position.x > EdgeWidth.toPx()) return@awaitEachGesture
                val width = size.width.toFloat().coerceAtLeast(1f)
                velocity.resetTracking()
                velocity.addPointerInputChange(down)
                var offset = 0f
                val drag =
                    awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        if (over > 0f) {
                            change.consume()
                            velocity.addPointerInputChange(change)
                            offset = over
                        }
                    } ?: return@awaitEachGesture

                val from = state.current
                val under = PageEntry(contentKey(to), to, visible = true)
                state.swiping = true
                state.away = offset / width
                state.pages.add(0, under)
                val lifted =
                    horizontalDrag(drag.id) { change ->
                        velocity.addPointerInputChange(change)
                        offset = (offset + change.positionChange().x).coerceIn(0f, width)
                        if (state.swiping) state.away = offset / width
                        change.consume()
                    }
                // Se entretanto se foi para outra página por outro caminho, essa manda.
                if (!state.swiping || state.current !== from) return@awaitEachGesture
                val speed = velocity.calculateVelocity().x
                val leave = lifted && speed > -DISMISS_VELOCITY && (offset / width > DISMISS_FRACTION || speed > DISMISS_VELOCITY)
                release =
                    scope.launch {
                        val spec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow, visibilityThreshold = 0.002f)
                        state.move(if (leave) 1f else 0f, spec, speed / width)
                        if (leave) state.current = under
                        state.settle()
                        if (leave) currentOnBack()
                    }
            }
        },
    ) {
        state.pages.forEach { page ->
            key(page.key) {
                AnimatedVisibility(
                    page.visibility,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (state.pages.size > 1) {
                                val under = state.pages.first() === page
                                translationX = size.width * if (under) -UNDER_SHIFT * (1f - state.away) else state.away
                            }
                            alpha = state.fade
                        }.drawWithContent {
                            drawContent()
                            // Um véu escuro em vez de transparência: o mesmo aspeto, mais leve para o telemóvel.
                            if (state.pages.size > 1 && state.pages.first() === page) {
                                drawRect(Color.Black, alpha = UNDER_DIM * (1f - state.away))
                            }
                        },
                    // Quem move as páginas é o `state`; isto só diz a cada uma se está a entrar ou a sair.
                    enter = fadeIn(tween(OPEN_MILLIS), initialAlpha = 0.999f),
                    exit = fadeOut(tween(OPEN_MILLIS * 2), targetAlpha = 0.999f),
                ) { content(page.target) }
            }
        }
    }
}

/** Sombra fina na margem esquerda: separa a página que sai da que fica por baixo. */
fun Modifier.pageEdgeShadow(): Modifier =
    drawBehind {
        val width = 14.dp.toPx()
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)), startX = -width, endX = 0f),
            topLeft = Offset(-width, 0f),
            size = Size(width, size.height),
        )
    }
