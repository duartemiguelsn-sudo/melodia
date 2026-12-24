/*
 * Melodia: runs the shared iPhone interface on the computer, for development only.
 * Licensed under GPL-3.0
 */

package com.metrolist.desktop.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.BitmapImage
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.metrolist.desktop.state.app.AppState
import com.metrolist.desktop.state.playback.DesktopPlaybackController
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.storage.DownloadManager
import com.metrolist.desktop.utils.DesktopImageLoader
import com.metrolist.desktop.youtube.DesktopPageBoundTokenHost
import com.metrolist.desktop.youtube.DesktopPageBoundTokenRuntime
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.auto_download_on_like
import com.metrolist.shared.generated.resources.downloaded_songs
import com.metrolist.shared.generated.resources.downloads
import com.metrolist.shared.generated.resources.image_cache
import com.metrolist.shared.generated.resources.library_offline_songs
import com.metrolist.shared.generated.resources.max_song_cache_size
import com.metrolist.shared.generated.resources.melodia_storage_downloads_hint
import com.metrolist.shared.generated.resources.melodia_storage_images_hint
import com.metrolist.shared.generated.resources.melodia_storage_songs_hint
import com.metrolist.shared.generated.resources.song_cache
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.melodia.MelodiaStorageOverview
import com.metrolist.shared.ui.melodia.MelodiaStorageShare
import com.metrolist.shared.ui.melodia.MelodiaSwitch
import com.metrolist.shared.ui.mobile.MobileApp
import com.metrolist.shared.ui.navigation.LocalUseDesktopUi
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.settings.StorageContent
import com.metrolist.shared.ui.settings.StorageSection
import com.metrolist.shared.ui.settings.StorageSettingRow
import com.metrolist.shared.ui.settings.StorageSliderRow
import com.metrolist.shared.ui.theme.ThemeColorExtractor
import com.metrolist.shared.ui.theme.getGradientColors
import com.metrolist.shared.utils.artworkColors
import com.metrolist.shared.utils.formatHistoryMonth
import com.metrolist.shared.viewmodels.PlayerArtworkColors
import com.metrolist.shared.viewmodels.PlayerPlatformServices
import com.metrolist.shared.youtube.extraction.models.toContentHints
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.koin.core.context.GlobalContext
import java.net.InetSocketAddress
import java.util.Locale

/** `phone` opens a phone-sized window; `headless` renders offscreen and is driven over localhost. */
val phonePreviewMode: String? = System.getenv("MELODIA_PHONE")?.takeIf(String::isNotBlank)

private const val PHONE_WIDTH = 393
private const val PHONE_HEIGHT = 852
private const val STATUS_BAR = 59
private const val HOME_BAR = 34
private const val CONTROL_PORT = 5199

