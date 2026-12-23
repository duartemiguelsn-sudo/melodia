/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.melodia_lyrics_preview
import com.metrolist.shared.generated.resources.melodia_repeat
import com.metrolist.shared.generated.resources.melodia_show_lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.ui.player.LyricsViewWithPosition
import com.metrolist.shared.ui.player.QueueScreen
import com.metrolist.shared.ui.theme.continuousCorners
import com.metrolist.shared.ui.theme.rememberArtworkSeedColor
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class PlayerPanel { LYRICS, QUEUE }

/** Leitor em ecrã inteiro. [visible] evita trabalho enquanto só se vê o mini-leitor. */
@Composable
fun MelodiaPlayer(
    viewModel: PlayerViewModel,
    visible: Boolean,
    onClose: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToListenTogether: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isPlaybackLoading.collectAsState()
    val song = ui.currentSong ?: return
    val platform = LocalPlayerPlatform.current
    var panel by remember { mutableStateOf<PlayerPanel?>(null) }
    var lastPanel by remember { mutableStateOf(PlayerPanel.LYRICS) }
    var showMenu by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    val seed = rememberArtworkSeedColor(song.thumbnail)
    val tint by animateColorAsState(coverTint(seed), tween(500))
    val lyricsColor by animateColorAsState(lyricsTint(seed), tween(500))

    val scroll = rememberScrollState()
    val artist = rememberPlayerArtist(song.artists.firstNotNullOfOrNull { it.id }, visible)

    LaunchedEffect(visible) { if (!visible) panel = null }
    LaunchedEffect(song.id, visible) { if (visible) viewModel.loadLyrics(song) }

    Box(
        modifier
            .fillMaxSize()
            .background(MelodiaColors.Background)
            .drawBehind {
                // A cor enche a primeira página e sobe com ela: só por baixo, nos cartões, é que passa a preto.
                val top = -scroll.value.toFloat()
                drawRect(
                    Brush.verticalGradient(
                        0f to tint,
                        0.7f to tint.darker(0.35f),
                        1f to MelodiaColors.Background,
                        startY = top,
                        endY = top + size.height * 1.15f,
                    ),
                )
            },
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            // Os botões ficam acima do traço do iPhone, mas os cartões passam por trás dele até ao fundo.
            val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()
            val pageHeight = maxHeight - bottomInset / 2
            LaunchedEffect(visible) { if (!visible) scroll.scrollTo(0) }
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                // A primeira página deixa espreitar o cartão da letra, para se perceber que há mais em baixo.
                Column(Modifier.fillMaxWidth().height(pageHeight - 28.dp)) {
                    TopRow(ui.queueTitle, song.album, onClose, onMenu = { showMenu = true })
                    Artwork(ui, viewModel, Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                song.title,
                                color = Color.White,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier =
                                    Modifier
                                        .pressableText(
                                            song.albumId?.let {
                                                { onNavigateToAlbum(it) }
                                            },
                                        ).basicMarquee(initialDelayMillis = 2_500, repeatDelayMillis = 2_500),
                            )
                            Text(
                                song.artists.displayNames(),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier.pressableText(
                                        song.artists.firstNotNullOfOrNull { it.id }?.let { { onNavigateToArtist(it) } },
                                    ),
                            )
                        }
                        LikeButton(ui.isLiked || song.isLiked, viewModel::toggleLike, size = 26.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    SeekBar(viewModel, ui.duration, song.id, Modifier.padding(horizontal = 24.dp))
                    Controls(ui, isLoading, viewModel)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        MelodiaIconButton(
                            MetrolistIcons.Outlined.Lyrics,
                            stringResource(Res.string.lyrics),
                            onClick = {
                                lastPanel = PlayerPanel.LYRICS
                                panel = PlayerPanel.LYRICS
                            },
                            iconSize = 22.dp,
                        )
                        Spacer(Modifier.weight(1f))
                        MelodiaIconButton(
                            MetrolistIcons.Outlined.Share,
                            stringResource(Res.string.share),
                            viewModel::shareSong,
                            iconSize = 22.dp,
                        )
                        MelodiaIconButton(
                            MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                            stringResource(Res.string.queue),
                            onClick = {
                                lastPanel = PlayerPanel.QUEUE
                                panel = PlayerPanel.QUEUE
                            },
                            iconSize = 24.dp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (ui.lyrics.isNotEmpty()) {
                    LyricsCard(ui, viewModel, lyricsColor) {
                        lastPanel = PlayerPanel.LYRICS
                        panel = PlayerPanel.LYRICS
                    }
                    Spacer(Modifier.height(16.dp))
                }
                artist?.let {
                    PlayerArtistCard(it) { onNavigateToArtist(it.id) }
                    Spacer(Modifier.height(16.dp))
                }
                if (ui.lyricsSongwriters.isNotEmpty()) {
                    PlayerCreditsCard(song.artists.displayNames(), ui.lyricsSongwriters)
                    Spacer(Modifier.height(16.dp))
                }
                Spacer(Modifier.height(16.dp + bottomInset))
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val limit = with(LocalDensity.current) { (maxHeight - 260.dp).roundToPx() }
            val docked by remember(limit) { derivedStateOf { scroll.value > limit } }
            AnimatedVisibility(docked, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                DockedPlayerBar(ui, isLoading, viewModel, tint.darker(0.35f))
            }
        }

        AnimatedVisibility(
            visible = panel != null,
            enter = slideInVertically(tween(350, easing = FastOutSlowInEasing)) { it },
            exit = slideOutVertically(tween(230, easing = FastOutLinearInEasing)) { it },
        ) {
            NavigationBackHandler(enabled = panel != null) { panel = null }
            val shown = panel ?: lastPanel
            Column(
                Modifier
                    .fillMaxSize()
                    .background(if (shown == PlayerPanel.LYRICS) lyricsColor.darker(0.12f) else MelodiaColors.Background)
                    // O painel fica por cima do leitor: arrastar nele não pode fechar o leitor.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }.windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                if (shown == PlayerPanel.LYRICS) {
                    PanelHeader(song.title, song.artists.displayNames()) { panel = null }
                    LyricsViewWithPosition(
                        viewModel = viewModel,
                        lyrics = ui.lyrics,
                        songwriters = ui.lyricsSongwriters,
                        agents = ui.lyricsAgents,
                        provider = ui.lyricsProvider,
                        timingOffsetMs = ui.lyricsOffsetMs,
                        onSeek = viewModel::seekToPosition,
                        isLoading = ui.isLyricsLoading,
                        textColor = Color.White,
                        isCasting = false,
                        modifier = Modifier.weight(1f),
                    )
                    SeekBar(viewModel, ui.duration, song.id, Modifier.padding(horizontal = 24.dp))
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        Alignment.Center,
                    ) { PlayPause(ui.isPlaying, isLoading, viewModel) }
                } else {
                    QueueScreen(
                        onClose = { panel = null },
                        onNavigateToAlbum = onNavigateToAlbum,
                        onNavigateToArtist = onNavigateToArtist,
                        onNavigateToListenTogether = onNavigateToListenTogether,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }

    if (showMenu) {
        platform.PlayerMenu(
            viewModel = viewModel,
            onDismiss = { showMenu = false },
            onNavigateToAlbum = {
                showMenu = false
                onNavigateToAlbum(it)
            },
            onNavigateToArtist = {
                showMenu = false
                onNavigateToArtist(it)
            },
            onNavigateToListenTogether = {
                showMenu = false
                onNavigateToListenTogether()
            },
            onShowSongDetails = {
                showMenu = false
                showDetails = true
            },
            extraActions = emptyList(),
        )
    }
    if (showDetails) platform.SongDetailsSheet(viewModel) { showDetails = false }
}

@Composable
private fun Modifier.pressableText(onClick: (() -> Unit)?): Modifier = if (onClick == null) this else pressable(onClick = onClick)

@Composable
private fun TopRow(
    queueTitle: String?,
    album: String?,
    onClose: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        MelodiaIconButton(MetrolistIcons.Rounded.KeyboardArrowDown, stringResource(Res.string.close), onClose, iconSize = 30.dp)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val source = queueTitle?.takeIf(String::isNotBlank) ?: album?.takeIf(String::isNotBlank)
            Text(
                source ?: stringResource(Res.string.now_playing),
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MelodiaIconButton(MetrolistIcons.Filled.MoreHoriz, stringResource(Res.string.more_options), onMenu)
    }
}

/** Capas em carrossel: arrastar para o lado muda de música, como no Spotify. */
@Composable
private fun Artwork(
    ui: PlayerViewModel.PlayerUiState,
    viewModel: PlayerViewModel,
    modifier: Modifier,
) {
    val index = ui.currentQueueIndex
    val usable = index in ui.queueItems.indices && ui.queueItems.size == ui.queueEntryKeys.size
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth - 48.dp, maxHeight - 24.dp)
        if (!usable) {
            Cover(ui.currentSong?.displayThumbnail, side)
            return@BoxWithConstraints
        }
        val pager = rememberPagerState(initialPage = index) { ui.queueItems.size }
        val keys by rememberUpdatedState(ui.queueEntryKeys)
        val current by rememberUpdatedState(index)
        LaunchedEffect(index, ui.queueItems.size) {
            if (pager.currentPage != index && !pager.isScrollInProgress) {
                if (kotlin.math.abs(pager.currentPage - index) == 1) pager.animateScrollToPage(index) else pager.scrollToPage(index)
            }
        }
        LaunchedEffect(pager) {
            snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).filter { it != current }.collect { page ->
                keys.getOrNull(page)?.let(viewModel::playQueueEntry)
            }
        }
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { page -> ui.queueEntryKeys.getOrElse(page) { -page.toLong() } }) { page ->
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                val url = if (page == index) ui.currentSong?.displayThumbnail else ui.queueItems.getOrNull(page)?.thumbnail
                Cover(url, side)
            }
        }
    }
}

