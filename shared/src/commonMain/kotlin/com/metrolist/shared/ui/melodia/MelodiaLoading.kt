package com.metrolist.shared.ui.melodia

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.loading
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.AlbumHeader
import com.metrolist.shared.ui.components.CollectionHeaderHorizontalPadding
import com.metrolist.shared.ui.components.CollectionHeaderNavigation
import com.metrolist.shared.ui.components.PlaylistHeader
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Ocupa a linha do número de músicas enquanto não se sabe, para nada saltar quando ele chega. */
private const val RESERVED_LINE = "\u200B"

/**
 * Playlist ou álbum a abrir: a capa e o nome já se conhecem do sítio onde se tocou, por isso aparecem logo.
 * As linhas das músicas só aparecem se a rede demorar mais de um instante.
 */
@Composable
fun MelodiaCollectionLoading(
    item: YTItem,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.loading)
    val cover = (item as? PlaylistItem)?.customThumbnail ?: item.thumbnail
    val rows = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(200)
        rows.animateTo(1f, tween(240))
    }
    Box(modifier.fillMaxSize().semantics { contentDescription = label }) {
        CollectionHeaderNavigation(onBackClick = onBack, coverUrl = cover) {
            Column(Modifier.fillMaxSize().clipToBounds()) {
                when (item) {
                    is AlbumItem -> {
                        AlbumHeader(
                            album = item,
                            songs = emptyList(),
                            isWide = false,
                            onArtistClick = {},
                            description = null,
                            showMoreLabel = "",
                            showLessLabel = "",
                            actions = { Spacer(Modifier.height(52.dp)) },
                        )
                    }

                    is PlaylistItem -> {
                        PlaylistHeader(
                            // O autor que vem do sítio onde se tocou é muitas vezes um artista da lista, não quem a fez.
                            playlist = item.copy(author = RESERVED_LINE, authorThumbnail = null),
                            previewThumbnail = item.thumbnail,
                            isWide = false,
                            songCountLabel = RESERVED_LINE,
                            actions = { Spacer(Modifier.height(52.dp)) },
                        )
                    }

                    else -> {
                        Unit
                    }
                }
                Column(
                    Modifier
                        .padding(horizontal = CollectionHeaderHorizontalPadding, vertical = 16.dp)
                        .graphicsLayer { alpha = rows.value },
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    listOf(180.dp, 132.dp, 204.dp, 156.dp, 112.dp).forEach { LoadingRow(it) }
                }
            }
        }
    }
}

@Composable
private fun LoadingRow(titleWidth: Dp) {
    val block = Modifier.clip(RoundedCornerShape(4.dp)).background(MelodiaColors.Card)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).then(block))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(titleWidth).height(12.dp).then(block))
            Box(Modifier.width(titleWidth * 0.55f).height(10.dp).then(block))
        }
    }
}
