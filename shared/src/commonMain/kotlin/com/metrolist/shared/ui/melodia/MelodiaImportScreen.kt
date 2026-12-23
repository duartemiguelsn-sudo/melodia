package com.metrolist.shared.ui.melodia

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.melodia_import_again
import com.metrolist.shared.generated.resources.melodia_import_count
import com.metrolist.shared.generated.resources.melodia_import_done
import com.metrolist.shared.generated.resources.melodia_import_field
import com.metrolist.shared.generated.resources.melodia_import_how
import com.metrolist.shared.generated.resources.melodia_import_leave
import com.metrolist.shared.generated.resources.melodia_import_matching
import com.metrolist.shared.generated.resources.melodia_import_missing
import com.metrolist.shared.generated.resources.melodia_import_open
import com.metrolist.shared.generated.resources.melodia_import_other
import com.metrolist.shared.generated.resources.melodia_import_paste
import com.metrolist.shared.generated.resources.melodia_import_reading
import com.metrolist.shared.generated.resources.melodia_import_saving
import com.metrolist.shared.generated.resources.melodia_import_start
import com.metrolist.shared.generated.resources.melodia_import_title
import com.metrolist.shared.playlistimport.ActivePlaylistImport
import com.metrolist.shared.playlistimport.ImportProgressState
import com.metrolist.shared.playlistimport.ImportedPlaylistData
import com.metrolist.shared.playlistimport.PlaylistImportManager
import com.metrolist.shared.playlistimport.PlaylistImportStatusManager
import com.metrolist.shared.playlistimport.UnifiedPlaylistImporter
import com.metrolist.shared.playlistimport.importErrorMessage
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.continuousCorners
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private enum class ImportStep { LINK, PREVIEW, RUNNING, DONE }

/**
 * Trazer uma playlist só com o link: colar, confirmar, esperar. Uma decisão de cada vez, e o destino é sempre uma
 * playlist nova na biblioteca. Corre no [scope] da app, por isso sair da página não a interrompe.
 */
