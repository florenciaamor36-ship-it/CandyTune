package com.laclave.candytune

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.net.InetAddress
import java.net.UnknownHostException
import org.junit.Test

class OnlineCatalogRulesTest {
    @Test fun dnsUsesHttpsFallbackOnlyWhenSystemDnsFails() {
        val expected = InetAddress.getByName("203.0.113.9")
        var fallbackCalls = 0
        val result = lookupWithFallback(
            "catalog.example",
            { _ -> listOf(expected) },
            { _ -> fallbackCalls++; emptyList() }
        )
        assertEquals(listOf(expected), result)
        assertEquals(0, fallbackCalls)
    }

    @Test fun dnsFallbackRecoversUnknownHost() {
        val expected = InetAddress.getByName("203.0.113.10")
        val result = lookupWithFallback(
            "catalog.example",
            { throw UnknownHostException("system DNS down") },
            { listOf(expected) }
        )
        assertEquals(listOf(expected), result)
    }

    @Test fun dnsFallbackFailureKeepsBothCauses() {
        val result = try {
            lookupWithFallback(
                "catalog.example",
                { throw UnknownHostException("system DNS down") },
                { throw java.io.IOException("DoH blocked") }
            )
            null
        } catch (e: UnknownHostException) { e }
        assertTrue(result?.message.orEmpty().contains("catalog.example"))
        assertEquals(1, result?.cause?.suppressed?.size)
    }

    @Test fun licenseAndArchiveFiltersRejectRestrictedCatalogItems() {
        assertTrue(OnlineCatalogRules.isAllowedAudio(listOf("netlabels"), "audio", "http://creativecommons.org/licenses/by/3.0/"))
        assertFalse(OnlineCatalogRules.isAllowedAudio(listOf("netlabels"), "audio", "https://creativecommons.org/licenses/by-nc/4.0/"))
        assertFalse(OnlineCatalogRules.isAllowedAudio(listOf("opensource_audio"), "audio", "https://creativecommons.org/licenses/by/4.0/"))
        assertFalse(OnlineCatalogRules.isAllowedAudio(listOf("netlabels"), "movies", "https://creativecommons.org/licenses/by/4.0/"))
    }

    @Test fun mp3AndAudiusChecksAreStrict() {
        assertTrue(OnlineCatalogRules.isPlayableMp3("track.mp3", "MP3"))
        assertFalse(OnlineCatalogRules.isPlayableMp3("album/track.mp3", "MP3"))
        assertFalse(OnlineCatalogRules.audiusPlayable(true, true, ""))
        assertFalse(OnlineCatalogRules.audiusPlayable(false, true, "id123"))
        assertTrue(OnlineCatalogRules.audiusPlayable(true, true, "mWB22"))
    }

    @Test fun mediaCccRequiresDeclaredLicenseAndAudioUrl() {
        val license = OnlineCatalogRules.cccLicense("Licensed to the public under https://creativecommons.org/licenses/by-sa/4.0/")
        assertEquals("https://creativecommons.org/licenses/by-sa/4.0/", license)
        assertTrue(OnlineCatalogRules.cccAudio("audio/mpeg", "https://cdn.media.ccc.de/audio.mp3", license))
        assertFalse(OnlineCatalogRules.cccAudio("video/mp4", "https://cdn.media.ccc.de/video.mp4", license))
        assertFalse(OnlineCatalogRules.cccAudio("audio/mpeg", "http://example.com/track.mp3", license))
        assertFalse(OnlineCatalogRules.cccAudio("audio/mpeg", "https://cdn.media.ccc.de/audio.mp3", null))
        assertEquals(null, OnlineCatalogRules.cccLicense("CC license not specified"))
    }

    @Test fun playbackQueueRejectsMetadataCardsAndOtherEngines() {
        assertTrue(OnlineCatalogRules.isPlayableQueueItem(SearchKind.TRACK, "Audius", "Audius"))
        assertFalse(OnlineCatalogRules.isPlayableQueueItem(SearchKind.ALBUM, "YouTube Music", "YouTube Music"))
        assertFalse(OnlineCatalogRules.isPlayableQueueItem(SearchKind.TRACK, "YouTube", "Audius"))
    }

