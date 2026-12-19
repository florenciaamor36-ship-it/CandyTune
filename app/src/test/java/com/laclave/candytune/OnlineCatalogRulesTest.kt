package com.laclave.candytune

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineCatalogRulesTest {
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

    @Test fun searchUrlsSupportTrendingAndSearchPaging() {
        assertTrue(OnlineCatalogRules.audiusSearchUrl("ambient", 2).contains("query=ambient"))
        assertTrue(OnlineCatalogRules.audiusSearchUrl("ambient", 2).contains("offset=20"))
        assertTrue(OnlineCatalogRules.audiusSearchUrl("", 1).contains("/tracks/trending"))
        assertEquals("", OnlineCatalogRules.genreClause("Nicolas Falcon"))
        assertTrue(OnlineCatalogRules.genreClause("electrónica").contains("subject:electronic"))
    }
}
