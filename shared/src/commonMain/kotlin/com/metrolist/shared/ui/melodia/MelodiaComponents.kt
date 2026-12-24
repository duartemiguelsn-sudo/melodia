/*
 * Melodia: aspeto próprio por cima do Metrolist.
 * Licensed under GPL-3.0
 */

package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.add_a_song
import com.metrolist.shared.generated.resources.downloaded
import com.metrolist.shared.generated.resources.melodia_browse_all
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.NowPlayingBars
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.SongStatusIcons
import com.metrolist.shared.ui.theme.continuousCorners
import com.metrolist.shared.viewmodels.HomeViewModel.Genre
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.stringResource

/** Encolhe um pouco enquanto o dedo carrega (resposta imediata ao toque). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, tween(if (pressed) 90 else 160))
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (!enabled) 0.4f else 1f - (1f - scale) * 6f
        }.combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

@Composable
fun MelodiaIconButton(
    icon: ImageVector,
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier.size(44.dp).pressable(enabled = enabled, pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun MelodiaChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(if (selected) MelodiaColors.Accent else MelodiaColors.Raised, tween(180))
    val content by animateColorAsState(if (selected) Color.Black else Color.White, tween(180))
    Box(
        modifier
            .height(32.dp)
            .pressable(pressedScale = 0.94f, onClick = onClick)
            .clip(CircleShape)
            .background(background)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1)
    }
}

/** Fotografia ou inicial da conta: abre o menu com definições, histórico e sessão. */
@Composable
fun MelodiaAvatar(
    imageUrl: String?,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(32.dp)
            .pressable(onClick = onClick)
            .clip(CircleShape)
            .background(MelodiaColors.Raised),
        Alignment.Center,
    ) {
        if (imageUrl.isNullOrBlank()) {
            Icon(MetrolistIcons.Filled.Person, description, tint = Color.White, modifier = Modifier.size(20.dp))
        } else {
            AsyncImage(url = imageUrl, modifier = Modifier.fillMaxSize(), contentDescription = description)
        }
    }
}

@Composable
fun <T> MelodiaHomeHeader(
    avatar: @Composable () -> Unit,
    chips: List<T>,
    selectedChip: T?,
    allLabel: String,
    chipLabel: (T) -> String,
    onChip: (T) -> Unit,
    extra: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Spacer(Modifier.width(4.dp))
        MelodiaChip(allLabel, selectedChip == null, onClick = { selectedChip?.let(onChip) })
        extra()
        chips.forEach { chip -> MelodiaChip(chipLabel(chip), chip == selectedChip, onClick = { onChip(chip) }) }
    }
}

