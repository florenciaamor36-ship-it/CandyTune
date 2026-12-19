package com.laclave.candytune

/** Pure helpers for query construction and metadata filtering; no network access. */
object OnlineCatalogRules {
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