@Composable
private fun Cover(
    url: String?,
    side: androidx.compose.ui.unit.Dp,
) {
    AsyncImage(
        url = url,
        modifier = Modifier.size(side).shadow(16.dp, continuousCorners(8.dp)),
        shape = continuousCorners(8.dp),
    )
}

private fun clock(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun SeekBar(
    viewModel: PlayerViewModel,
    durationMs: Long,
    songId: String,
    modifier: Modifier = Modifier,
) {
    val position by viewModel.currentPosition.collectAsState()
    var dragging by remember(songId) { mutableStateOf(false) }
    var dragFraction by remember(songId) { mutableFloatStateOf(0f) }
    val live = if (durationMs > 0) (position.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val fraction = if (dragging) dragFraction else live
    val shownFraction by rememberUpdatedState(fraction)
    val haptics = rememberMetrolistHaptics()
    val thumb by animateDpAsState(if (dragging) 9.dp else 6.dp, tween(120))
    val track by animateDpAsState(if (dragging) 6.dp else 4.dp, tween(120))
    val clockColor by animateColorAsState(Color.White.copy(alpha = if (dragging) 1f else 0.72f), tween(120))
    val duration by rememberUpdatedState(durationMs)
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(shownFraction, 0f..1f)
                    setProgress { target ->
                        viewModel.seekToPosition((target * duration).toLong())
                        true
                    }
                }.pointerInput(songId) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()

                        fun at(x: Float) = (x / size.width).coerceIn(0f, 1f)
                        dragFraction = at(down.position.x)
                        dragging = true
                        haptics.perform(HapticEvent.DRAG_SNAP)
                        horizontalDrag(down.id) { change ->
                            change.consume()
                            dragFraction = at(change.position.x)
                        }
                        if (duration > 0) viewModel.seekToPosition((dragFraction * duration).toLong())
                        dragging = false
                    }
                }.drawBehind {
                    val thickness = track.toPx()
                    val y = size.height / 2
                    val radius = CornerRadius(thickness)
                    val top = Offset(0f, y - thickness / 2)
                    drawRoundRect(Color.White.copy(alpha = 0.28f), top, Size(size.width, thickness), radius)
                    drawRoundRect(Color.White, top, Size(size.width * shownFraction, thickness), radius)
                    drawCircle(Color.White, thumb.toPx(), Offset(size.width * shownFraction, y))
                },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                clock(if (dragging) (dragFraction * durationMs).toLong() else position),
                color = clockColor,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
            // O que falta, como no Spotify: diz mais do que a duração total.
            Text(
                "-" + clock((durationMs - if (dragging) (dragFraction * durationMs).toLong() else position).coerceAtLeast(0)),
                color = clockColor,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
    }
}