    @Test fun searchKindsOnlyUseEnginesThatReturnThatEntityType() {
        assertTrue(OnlineCatalogRules.supportsSearchKind("YouTube Music", SearchKind.ARTIST))
        assertTrue(OnlineCatalogRules.supportsSearchKind("YouTube", SearchKind.ARTIST))
        assertTrue(OnlineCatalogRules.supportsSearchKind("YouTube Music", SearchKind.ALBUM))
        assertTrue(OnlineCatalogRules.supportsSearchKind("YouTube", SearchKind.VIDEO))
        assertFalse(OnlineCatalogRules.supportsSearchKind("Audius", SearchKind.ALBUM))
        assertFalse(OnlineCatalogRules.supportsSearchKind("media.ccc.de", SearchKind.ARTIST))
        assertFalse(OnlineCatalogRules.supportsSearchKind("SoundCloud", SearchKind.VIDEO))
        assertFalse(OnlineCatalogRules.supportsSearchKind("Bandcamp", SearchKind.TRACK))
    }

    @Test fun relevancePrioritizesExactTitleThenArtistAndDropsUnrelated() {
        assertTrue(OnlineCatalogRules.relevanceScore("cumbia drive", "Cumbia Drive", "DJ Uno") > OnlineCatalogRules.relevanceScore("cumbia drive", "Cumbia Drive Remix", "DJ Dos"))
        assertTrue(OnlineCatalogRules.relevanceScore("cumbia drive", "Automatico Remix", "Cumbia Drive") > 0)
        assertEquals(0, OnlineCatalogRules.relevanceScore("cumbia drive", "Cumbia Live", "Random Band"))
        assertEquals(0, OnlineCatalogRules.relevanceScore("cumbia drive", "Heavy Metal Live", "Random Band"))
        assertEquals(OnlineCatalogRules.dedupeKey(SearchKind.TRACK, "Mi Tema", "Artista"), OnlineCatalogRules.dedupeKey(SearchKind.TRACK, "Mi Tema", "Artista"))
    }

    @Test fun selectedEngineExcludesArchiveAndUnknownEngines() {
        val engines = SearchEngines.all
        assertTrue(engines.contains("YouTube Music"))
        assertTrue(engines.contains("SoundCloud"))
        assertTrue(engines.contains("PeerTube"))
        assertFalse(engines.contains("Audius"))
        assertFalse(engines.contains("media.ccc.de"))
        assertFalse(engines.contains("Bandcamp"))
        assertFalse(engines.contains("Internet Archive"))
    }

    @Test fun peerTubeRequiresHttpsAudioOnlyAndPermittedLicense() {
        assertTrue(OnlineCatalogRules.peerTubeAudioOnly(1, true, false, "https://cdn.example/audio.mp4"))
        assertTrue(OnlineCatalogRules.peerTubeAudioOnly(2, true, false, "https://cdn.example/audio.mp4"))
        assertTrue(OnlineCatalogRules.peerTubeAudioOnly(7, true, false, "https://cdn.example/audio.mp4"))
        assertFalse(OnlineCatalogRules.peerTubeAudioOnly(9, true, false, "https://cdn.example/audio.mp4"))
        assertFalse(OnlineCatalogRules.peerTubeAudioOnly(1, true, true, "https://cdn.example/video.mp4"))
        assertFalse(OnlineCatalogRules.peerTubeAudioOnly(1, true, false, "http://cdn.example/audio.mp4"))
        assertTrue(OnlineCatalogRules.peerTubeSearchUrl("https://peertube.tv", "music", 2)!!.contains("start=10"))
        assertEquals(null, OnlineCatalogRules.peerTubeSearchUrl("https://bad.example/path", "music"))
    }

    @Test fun searchUrlsSupportTrendingAndSearchPaging() {
        assertTrue(OnlineCatalogRules.audiusSearchUrl("ambient", 2).contains("query=ambient"))
        assertTrue(OnlineCatalogRules.audiusSearchUrl("ambient", 2).contains("offset=20"))
        assertTrue(OnlineCatalogRules.audiusSearchUrl("", 1).contains("/tracks/trending"))
        assertEquals("", OnlineCatalogRules.genreClause("Nicolas Falcon"))
        assertTrue(OnlineCatalogRules.genreClause("electrónica").contains("subject:electronic"))
    }
}