private object PreviewPlayerServices : PlayerPlatformServices {
    override suspend fun extractArtworkColors(
        songId: String,
        thumbnailUrl: String,
    ): PlayerArtworkColors? {
        val context = PlatformContext.INSTANCE
        val request =
            ImageRequest
                .Builder(context)
                .artworkColors(thumbnailUrl)
                .build()
        val bitmap = ((SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image as? BitmapImage)?.bitmap ?: return null
        val seed = withContext(Dispatchers.Default) { ThemeColorExtractor().extractSeedColor(bitmap) }
        return PlayerArtworkColors(dominant = seed, gradient = getGradientColors(seed))
    }

    override fun shareText(text: String) = println("[phone] share: $text")

    override suspend fun spotifyCanvas(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long?,
        primaryArtist: String?,
    ): String? = null

    override fun musicVideoCanvasHints(song: SongItem): ContentHints = song.toContentHints()
}

@OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
@Composable
fun PhonePreview() {
    setSingletonImageLoaderFactory { DesktopImageLoader.create(it) }
    val database = remember { GlobalContext.get().get<MusicDatabase>() }
    val controller = remember { DesktopPlaybackController(AppState.scope) }
    val locale = Locale.getDefault()
    // Sem isto o YouTube recusa os downloads (erro 403).
    DesktopPageBoundTokenHost(GlobalContext.get().get<DesktopPageBoundTokenRuntime>())
    val density = LocalDensity.current
    val insets =
        remember(density) {
            object : PlatformWindowInsets {
                override val statusBars = with(density) { PlatformInsets(top = STATUS_BAR.dp) }
                override val navigationBars = with(density) { PlatformInsets(bottom = HOME_BAR.dp) }
                override val systemBars = with(density) { PlatformInsets(top = STATUS_BAR.dp, bottom = HOME_BAR.dp) }
            }
        }
    // As mesmas margens do iPhone (horas em cima, traço em baixo), para os erros de espaço se verem no PC.
    CompositionLocalProvider(LocalUseDesktopUi provides false, LocalPlatformWindowInsets provides insets) {
        Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
            MobileApp(
                database = database,
                playbackController = controller,
                listenTogetherManager = ListenTogetherState.listenTogetherManager,
                playerServices = PreviewPlayerServices,
                lyricsShareAction = { null },
                onExportStatistics = { false },
                onPickPlaylistCover = { null },
                onSavePlaylistCover = { _, _, _ -> Result.success(Unit) },
                touchExplorationEnabled = false,
                resolveAndPlayVideo = { false },
                systemCountry = locale.country.ifBlank { "PT" },
                systemLanguage = locale.toLanguageTag(),
                contentLanguageChoices = emptyList(),
                contentCountryChoices = emptyList(),
                appLanguageChoices = emptyList(),
                storageTotalBytes = null,
                storageFreeBytes = null,
                onRemoveDownloads = { ids ->
                    DownloadManager.deleteDownloads(ids)
                    ids.size
                },
                onDownloadSongs = { songs ->
                    DownloadManager.downloadAll(songs)
                    songs.size
                },
                onDownloadPlaylist = { 0 },
                onRemovePlaylistDownloads = { _, _ -> 0 },
                iosSettingsPageContent = { page, _ -> if (page == SettingsPageId.STORAGE) StorageSample() else Text(page.name) },
                formatHistoryMonth = { formatHistoryMonth(it) },
                loginContent = { _, _, _, _ -> Text("Login") },
            )
        }
    }
}

/** A página verdadeira só existe no iPhone: aqui vê-se o desenho com números inventados. */
@Composable
private fun StorageSample() {
    fun mb(value: Int) = value * 1024L * 1024L
    var on by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        StorageContent {
            MelodiaStorageOverview(
                listOf(
                    MelodiaStorageShare(
                        stringResource(Res.string.downloads),
                        stringResource(Res.string.melodia_storage_downloads_hint),
                        mb(412),
                        "",
                    ) {},
                    MelodiaStorageShare(
                        stringResource(Res.string.song_cache),
                        stringResource(Res.string.melodia_storage_songs_hint),
                        mb(168),
                        "",
                    ) {},
                    MelodiaStorageShare(
                        stringResource(Res.string.image_cache),
                        stringResource(Res.string.melodia_storage_images_hint),
                        mb(26),
                        "",
                    ) {},
                ),
                loading = false,
            )
            StorageSection(stringResource(Res.string.downloads)) {
                StorageSettingRow(
                    stringResource(Res.string.downloaded_songs),
                    stringResource(Res.string.library_offline_songs),
                    onClick = {},
                )
                StorageSettingRow(stringResource(Res.string.auto_download_on_like), checked = on, onClick = { on = !on }) {
                    MelodiaSwitch(on, onCheckedChange = null)
                }
            }
            StorageSection(stringResource(Res.string.song_cache)) {
                StorageSliderRow(stringResource(Res.string.max_song_cache_size), "168 MB/1 GB", 3f, {}, 7)
            }
        }
    }
}

private val eventSource = object : java.awt.Component() {}

/** O campo de texto do Compose no PC só aceita letras vindas de um evento KEY_TYPED do AWT. */
private fun typedEvent(char: Char) =
    java.awt.event.KeyEvent(
        eventSource,
        java.awt.event.KeyEvent.KEY_TYPED,
        System.currentTimeMillis(),
        0,
        java.awt.event.KeyEvent.VK_UNDEFINED,
        char,
    )

private class AlwaysResumed : LifecycleOwner {
    override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
}

