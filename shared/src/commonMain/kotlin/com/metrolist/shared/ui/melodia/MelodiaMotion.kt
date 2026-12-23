/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.LocalPlaybackController
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Travagem suave, parecida com a dos ecrãs do iPhone: arranca depressa e pousa devagar. */
private val PageEasing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)

/**
 * Passagem entre ecrãs. Abrir entra da direita por cima; voltar faz o caminho contrário, mais depressa.
 * Entre separadores, a página antiga sai logo e a nova aparece num instante, porque se faz muitas vezes.
 */
fun melodiaPageTransition(
    fromDepth: Int,
    toDepth: Int,
    enabled: Boolean,
): ContentTransform =
    when {
        !enabled -> {
            EnterTransition.None togetherWith ExitTransition.None
        }

        toDepth > fromDepth -> {
            slideInHorizontally(tween(340, easing = PageEasing)) { it } togetherWith
                (slideOutHorizontally(tween(340, easing = PageEasing)) { -it / 4 } + fadeOut(tween(340), targetAlpha = 0.4f))
        }

        toDepth < fromDepth -> {
            ContentTransform(
                targetContentEnter =
                    slideInHorizontally(tween(290, easing = PageEasing)) { -it / 4 } + fadeIn(tween(290), initialAlpha = 0.4f),
                initialContentExit = slideOutHorizontally(tween(290, easing = PageEasing)) { it },
                targetContentZIndex = -toDepth - 1f,
            )
        }

        else -> {
            fadeIn(tween(240)) togetherWith fadeOut(snap())
        }
    }

/** Uma linha de lista escurece e encolhe um nada enquanto o dedo está em cima. */
@Composable
fun Modifier.pressFeedback(source: InteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val amount by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 90 else 200))
    return graphicsLayer {
        scaleX = 1f - 0.02f * amount
        scaleY = 1f - 0.02f * amount
        alpha = 1f - 0.4f * amount
    }
}

/** O triângulo e as duas barras trocam-se a crescer do centro, em vez de saltarem. */
@Composable
fun PlayPauseIcon(
    isPlaying: Boolean,
    description: String?,
    tint: Color,
    size: Dp,
) {
    AnimatedContent(
        isPlaying,
        transitionSpec = {
            (scaleIn(tween(160, easing = FastOutSlowInEasing), 0.6f) + fadeIn(tween(120))) togetherWith
                (scaleOut(tween(110), 0.6f) + fadeOut(tween(90)))
        },
        contentAlignment = Alignment.Center,
    ) { playing ->
        Icon(
            if (playing) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
            description.takeIf { playing == isPlaying },
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/** Verdadeiro quando o botão verde é desenhado por cima da lista e o cabeçalho só lhe guarda o lugar. */
val LocalMelodiaPlayDocked = compositionLocalOf { false }

/** Quantos píxeis o cabeçalho da playlist já subiu; a capa encolhe e apaga-se com isso. */
val LocalMelodiaHeaderScroll = compositionLocalOf<(() -> Float)?> { null }

private const val HEADER_KEY = "header"
private val DockedPlaySize = 52.dp

fun LazyListState.melodiaHeaderScroll(): Float =
    layoutInfo.visibleItemsInfo
        .firstOrNull { it.key == HEADER_KEY }
        ?.let { -it.offset.toFloat() }
        ?.coerceAtLeast(0f) ?: 0f

/** A capa afasta-se: encolhe e apaga-se ao rolar, sempre presa ao dedo. */
@Composable
fun Modifier.coverRecede(): Modifier {
    val scroll = LocalMelodiaHeaderScroll.current ?: return this
    return graphicsLayer {
        val progress = (scroll() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        scaleX = 1f - 0.3f * progress
        scaleY = 1f - 0.3f * progress
        translationY = scroll() * 0.15f
        alpha = 1f - progress * progress
    }
}

/** Botão de tocar que sobe com a página e fica preso por baixo da barra de cima, sempre à mão. */
@Composable
fun BoxScope.MelodiaDockedPlay(
    listState: LazyListState,
    playLabel: String,
    isCurrentCollection: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
) {
    val playback = LocalPlaybackController.current
    val playing = isCurrentCollection && isPlaying
    MelodiaPlayButton(
        isPlaying = playing,
        description = if (playing) stringResource(Res.string.pause) else playLabel,
        onClick = { if (isCurrentCollection) playback.togglePlayPause() else onPlay() },
        size = DockedPlaySize,
        background = MelodiaColors.Accent,
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp)
                .graphicsLayer {
                    val info = listState.layoutInfo
                    val header = info.visibleItemsInfo.firstOrNull { it.key == HEADER_KEY }
                    val dock = -4.dp.toPx()
                    val inPage =
                        header?.let { it.offset - info.viewportStartOffset + it.size - (8.dp + DockedPlaySize).toPx() } ?: dock
                    translationY = maxOf(inPage, dock)
                    alpha = if (info.visibleItemsInfo.isEmpty()) 0f else 1f
                }.shadow(10.dp, CircleShape),
    )
}

/** Deslizar uma música para a direita põe-na na fila; a vibração diz quando já se pode largar. */
@Composable
fun MelodiaSwipeRow(
    enabled: Boolean,
    onQueue: () -> Unit,
    onRemove: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box { content() }
        return
    }
    val scope = rememberCoroutineScope()
    val haptics = rememberMetrolistHaptics()
    val offset = remember { Animatable(0f) }
    var armed by remember { mutableStateOf(false) }
    val queue by rememberUpdatedState(onQueue)
    val remove by rememberUpdatedState(onRemove)
    val iconScale by animateFloatAsState(if (armed) 1.15f else 0.8f, spring(dampingRatio = 0.5f, stiffness = 600f))
    Box(
        Modifier.pointerInput(Unit) {
            val threshold = 72.dp.toPx()
            val edge = 32.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                // A beira esquerda é do gesto de voltar atrás.
                if (down.position.x < edge) return@awaitEachGesture
                var raw = 0f
                val start =
                    awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        if (over > 0f || remove != null) {
                            change.consume()
                            raw = over
                        }
                    } ?: return@awaitEachGesture
                val finished =
                    horizontalDrag(start.id) { change ->
                        raw += change.positionChange().x
                        if (remove == null) raw = raw.coerceAtLeast(0f)
                        change.consume()
                        // Depois do ponto de largar, a linha resiste ao dedo.
                        val distance = kotlin.math.abs(raw)
                        val eased = if (distance <= threshold) distance else threshold + (distance - threshold) * 0.25f
                        val ready = distance >= threshold
                        if (ready != armed) {
                            armed = ready
                            haptics.perform(HapticEvent.DRAG_SNAP)
                        }
                        scope.launch { offset.snapTo(if (raw < 0f) -eased else eased) }
                    }
                if (finished && armed) {
                    haptics.perform(HapticEvent.CONFIRM)
                    if (raw > 0f) queue() else remove?.invoke()
                }
                armed = false
                scope.launch { offset.animateTo(0f, tween(260, easing = FastOutSlowInEasing)) }
            }
        },
    ) {
        Box(
            Modifier.matchParentSize().drawBehind {
                val x = offset.value
                if (x > 0f) drawRect(MelodiaColors.Accent, size = Size(x, size.height))
                if (x < 0f) {
                    drawRect(
                        Color(0xFFE91429),
                        topLeft =
                            androidx.compose.ui.geometry
                                .Offset(size.width + x, 0f),
                        size = Size(-x, size.height),
                    )
                }
            },
        ) {
            SwipeIcon(Alignment.CenterStart, { offset.value > 0f }, iconScale, queueIcon = true)
            if (onRemove != null) SwipeIcon(Alignment.CenterEnd, { offset.value < 0f }, iconScale, queueIcon = false)
        }
        Box(
            Modifier.graphicsLayer { translationX = offset.value.roundToInt().toFloat() },
        ) { content() }
    }
}

