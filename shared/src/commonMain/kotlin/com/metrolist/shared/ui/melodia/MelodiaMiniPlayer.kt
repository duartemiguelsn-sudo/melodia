/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.melodia_add_liked
import com.metrolist.shared.generated.resources.melodia_remove_liked
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.ui.components.PlayerSheetSurface
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.rememberArtworkSeedColor
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

val MelodiaMiniPlayerHeight = 62.dp

@Composable
fun MelodiaMiniPlayer(
    song: SongItem,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: () -> Float,
    isLiked: Boolean,
    onLike: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    playbackEnabled: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val seed = rememberArtworkSeedColor(song.thumbnail)
    val color by animateColorAsState(coverTint(seed).darker(0.25f), tween(400))
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val next by rememberUpdatedState(onSkipNext)
    val previous by rememberUpdatedState(onSkipPrevious)
    val nextAllowed by rememberUpdatedState(canSkipNext)
    val previousAllowed by rememberUpdatedState(canSkipPrevious)
    PlayerSheetSurface(
        modifier = modifier.fillMaxWidth().height(MelodiaMiniPlayerHeight).padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
        onClick = onExpand,
        cornerRadius = 8.dp,
        elevation = 0.dp,
        color = color,
        border = null,
    ) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                val inset = 8.dp.toPx()
                val thickness = 2.dp.toPx()
                val width = size.width - inset * 2
                val top = size.height - thickness
                val origin =
                    androidx.compose.ui.geometry
                        .Offset(inset, top)
                drawRoundRect(Color.White.copy(alpha = 0.3f), origin, Size(width, thickness), CornerRadius(thickness))
                drawRoundRect(Color.White, origin, Size(width * progress(), thickness), CornerRadius(thickness))
            },
        ) {
            Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(url = song.previewThumbnailUrl, modifier = Modifier.size(40.dp), shape = RoundedCornerShape(4.dp))
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .graphicsLayer {
                            translationX = offset.value
                            alpha = 1f - (abs(offset.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 0.8f)
                        }.pointerInput(Unit) {
                            val threshold = 56.dp.toPx()
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val end = offset.value
                                    val direction =
                                        when {
                                            end < -threshold && nextAllowed -> -1
                                            end > threshold && previousAllowed -> 1
                                            else -> 0
                                        }
                                    scope.launch {
                                        if (direction != 0) {
                                            offset.animateTo(size.width * direction.toFloat(), tween(120))
                                            if (direction < 0) next() else previous()
                                            offset.snapTo(-size.width * direction * 0.5f)
                                        }
                                        offset.animateTo(0f, tween(220))
                                    }
                                },
                                onDragCancel = { scope.launch { offset.animateTo(0f, tween(180)) } },
                            ) { change, amount ->
                                change.consume()
                                scope.launch { offset.snapTo(offset.value + amount) }
                            }
                        },
                ) {
                    Text(
                        song.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artists.displayNames(),
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onLike != null) LikeButton(isLiked, onLike)
                if (isLoading) {
                    Box(Modifier.size(44.dp), Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                    }
                } else {
                    MelodiaIconButton(
                        if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                        stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                        onTogglePlay,
                        iconSize = 32.dp,
                        enabled = playbackEnabled,
                    )
                }
            }
        }
    }
}

/** Círculo com «+» que passa a visto verde quando a música fica nas favoritas. */
@Composable
fun LikeButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 22.dp,
) {
    val pop = remember { Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(isLiked) {
        if (isLiked) {
            pop.snapTo(0.7f)
            pop.animateTo(
                1f,
                androidx.compose.animation.core
                    .spring(dampingRatio = 0.45f, stiffness = 500f),
            )
        }
    }
    val fill by animateColorAsState(if (isLiked) MelodiaColors.Accent else Color.Transparent, tween(150))
    Box(modifier.size(44.dp).pressable(pressedScale = 0.88f, onClick = onClick), Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }.drawBehind {
                    drawCircle(fill)
                    if (!isLiked) {
                        val stroke = 2.dp.toPx()
                        drawCircle(
                            Color.White.copy(alpha = 0.85f),
                            radius = (this.size.minDimension - stroke) / 2,
                            style =
                                androidx.compose.ui.graphics.drawscope
                                    .Stroke(stroke),
                        )
                    }
                },
            Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                if (isLiked) MetrolistIcons.Filled.Check else MetrolistIcons.Filled.Add,
                stringResource(if (isLiked) Res.string.melodia_remove_liked else Res.string.melodia_add_liked),
                tint = if (isLiked) Color.Black else Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.72f),
            )
        }
    }
}