/** Atalhos do topo do início: 2 colunas e no máximo 4 linhas. */
@Composable
fun MelodiaQuickGrid(
    items: List<YTItem>,
    currentSongId: String?,
    onClick: (YTItem) -> Unit,
    onLongClick: (YTItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.take(if (items.size >= 8) 8 else items.size / 2 * 2).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    Row(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pressable(onLongClick = { onLongClick(item) }) { onClick(item) }
                            .clip(RoundedCornerShape(4.dp))
                            .background(MelodiaColors.Raised),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Artistas em círculo, para se distinguirem das playlists sem ler.
                        if (item is ArtistItem) {
                            AsyncImage(url = item.cover, modifier = Modifier.padding(2.dp).size(44.dp), shape = CircleShape)
                        } else {
                            AsyncImage(url = item.cover, modifier = Modifier.size(48.dp))
                        }
                        Text(
                            item.title,
                            color = if (item.id == currentSongId) MelodiaColors.Accent else Color.White,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

val YTItem.cover: String? get() = (this as? SongItem)?.previewThumbnailUrl ?: thumbnail

internal fun melodiaSubtitle(item: YTItem): String =
    when (item) {
        is SongItem -> item.artists.displayNames()
        is AlbumItem -> listOfNotNull(item.type, item.artists.displayNames().takeIf(String::isNotBlank)).joinToString(" • ")
        is PlaylistItem -> item.author.orEmpty()
        else -> ""
    }

@Composable
fun MelodiaCardRow(
    items: List<YTItem>,
    subtitle: (YTItem) -> String?,
    currentSongId: String?,
    isEnabled: (YTItem) -> Boolean,
    onClick: (YTItem) -> Unit,
    onLongClick: ((YTItem) -> Unit)?,
    cardSize: Dp = 148.dp,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(items, key = { index, item -> "${item.id}_$index" }) { _, item ->
            val isArtist = item is ArtistItem
            Column(
                Modifier
                    .width(cardSize)
                    .pressable(onLongClick = onLongClick?.let { { it(item) } }, enabled = isEnabled(item)) { onClick(item) },
                horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                AsyncImage(
                    url = item.cover,
                    modifier = Modifier.size(cardSize),
                    shape = if (isArtist) CircleShape else RoundedCornerShape(4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    item.title,
                    color = if (item.id == currentSongId) MelodiaColors.Accent else Color.White,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                (subtitle(item)?.takeIf(String::isNotBlank) ?: melodiaSubtitle(item)).takeIf { it.isNotBlank() && !isArtist }?.let {
                    Text(
                        it,
                        color = MelodiaColors.Muted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun MelodiaTile(
    title: String,
    index: Int,
    coverUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .height(96.dp)
            .pressable(onClick = onClick)
            .clip(continuousCorners(6.dp))
            .background(TileColors[index % TileColors.size]),
    ) {
        if (coverUrl != null) {
            AsyncImage(
                url = coverUrl,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 14.dp, y = 6.dp)
                        .rotate(25f)
                        .size(68.dp),
                shape = RoundedCornerShape(4.dp),
            )
        }
        Text(
            title,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(12.dp).fillMaxWidth(if (coverUrl == null) 1f else 0.7f),
        )
    }
}

@Composable
fun MelodiaTitle(
    text: String,
    avatar: @Composable () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Spacer(Modifier.width(12.dp))
        Text(text, color = Color.White, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        actions()
    }
}

data class MelodiaTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val selected: Boolean,
    /** O «+» roda e torna-se «×» enquanto a janela dele está aberta. */
    val expanded: Boolean = false,
    val onClick: () -> Unit,
)

val MelodiaBarHeight = 54.dp

@Composable
fun MelodiaBottomBar(
    tabs: List<MelodiaTab>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(MelodiaColors.Background, MelodiaColors.Bar)))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(MelodiaBarHeight),
    ) {
        tabs.forEach { tab ->
            Column(
                Modifier
                    .weight(1f)
                    .height(MelodiaBarHeight)
                    .pressable(pressedScale = 0.9f, onClick = tab.onClick)
                    .semantics { selected = tab.selected },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val open by animateFloatAsState(if (tab.expanded) 1f else 0f, tween(220))
                val color by animateColorAsState(if (tab.selected) Color.White else MelodiaColors.Muted, tween(150))
                val pop = remember { Animatable(1f) }
                var wasSelected by remember { mutableStateOf(tab.selected) }
                LaunchedEffect(tab.selected) {
                    if (tab.selected && !wasSelected) {
                        pop.snapTo(0.82f)
                        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 700f))
                    }
                    wasSelected = tab.selected
                }
                Icon(
                    if (tab.selected) tab.selectedIcon else tab.icon,
                    null,
                    tint = lerp(color, Color.Black, open),
                    modifier =
                        Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                scaleX = pop.value
                                scaleY = pop.value
                                rotationZ = 45f * open
                            }.drawBehind { if (open > 0f) drawCircle(Color.White, size.minDimension * 0.66f * open) },
                )
                Spacer(Modifier.height(3.dp))
                Text(tab.label, color = color, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1)
            }
        }
    }
}

/** Botão redondo de tocar/pausar. */
@Composable
fun MelodiaPlayButton(
    isPlaying: Boolean,
    description: String,
    onClick: () -> Unit,
    size: Dp,
    background: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberMetrolistHaptics()
    val press = {
        haptics.perform(HapticEvent.PRESS)
        onClick()
    }
    Box(
        modifier
            .size(size)
            .pressable(enabled = enabled, pressedScale = 0.92f, onClick = press)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseIcon(isPlaying, description, Color.Black, size * 0.58f)
    }
}

@Composable
fun SquareCover(
    url: String?,
    modifier: Modifier = Modifier,
) = AsyncImage(url = url, modifier = modifier.aspectRatio(1f), shape = continuousCorners(8.dp))

/** Mosaicos coloridos de géneros, por baixo das pesquisas recentes. */
fun LazyListScope.melodiaBrowseTiles(
    genres: List<Genre>,
    onClick: (Genre) -> Unit,
) {
    if (genres.isEmpty()) return
    item(key = "melodia_browse_title") {
        Text(
            stringResource(Res.string.melodia_browse_all),
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
    // Uma linha por item: a capa de cada mosaico só é pedida quando ele aparece no ecrã.
    genres.distinctBy { it.id to it.params }.chunked(2).forEachIndexed { row, pair ->
        item(key = "melodia_browse_tiles_$row") {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { column, genre ->
                    MelodiaTile(genre.name, row * 2 + column, genreCover(genre), { onClick(genre) }, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val genreCovers = mutableStateMapOf<String, String>()
private val genreCoverGate = Semaphore(2)

/** O YouTube não dá imagem aos géneros, por isso usa-se a primeira capa da página de cada um. */
@Composable
private fun genreCover(genre: Genre): String? {
    val key = genre.id + genre.params.orEmpty()
    LaunchedEffect(key) {
        if (genre.thumbnail != null || key in genreCovers) return@LaunchedEffect
        genreCoverGate.withPermit {
            try {
                GlobalYouTubeRepository.instance
                    .getBrowsePageData(genre.id, genre.params, genre.name, loadAllPages = false)
                    .sections
                    .firstNotNullOfOrNull { section -> section.items.firstNotNullOfOrNull { it.cover } }
                    ?.let { genreCovers[key] = it }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Sem rede o mosaico fica só com a cor.
            }
        }
    }
    return genre.thumbnail ?: genreCovers[key]
}

/** Músicas já guardadas no telemóvel e como descarregar mais. */
class MelodiaDownloads(
    val ids: Set<String>,
    val download: (List<SongItem>) -> Unit,
)

val LocalMelodiaDownloads = compositionLocalOf<MelodiaDownloads?> { null }

/** Linha de ações de uma playlist ou álbum: guardar, descarregar, aleatório e tocar. */
@Composable
fun MelodiaCollectionActions(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    playLabel: String,
    shuffleLabel: String,
    showPlayback: Boolean,
    isFavorite: Boolean,
    onFavorite: (() -> Unit)?,
    songs: List<SongItem>,
) {
    val downloads = LocalMelodiaDownloads.current
    Row(Modifier.fillMaxWidth().offset(x = (-8).dp), verticalAlignment = Alignment.CenterVertically) {
        if (onFavorite != null) LikeButton(isFavorite, onFavorite, size = 24.dp)
        if (downloads != null && songs.isNotEmpty()) {
            DownloadButton(songs, downloads)
        }
        Spacer(Modifier.weight(1f))
        if (showPlayback) {
            MelodiaIconButton(MetrolistIcons.Rounded.Shuffle, shuffleLabel, onShuffle, tint = MelodiaColors.Muted, iconSize = 26.dp)
            Spacer(Modifier.width(8.dp))
            if (LocalMelodiaPlayDocked.current) {
                Spacer(Modifier.size(52.dp))
            } else {
                MelodiaPlayButton(
                    false,
                    playLabel,
                    onPlay,
                    size = 52.dp,
                    background = MelodiaColors.Accent,
                    modifier = Modifier.offset(x = 8.dp),
                )
            }
        }
    }
}

/** Primeira linha das playlists próprias. Fica na lista, em vez de flutuar por cima das músicas. */
@Composable
fun MelodiaAddSongRow(onClick: () -> Unit) {
    MelodiaMenuRow(
        stringResource(Res.string.add_a_song),
        onClick,
        Modifier.height(66.dp),
        leadingGap = 12.dp,
        leading = {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(MelodiaColors.Raised), Alignment.Center) {
                Icon(MetrolistIcons.Filled.Add, null, tint = MelodiaColors.Muted, modifier = Modifier.size(26.dp))
            }
        },
    )
}

/** Descarregar: um anel verde enche-se com as músicas que já chegaram e acaba num visto que salta. */
@Composable
private fun DownloadButton(
    songs: List<SongItem>,
    downloads: MelodiaDownloads,
) {
    val ids = remember(songs) { songs.map { it.id } }
    val ready = ids.count { it in downloads.ids }
    val done = ready == ids.size
    var requested by remember(ids.firstOrNull()) { mutableStateOf(false) }
    val haptics = rememberMetrolistHaptics()
    val progress by animateFloatAsState(if (ids.isEmpty()) 0f else ready.toFloat() / ids.size, tween(350))
    val pop = remember { Animatable(1f) }
    LaunchedEffect(done) {
        if (done && requested) {
            requested = false
            haptics.perform(HapticEvent.CONFIRM)
            pop.snapTo(0.6f)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
    }
    Box(contentAlignment = Alignment.Center) {
        if (requested) {
            Canvas(Modifier.size(34.dp)) {
                val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = 0.2f), style = stroke)
                drawArc(MelodiaColors.Accent, -90f, 360f * progress, useCenter = false, style = stroke)
            }
        }
        MelodiaIconButton(
            if (done) SongStatusIcons.Downloaded else MetrolistIcons.Outlined.Download,
            stringResource(if (done) Res.string.downloaded else Res.string.action_download),
            onClick = {
                if (!done) {
                    requested = true
                    haptics.perform(HapticEvent.PRESS)
                }
                downloads.download(songs)
            },
            modifier =
                Modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
            tint = if (done) MelodiaColors.Accent else MelodiaColors.Muted,
            iconSize = if (requested) 20.dp else 26.dp,
        )
    }
}

/** Barras verdes antes do título da música que está a tocar; paradas quando está em pausa. */
@Composable
fun PlayingMark(
    isCurrent: Boolean,
    isPlaying: Boolean,
) {
    AnimatedVisibility(
        isCurrent,
        enter = expandHorizontally(tween(220)) + fadeIn(tween(220)),
        exit = shrinkHorizontally(tween(160)) + fadeOut(tween(100)),
    ) {
        Box(Modifier.padding(end = 6.dp).size(14.dp)) {
            if (isPlaying) {
                NowPlayingBars(true, MelodiaColors.Accent, Modifier.size(14.dp))
            } else {
                Canvas(Modifier.fillMaxSize()) {
                    val bar = size.width * 0.2f
                    val gap = (size.width - bar * 3) / 4
                    listOf(0.35f, 0.6f, 0.25f).forEachIndexed { i, h ->
                        drawRoundRect(
                            MelodiaColors.Accent,
                            Offset(gap + i * (bar + gap), size.height * (1 - h)),
                            Size(bar, size.height * h),
                            CornerRadius(bar / 2),
                        )
                    }
                }
            }
        }
    }
}