@Composable
private fun BoxScope.SwipeIcon(
    side: Alignment,
    visible: () -> Boolean,
    scale: Float,
    queueIcon: Boolean,
) {
    Icon(
        if (queueIcon) MetrolistIcons.AutoMirrored.Filled.QueueMusic else MetrolistIcons.Outlined.Delete,
        null,
        tint = if (queueIcon) Color.Black else Color.White,
        modifier =
            Modifier
                .align(side)
                .padding(horizontal = 22.dp)
                .size(26.dp)
                .graphicsLayer {
                    alpha = if (visible()) 1f else 0f
                    scaleX = scale
                    scaleY = scale
                },
    )
}

/** Filtros: ao escolher um, os outros recolhem e aparece um «×» para voltar a todos. */
@Composable
fun <T> MelodiaFilterRow(
    options: List<T>,
    selectedOption: T?,
    onSelectionChange: (T?) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier,
    contentPadding: PaddingValues,
    scrollState: ScrollState,
    allLabel: String?,
    selectionRequired: Boolean,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
) {
    val collapses = allLabel == null && !selectionRequired
    val enter = expandHorizontally(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(200, delayMillis = 60))
    val exit = shrinkHorizontally(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clipToBounds()
            .horizontalScroll(scrollState)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.let { Box(Modifier.padding(end = 8.dp)) { it() } }
        AnimatedVisibility(collapses && selectedOption != null, enter = enter, exit = exit) {
            Box(
                Modifier
                    .padding(end = 8.dp)
                    .size(32.dp)
                    .pressable(pressedScale = 0.88f) { onSelectionChange(null) }
                    .clip(CircleShape)
                    .background(MelodiaColors.Raised),
                Alignment.Center,
            ) {
                Icon(MetrolistIcons.Filled.Close, stringResource(Res.string.clear), tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        allLabel?.let { MelodiaChip(it, selectedOption == null, { onSelectionChange(null) }, Modifier.padding(end = 8.dp)) }
        options.forEach { option ->
            val selected = option == selectedOption
            AnimatedVisibility(!collapses || selectedOption == null || selected, enter = enter, exit = exit) {
                MelodiaChip(
                    label(option),
                    selected,
                    onClick = { onSelectionChange(if (selected && !selectionRequired) null else option) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        trailingContent?.invoke()
    }
}
