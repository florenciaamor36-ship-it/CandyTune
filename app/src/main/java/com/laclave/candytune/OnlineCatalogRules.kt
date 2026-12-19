package com.laclave.candytune

/** Pure helpers for query construction and metadata filtering; no network access. */
object OnlineCatalogRules {
    fun audiusSearchUrl(query: String, page: Int = 1): String {
        val offset = (page.coerceAtLeast(1) - 1) * 20
        val clean = query.trim().take(100)
        return if (clean.isBlank()) "https://api.audius.co/v1/tracks/trending?limit=20&offset=$offset"
        else "https://api.audius.co/v1/tracks/search?query=${java.net.URLEncoder.encode(clean, "UTF-8")}&limit=20&offset=$offset"
    }

    fun audiusStream(trackId: String): String? =
        trackId.takeIf { it.isNotBlank() && it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' } }
            ?.let { "https://api.audius.co/v1/tracks/$it/stream" }

    fun audiusPlayable(trackable: Boolean, available: Boolean, trackId: String): Boolean =
        trackable && available && trackId.isNotBlank() && trackId.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    fun cccSearchUrl(query: String, page: Int = 1): String {
        val clean = query.trim().take(100)
        val path = if (clean.isBlank()) "https://media.ccc.de/public/events/recent" else "https://media.ccc.de/public/events/search?q=${java.net.URLEncoder.encode(clean, "UTF-8")}"
        return "$path&page=${page.coerceAtLeast(1)}"
    }

    fun cccAudio(mimeType: String, recordingUrl: String, licenseUrl: String?): Boolean =
        mimeType.lowercase(java.util.Locale.ROOT).startsWith("audio/") &&
            recordingUrl.startsWith("https://") && licenseUrl?.let { allowsLicense(it) } == true

    fun peerTubeSearchUrl(instance: String, query: String, page: Int = 1): String? {
        val host = instance.trim().removeSuffix("/")
        if (!host.startsWith("https://") || host.substringAfter("https://").contains("/")) return null
        val clean = query.trim().take(100)
        return "$host/api/v1/search/videos?search=${java.net.URLEncoder.encode(clean, "UTF-8")}&count=10&start=${(page.coerceAtLeast(1) - 1) * 10}&nsfw=false"
    }

    fun peerTubeAudioOnly(licenceId: Int, hasAudio: Boolean, hasVideo: Boolean, fileUrl: String): Boolean =
        licenceId in setOf(1, 2, 7) && hasAudio && !hasVideo && fileUrl.startsWith("https://")

    fun cccLicense(description: String): String? {
        val match = Regex("https?://creativecommons\\.org/(?:licenses/(?:by-sa|by)/(?:3\\.0|4\\.0)|publicdomain/zero/1\\.0)/?", RegexOption.IGNORE_CASE)
            .find(description) ?: return null
        return match.value.lowercase(java.util.Locale.ROOT).trimEnd('/') + "/"
    }
    val allowedLicenses = setOf(
        "http://creativecommons.org/licenses/by/4.0/", "https://creativecommons.org/licenses/by/4.0/",
        "http://creativecommons.org/licenses/by-sa/4.0/", "https://creativecommons.org/licenses/by-sa/4.0/",
        "http://creativecommons.org/licenses/by/3.0/", "https://creativecommons.org/licenses/by/3.0/",
        "http://creativecommons.org/licenses/by-sa/3.0/", "https://creativecommons.org/licenses/by-sa/3.0/",
        "http://creativecommons.org/publicdomain/zero/1.0/", "https://creativecommons.org/publicdomain/zero/1.0/"
    )

    fun allowsLicense(value: String): Boolean = value.trim().lowercase(java.util.Locale.ROOT) in allowedLicenses

    fun isAllowedAudio(collections: List<String>, mediaType: String, license: String): Boolean =
        mediaType.equals("audio", ignoreCase = true) &&
            collections.any { it.equals("netlabels", ignoreCase = true) } &&
            allowsLicense(license)

    fun isPlayableMp3(filename: String, format: String): Boolean =
        '/' !in filename && filename.lowercase(java.util.Locale.ROOT).endsWith(".mp3") &&
            (format.lowercase(java.util.Locale.ROOT).contains("mp3") || format.lowercase(java.util.Locale.ROOT).contains("mpeg"))

    fun genreClause(query: String): String {
        val normalized = query.lowercase(java.util.Locale.ROOT)
        val genres = when {
            "electr" in normalized -> listOf("electronic", "ambient", "techno", "house")
            "rock" in normalized -> listOf("rock", "metal", "alternative")
            "jazz" in normalized -> listOf("jazz", "blues")
            "clásic" in normalized || "classic" in normalized -> listOf("classical", "orchestra")
            "pop" in normalized -> listOf("pop", "electropop", "indie-pop")
            else -> emptyList()
        }
        return if (genres.isEmpty()) "" else genres.joinToString(" OR ", " AND (", ")") { "subject:$it" }
    }
}
