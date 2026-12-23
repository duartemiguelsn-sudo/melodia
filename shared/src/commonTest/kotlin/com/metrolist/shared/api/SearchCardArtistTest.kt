package com.metrolist.shared.api

import com.metrolist.shared.api.YouTubeSearchParser.withCardArtist
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchCardArtistTest {
    private val card = ArtistItem(id = "UCadele", title = "Adele", thumbnail = null)

    private fun song(vararg artists: ArtistTiny) =
        SongItem(id = "s", title = "Don't You Remember", thumbnail = null, artists = artists.toList(), album = null)

    @Test
    fun localizedTypeIsReplacedByTheCardArtist() {
        val fixed = song(ArtistTiny(null, "Música")).withCardArtist(card) as SongItem
        assertEquals(listOf("Adele"), fixed.artists.map { it.name })
    }

    @Test
    fun linkedArtistsAreKept() {
        val kept = song(ArtistTiny("UCother", "Other")).withCardArtist(card) as SongItem
        assertEquals(listOf("Other"), kept.artists.map { it.name })
    }
}