/** Offscreen phone: GET /shot, /tap?x=&y=, /hold?x=&y=, /drag?x=&y=&x2=&y2=, /type?t=, /enter, /quit. Coordinates are in dp. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
fun runHeadlessPhone(ready: () -> Boolean): Unit =
    runBlocking(Dispatchers.Main) {
        while (!ready()) delay(100)
        val density = System.getenv("MELODIA_DENSITY")?.toFloatOrNull() ?: 2f
        val owner = AlwaysResumed()
        val scene =
            ImageComposeScene(
                width = (PHONE_WIDTH * density).toInt(),
                height = (PHONE_HEIGHT * density).toInt(),
                density = Density(density),
                coroutineContext = coroutineContext,
            ) {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) { PhonePreview() }
            }
        var frame: Image = scene.render(System.nanoTime())
        val main = CoroutineScope(coroutineContext)

        fun send(
            type: PointerEventType,
            x: Float,
            y: Float,
        ) = scene.sendPointerEvent(type, Offset(x * density, y * density), type = PointerType.Touch)

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", CONTROL_PORT), 0)
        server.createContext("/") { exchange ->
            val query =
                exchange.requestURI.query
                    .orEmpty()
                    .split('&')
                    .mapNotNull { part -> part.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
                    .toMap()

            fun coordinate(name: String) = query[name]?.toFloatOrNull() ?: 0f
            val result: ByteArray =
                runCatching {
                    runBlocking(Dispatchers.Main) {
                        val x = coordinate("x")
                        val y = coordinate("y")
                        when (exchange.requestURI.path) {
                            "/shot" -> {
                                frame.encodeToData(EncodedImageFormat.PNG)!!.bytes
                            }

                            "/tap", "/hold" -> {
                                send(PointerEventType.Press, x, y)
                                delay(if (exchange.requestURI.path == "/tap") 60 else 800)
                                send(PointerEventType.Release, x, y)
                                "ok".encodeToByteArray()
                            }

                            // Toca e fotografa a meio da animação, `ms` depois de largar.
                            "/tapshot" -> {
                                send(PointerEventType.Press, x, y)
                                delay(60)
                                send(PointerEventType.Release, x, y)
                                delay(coordinate("ms").toLong())
                                frame.encodeToData(EncodedImageFormat.PNG)!!.bytes
                            }

                            // «dragshot» fotografa com o dedo ainda no ecrã, para se verem os gestos a meio.
                            "/drag", "/dragshot" -> {
                                val x2 = coordinate("x2")
                                val y2 = coordinate("y2")
                                send(PointerEventType.Press, x, y)
                                for (step in 1..20) {
                                    delay(12)
                                    send(PointerEventType.Move, x + (x2 - x) * step / 20, y + (y2 - y) * step / 20)
                                }
                                val held =
                                    if (exchange.requestURI.path == "/dragshot") {
                                        delay(150)
                                        frame.encodeToData(EncodedImageFormat.PNG)!!.bytes
                                    } else {
                                        "ok".encodeToByteArray()
                                    }
                                send(PointerEventType.Release, x2, y2)
                                held
                            }

                            "/type" -> {
                                for (char in query["t"].orEmpty()) {
                                    scene.sendKeyEvent(
                                        KeyEvent(Key.Unknown, KeyEventType.KeyDown, codePoint = char.code, nativeEvent = typedEvent(char)),
                                    )
                                    delay(30)
                                }
                                "ok".encodeToByteArray()
                            }

                            "/enter" -> {
                                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
                                scene.sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
                                "ok".encodeToByteArray()
                            }

                            "/quit" -> {
                                main.launch {
                                    delay(200)
                                    Runtime.getRuntime().halt(0)
                                }
                                "bye".encodeToByteArray()
                            }

                            else -> {
                                "?".encodeToByteArray()
                            }
                        }
                    }
                }.getOrElse { it.stackTraceToString().encodeToByteArray() }
            exchange.sendResponseHeaders(200, result.size.toLong())
            exchange.responseBody.use { it.write(result) }
        }
        server.start()
        println("[phone] http://127.0.0.1:$CONTROL_PORT pronto")
        while (true) {
            frame = scene.render(System.nanoTime())
            delay(16)
        }
    }
