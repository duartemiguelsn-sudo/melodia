package com.metrolist.shared.playlistimport

import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaylistImportMatchTest {
    private fun song(
        title: String,
        artist: String,
    ) = SongItem(id = "$title-$artist", title = title, thumbnail = null, artists = listOf(ArtistTiny(null, artist)), album = null)

    private fun track(
        title: String,
        artist: String,
    ) = PlaylistImportManager.CsvTrack(title, artist, null)

    @Test
    fun matchesTheGuestCreditYouTubeWritesInPortuguese() {
        val expected = song("Discoteca (com Zigarro)", "Basílio Teles")
        val match =
            PlaylistImportManager.bestTrackMatch(
                track("Discoteca (feat. Zigarro)", "Basílio Teles, Zigarro"),
                listOf(song("Discoteca", "Outro Artista"), expected),
            )
        assertEquals(expected, match)
    }

    @Test
    fun ignoresRemasterLabelsButKeepsRemixesApart() {
        val original = song("Let It Be", "The Beatles")
        val remix = song("Let It Be (Club Remix)", "The Beatles")
        assertEquals(
            original,
            PlaylistImportManager.bestTrackMatch(track("Let It Be - 2009 Remaster", "The Beatles"), listOf(remix, original)),
        )
        assertNull(PlaylistImportManager.bestTrackMatch(track("Let It Be", "The Beatles"), listOf(remix)))
    }

    @Test
    fun crowdedTracksSearchFirstByTitleAndMainArtist() {
        assertEquals(
            listOf("Puxa o Lança MC Jvila", "Puxa o Lança (feat. Toledo) MC Jvila, KayBlack, Toledo"),
            PlaylistImportManager.resolutionSearchQueries(
                track("Puxa o Lança (feat. Toledo)", "MC Jvila, KayBlack, Toledo"),
                ImportSourceType.SPOTIFY,
            ),
        )
    }
}