@Composable
fun MelodiaImportScreen(
    database: MusicDatabase,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onOpen: (id: String, title: String) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val manager = remember(database) { PlaylistImportManager(database, GlobalYouTubeRepository.instance) }
    var link by rememberSaveable { mutableStateOf("") }
    var found by remember { mutableStateOf<ImportedPlaylistData?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf<ImportProgressState.Completed?>(null) }
    val active by PlaylistImportStatusManager.activeImport.collectAsState()
    val focus = LocalFocusManager.current

    // Lê sozinho mal o link esteja completo: não é preciso mais um botão.
    LaunchedEffect(link) {
        found = null
        error = null
        loading = false
        val text = link.trim()
        if (text.isEmpty()) return@LaunchedEffect
        delay(350.milliseconds)
        loading = true
        val result = manager.prepareFromInput(text)
        loading = false
        result
            .onSuccess {
                found = it
                focus.clearFocus()
            }.onFailure { error = importErrorMessage(it) }
    }
    LaunchedEffect(active?.state) {
        val current = active ?: return@LaunchedEffect
        (current.state as? ImportProgressState.Completed)?.let {
            finished = it
            PlaylistImportStatusManager.dismiss(current.id)
        }
    }

    fun start(data: ImportedPlaylistData) {
        error = null
        val id = PlaylistImportStatusManager.startImport(data.title, data.source)
        val job =
            scope.launch(start = CoroutineStart.LAZY) {
                try {
                    UnifiedPlaylistImporter
                        .executeImport(
                            manager,
                            data.title,
                            data.tracks,
                            PlaylistImportManager.Destination.NewLocal,
                            data.provider,
                            data.sourceYouTubePlaylistId,
                            data.coverUrl,
                        ) { PlaylistImportStatusManager.updateProgress(id, it) }
                        .getOrThrow()
                } catch (cancelled: CancellationException) {
                    PlaylistImportStatusManager.clear(id)
                    throw cancelled
                } catch (failure: Exception) {
                    PlaylistImportStatusManager.clear(id)
                    error = importErrorMessage(failure)
                }
            }
        PlaylistImportStatusManager.attachJob(id, job)
        job.start()
    }

    val step =
        when {
            active?.isRunning == true -> ImportStep.RUNNING
            finished != null -> ImportStep.DONE
            found != null -> ImportStep.PREVIEW
            else -> ImportStep.LINK
        }
    Column(modifier) {
        MelodiaTopBar(
            stringResource(Res.string.melodia_import_title),
            navigationIcon = { MelodiaIconButton(MetrolistIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back), onBack) },
        )
        AnimatedContent(
            step,
            Modifier.weight(1f),
            transitionSpec = { fadeIn(tween(220, 60)) togetherWith fadeOut(tween(100)) },
        ) { current ->
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(
                    top = 12.dp,
                    bottom = bottomContentPadding + 24.dp,
                ),
            ) {
                when (current) {
                    ImportStep.LINK, ImportStep.PREVIEW -> {
                        LinkField(link, loading) { link = it }
                        error?.let {
                            Text(
                                it,
                                color = Color(0xFFF3727F),
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                        val data = found
                        if (current == ImportStep.PREVIEW && data != null) {
                            Cover(data.coverUrl, data.title, stringResource(Res.string.melodia_import_count, data.tracks.size))
                            MainButton(stringResource(Res.string.melodia_import_start)) { start(data) }
                        } else {
                            Spacer(Modifier.height(20.dp))
                            Text(stringResource(Res.string.melodia_import_how), color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
                            Text(
                                stringResource(Res.string.melodia_import_other),
                                color = MelodiaColors.Muted,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }

                    ImportStep.RUNNING -> {
                        active?.let { Running(it, found?.coverUrl) }
                    }

                    ImportStep.DONE -> {
                        finished?.let { result ->
                            Cover(
                                found?.coverUrl,
                                result.playlistTitle,
                                stringResource(Res.string.melodia_import_done, result.importedTracks, result.totalSourceTracks),
                            )
                            MainButton(stringResource(Res.string.melodia_import_open)) {
                                result.playlistId?.let { onOpen(it, result.playlistTitle) }
                            }
                            Text(
                                stringResource(Res.string.melodia_import_again),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .pressable {
                                            finished = null
                                            link = ""
                                        }.padding(16.dp),
                            )
                            if (result.unresolvedTracks.isNotEmpty()) {
                                Text(
                                    stringResource(Res.string.melodia_import_missing),
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                                )
                                result.unresolvedTracks.forEach {
                                    Text(
                                        it.title,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(it.artist, color = MelodiaColors.Muted, fontSize = 13.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkField(
    value: String,
    loading: Boolean,
    onChange: (String) -> Unit,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(continuousCorners(8.dp))
            .background(MelodiaColors.Raised)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(stringResource(Res.string.melodia_import_field), color = MelodiaColors.Muted, fontSize = 15.sp)
            BasicTextField(
                value,
                onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(MelodiaColors.Accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            )
        }
        Spacer(Modifier.width(8.dp))
        if (loading) {
            CircularProgressIndicator(Modifier.padding(end = 10.dp).size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Box(
                Modifier
                    .pressable { clipboard.getText()?.text?.let(onChange) }
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(Res.string.melodia_import_paste),
                    color = Color.Black,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Cover(
    url: String?,
    title: String,
    detail: String,
) {
    Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (url != null) {
            AsyncImage(url = url, modifier = Modifier.size(180.dp), shape = continuousCorners(8.dp))
            Spacer(Modifier.height(18.dp))
        }
        Text(
            title,
            color = Color.White,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            detail,
            color = MelodiaColors.Muted,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun MainButton(
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .clip(CircleShape)
            .background(MelodiaColors.Accent)
            .height(50.dp),
        Alignment.Center,
    ) { Text(label, color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Running(
    current: ActivePlaylistImport,
    coverUrl: String?,
) {
    val state = current.state
    val target =
        when (state) {
            is ImportProgressState.ResolvingTracks -> state.resolved.toFloat() / state.total.coerceAtLeast(1)
            is ImportProgressState.SavingToLibrary -> 1f
            else -> 0f
        }
    val progress by animateFloatAsState(target, tween(300))
    Cover(
        coverUrl,
        current.playlistTitle,
        when (state) {
            is ImportProgressState.ResolvingTracks -> stringResource(Res.string.melodia_import_matching, state.resolved, state.total)
            is ImportProgressState.SavingToLibrary -> stringResource(Res.string.melodia_import_saving)
            else -> stringResource(Res.string.melodia_import_reading)
        },
    )
    Box(
        Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).drawBehind {
            drawRect(MelodiaColors.Accent, size = Size(size.width * progress, size.height))
        },
    )
    Text(
        stringResource(Res.string.melodia_import_leave),
        color = MelodiaColors.Muted,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
    )
}
