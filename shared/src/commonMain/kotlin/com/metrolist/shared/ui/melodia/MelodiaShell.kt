/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.theme.continuousCorners
import com.metrolist.shared.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

data class MelodiaAction(
    val icon: ImageVector,
    val label: String,
    val hint: String? = null,
    val onClick: () -> Unit,
)

private val ShellEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * Moldura da app. O menu lateral entra pela esquerda e empurra a página com ele, por isso percebe-se
 * que ela continua ali. A janela «Criar» sobe da barra de baixo, de onde se carregou.
 */
@Composable
fun MelodiaShell(
    drawerOpen: Boolean,
    onDrawerChange: (Boolean) -> Unit,
    accountName: String,
    accountHint: String?,
    accountImageUrl: String?,
    onAccount: () -> Unit,
    drawerActions: List<MelodiaAction>,
    createOpen: Boolean,
    onCreateChange: (Boolean) -> Unit,
    createActions: List<MelodiaAction>,
    content: @Composable () -> Unit,
) {
    val page = remember { MelodiaBackdrop() }
    BoxWithConstraints(Modifier.fillMaxSize().glassBackdrop(MelodiaBackdrop.App).background(Color.Black)) {
        val reduced = rememberReducedMotion()
        val scope = rememberCoroutineScope()
        val drawerWidth = maxWidth * 0.88f
        val open = remember { Animatable(0f) }
        LaunchedEffect(drawerOpen) {
            open.animateTo(if (drawerOpen) 1f else 0f, if (reduced) snap() else tween(if (drawerOpen) 300 else 240, easing = ShellEasing))
        }
        val drawerShown by remember { derivedStateOf { open.value > 0f } }

        Box(Modifier.fillMaxSize().graphicsLayer { translationX = drawerWidth.toPx() * open.value }) {
            Box(Modifier.fillMaxSize().glassBackdrop(page)) { content() }
            CreateMenu(createOpen, { onCreateChange(false) }, createActions, reduced, page)
        }

        if (drawerShown || drawerOpen) {
            // Arrastar para a esquerda leva o menu com o dedo; soltar decide para que lado acaba.
            val drag =
                Modifier.pointerInput(Unit) {
                    val width = drawerWidth.toPx()

                    fun settle() {
                        if (open.value < 0.7f) {
                            onDrawerChange(false)
                        } else {
                            scope.launch { open.animateTo(1f, tween(180, easing = ShellEasing)) }
                        }
                    }
                    detectHorizontalDragGestures(onDragEnd = ::settle, onDragCancel = ::settle) { change, amount ->
                        change.consume()
                        scope.launch { open.snapTo((open.value + amount / width).coerceIn(0f, 1f)) }
                    }
                }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = drawerWidth.toPx() * open.value
                        alpha = open.value
                    }.background(Color.Black.copy(alpha = 0.6f))
                    .then(drag)
                    .clickable(remember { MutableInteractionSource() }, null, onClickLabel = stringResource(Res.string.close)) {
                        onDrawerChange(false)
                    },
            )
            Column(
                Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = drawerWidth.toPx() * (open.value - 1f) }
                    .background(MelodiaColors.Background)
                    .then(drag)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pressable(pressedScale = 0.98f, onClick = onAccount)
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MelodiaAvatar(accountImageUrl, accountName, onAccount, Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            accountName,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        accountHint?.let {
                            Text(
                                it,
                                color = MelodiaColors.Muted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
                Spacer(Modifier.height(12.dp))
                drawerActions.forEach { action ->
                    PressRow({
                        onDrawerChange(false)
                        action.onClick()
                    }) {
                        Icon(action.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Text(
                            action.label,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Linha inteira que escurece ao toque, em vez de mostrar uma onda. */
@Composable
private fun PressRow(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (pressed) Color.Black.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(source, null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun CreateMenu(
    visible: Boolean,
    onDismiss: () -> Unit,
    actions: List<MelodiaAction>,
    reduced: Boolean,
    page: MelodiaBackdrop,
) {
    val haptics = rememberMetrolistHaptics()
    // A barra de baixo fica de fora: é lá que o «+» se torna «×».
    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = MelodiaBarHeight),
    ) {
        AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        remember { MutableInteractionSource() },
                        null,
                        onClickLabel = stringResource(Res.string.close),
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduced) fadeIn(tween(150)) else slideInVertically(tween(300, easing = ShellEasing)) { it } + fadeIn(tween(120)),
            exit = if (reduced) fadeOut(tween(100)) else slideOutVertically(tween(200)) { it } + fadeOut(tween(180)),
        ) {
            val shape = continuousCorners(28.dp)
            var origin by remember { mutableStateOf(Offset.Zero) }
            Column(
                Modifier
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .onGloballyPositioned { origin = it.positionInRoot() }
                    .clip(shape)
                    .melodiaGlass(page, { shape }, { origin }, MelodiaColors.Raised)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                actions.forEach { action ->
                    PressRow({
                        haptics.perform(HapticEvent.PRESS)
                        onDismiss()
                        action.onClick()
                    }) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), Alignment.Center) {
                            Icon(action.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(action.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            action.hint?.let { Text(it, color = MelodiaColors.Muted, fontSize = 13.sp, lineHeight = 17.sp) }
                        }
                    }
                }
            }
        }
    }
}
