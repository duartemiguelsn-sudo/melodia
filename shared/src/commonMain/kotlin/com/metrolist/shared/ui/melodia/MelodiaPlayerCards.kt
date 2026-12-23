package com.metrolist.shared.ui.melodia

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.melodia_about_artist
import com.metrolist.shared.generated.resources.melodia_credits
import com.metrolist.shared.generated.resources.melodia_credits_artist
import com.metrolist.shared.generated.resources.melodia_credits_writers
import com.metrolist.shared.generated.resources.monthly_audience_short
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.settings.displayNames
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.utils.monthlyAudienceText
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.stringResource

/** Barra presa no topo quando os botões do leitor já saíram do ecrã: a pausa nunca fica longe. */
@Composable
internal fun DockedPlayerBar(
    ui: PlayerViewModel.PlayerUiState,
    isLoading: Boolean,
    viewModel: PlayerViewModel,
    color: Color,
) {
    val song = ui.currentSong ?: return
    val position by viewModel.currentPosition.collectAsState()
    Column(
        Modifier.fillMaxWidth().background(color).drawBehind {
            val thickness = 2.dp.toPx()
            val done = if (ui.duration > 0) (position.toFloat() / ui.duration).coerceIn(0f, 1f) else 0f
            val origin =
                androidx.compose.ui.geometry
                    .Offset(0f, size.height - thickness)
            drawRect(Color.White.copy(alpha = 0.25f), origin, Size(size.width, thickness))
            drawRect(Color.White, origin, Size(size.width * done, thickness))
        },
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing))
        Row(Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artists.displayNames(),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LikeButton(ui.isLiked || song.isLiked, viewModel::toggleLike)
            if (isLoading) {
                Box(Modifier.size(44.dp), Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                }
            } else {
                Box(Modifier.size(44.dp).pressable(pressedScale = 0.88f, onClick = viewModel::togglePlayPause), Alignment.Center) {
                    PlayPauseIcon(ui.isPlaying, stringResource(if (ui.isPlaying) Res.string.pause else Res.string.play), Color.White, 28.dp)
                }
            }
        }
    }
}

/** Página do artista da música atual. Só se pede com o leitor aberto, e uma vez por artista. */
@Composable
internal fun rememberPlayerArtist(
    id: String?,
    visible: Boolean,
): ArtistItem? {
    var artist by remember(id) { mutableStateOf<ArtistItem?>(null) }
    LaunchedEffect(id, visible) {
        if (id == null || !visible || artist != null) return@LaunchedEffect
        artist =
            try {
                GlobalYouTubeRepository.instance
                    .getArtist(id)
                    .sections["header"]
                    ?.firstOrNull() as? ArtistItem
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                null
            }
    }
    return artist
}

@Composable
internal fun PlayerArtistCard(
    artist: ArtistItem,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pressable(pressedScale = 0.985f, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(MelodiaColors.Card),
    ) {
        Box(Modifier.fillMaxWidth().height(220.dp)) {
            AsyncImage(url = artist.banner ?: artist.thumbnail, modifier = Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.55f), 0.45f to Color.Transparent),
                ),
            )
            Text(
                stringResource(Res.string.melodia_about_artist),
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp),
            )
        }
        Column(Modifier.padding(16.dp)) {
            Text(artist.title, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
            (
                artist.monthlyListeners?.let { monthlyAudienceText(it, stringResource(Res.string.monthly_audience_short)) }
                    ?: artist.subscribers
            )?.let { Text(it, color = MelodiaColors.Muted, fontSize = 13.sp, lineHeight = 18.sp) }
            artist.description?.takeIf(String::isNotBlank)?.let {
                Text(
                    it,
                    color = MelodiaColors.Muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
internal fun PlayerCreditsCard(
    artists: String,
    writers: List<String>,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MelodiaColors.Card)
            .padding(16.dp),
    ) {
        Text(
            stringResource(Res.string.melodia_credits),
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        CreditLine(artists, stringResource(Res.string.melodia_credits_artist))
        CreditLine(writers.joinToString(", "), stringResource(Res.string.melodia_credits_writers))
    }
}

@Composable
private fun CreditLine(
    names: String,
    role: String,
) {
    Text(names, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 14.dp))
    Text(role, color = MelodiaColors.Muted, fontSize = 12.sp, lineHeight = 16.sp)
}