@Composable
private fun PlayPause(
    isPlaying: Boolean,
    isLoading: Boolean,
    viewModel: PlayerViewModel,
) {
    Box(contentAlignment = Alignment.Center) {
        MelodiaPlayButton(
            isPlaying = isPlaying,
            description = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
            onClick = viewModel::togglePlayPause,
            size = 66.dp,
            background = Color.White,
        )
        if (isLoading) CircularProgressIndicator(Modifier.size(74.dp), color = Color.White.copy(alpha = 0.7f), strokeWidth = 2.dp)
    }
}

@Composable
private fun Controls(
    ui: PlayerViewModel.PlayerUiState,
    isLoading: Boolean,
    viewModel: PlayerViewModel,
) {
    Row(
        Modifier.fillMaxWidth().height(92.dp).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleIcon(MetrolistIcons.Rounded.Shuffle, stringResource(Res.string.shuffle), ui.isShuffleOn, viewModel::toggleShuffle)
        SkipButton(MetrolistIcons.Rounded.SkipPrevious, stringResource(Res.string.previous), -1, true, viewModel::previous)
        PlayPause(ui.isPlaying, isLoading, viewModel)
        SkipButton(MetrolistIcons.Rounded.SkipNext, stringResource(Res.string.next), 1, ui.canSkipNext, viewModel::next)
        ToggleIcon(
            if (ui.repeatMode == REPEAT_ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
            stringResource(Res.string.melodia_repeat),
            ui.repeatMode != 0,
            viewModel::toggleRepeat,
        )
    }
}

private const val REPEAT_ONE = 1

/** A seta dá um pequeno passo para o lado para onde a música vai. */
@Composable
private fun SkipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    direction: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberMetrolistHaptics()
    val nudge = remember { Animatable(0f) }
    val press = {
        haptics.perform(HapticEvent.PRESS)
        onClick()
        scope.launch {
            nudge.animateTo(1f, tween(80))
            nudge.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 500f))
        }
        Unit
    }
    MelodiaIconButton(
        icon,
        description,
        press,
        Modifier.graphicsLayer { translationX = nudge.value * direction * 6.dp.toPx() },
        iconSize = 42.dp,
        enabled = enabled,
    )
}

/** Verde e com um ponto por baixo quando está ligado: não depende só da cor. */
@Composable
private fun ToggleIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    val tint by animateColorAsState(if (active) MelodiaColors.Accent else Color.White, tween(150))
    Box(contentAlignment = Alignment.BottomCenter) {
        val press = {
            haptics.toggle(!active)
            onClick()
        }
        MelodiaIconButton(icon, description, press, tint = tint, iconSize = 24.dp)
        AnimatedVisibility(
            active,
            enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = 600f)),
            exit = scaleOut(tween(100)),
        ) {
            Box(
                Modifier
                    .padding(bottom = 3.dp)
                    .size(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MelodiaColors.Accent),
            )
        }
    }
}

@Composable
private fun LyricsCard(
    ui: PlayerViewModel.PlayerUiState,
    viewModel: PlayerViewModel,
    tint: Color,
    onOpen: () -> Unit,
) {
    val position by viewModel.currentPosition.collectAsState()
    val lines = ui.lyrics
    val synced = remember(lines) { lines.any { it.time > 0 } }
    val active by remember(lines, synced, ui.lyricsOffsetMs) {
        derivedStateOf { if (synced) lines.indexOfLast { it.time <= position + ui.lyricsOffsetMs }.coerceAtLeast(0) else 0 }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pressable(pressedScale = 0.985f, onClick = onOpen)
            .clip(continuousCorners(12.dp))
            .background(tint)
            .padding(20.dp),
    ) {
        Text(
            stringResource(Res.string.melodia_lyrics_preview),
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(16.dp))
        val first = (active - 1).coerceAtLeast(0)
        // O que já se cantou a branco, o que falta a preto; em cores escuras o preto não se lia.
        val upcoming = if (tint.luminance() > 0.15f) Color.Black.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.5f)
        lines.drop(first).take(5).forEachIndexed { offset, line ->
            Text(
                line.text.ifBlank { "♪" },
                color = if (!synced || first + offset <= active) Color.White else upcoming,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                stringResource(Res.string.melodia_show_lyrics),
                color = Color.Black,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun PanelHeader(
    title: String,
    subtitle: String,
    onClose: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        MelodiaIconButton(MetrolistIcons.Rounded.KeyboardArrowDown, stringResource(Res.string.close), onClose, iconSize = 30.dp)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.size(44.dp))
    }
}
