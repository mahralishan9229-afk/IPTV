package com.example.data.parser

data class ParsedChannel(
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupTitle: String = "General",
    val userAgent: String? = null
)

data class M3uPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String
)

object M3uParser {

    val publicPresets = listOf(
        M3uPreset(
            id = "pk",
            title = "Pakistan Free TV",
            subtitle = "Public FTA channels (iptv-org)",
            url = "https://iptv-org.github.io/iptv/countries/pk.m3u"
        ),
        M3uPreset(
            id = "news",
            title = "World News Live",
            subtitle = "International news streams (iptv-org)",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u"
        ),
        M3uPreset(
            id = "sports",
            title = "Sports Channels",
            subtitle = "Open sports streams (iptv-org)",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u"
        ),
        M3uPreset(
            id = "movies",
            title = "Movies & Cinema",
            subtitle = "Free movie streams (iptv-org)",
            url = "https://iptv-org.github.io/iptv/categories/movies.m3u"
        )
    )

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*"([^"]*)"""")

    fun isValidStreamUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }

    fun parse(content: String): List<ParsedChannel> {
        val results = mutableListOf<ParsedChannel>()
        val lines = content
            .removePrefix("\uFEFF")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String = "General"
        var pendingUserAgent: String? = null

        for (line in lines) {
            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }

                    val commaIdx = findTitleCommaIndex(line)
                    val titleFromComma = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        ""
                    }

                    pendingName = titleFromComma
                        .ifBlank { attrs["tvg-name"].orEmpty() }
                        .ifBlank { "Channel ${results.size + 1}" }

                    val rawLogo = attrs["tvg-logo"].orEmpty()
                    pendingLogo = rawLogo.takeIf { isValidStreamUrl(it) }

                    pendingGroup = attrs["group-title"]
                        ?.split(";")
                        ?.firstOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: "General"

                    pendingUserAgent = attrs["user-agent"]?.takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val option = line.substringAfter(":", "")
                    if (option.startsWith("http-user-agent=", ignoreCase = true)) {
                        pendingUserAgent = option.substringAfter("=").trim().takeIf { it.isNotBlank() }
                    }
                }

                line.startsWith("#") -> {
                    // Skip other directives (#EXTM3U, #EXTGRP, etc.)
                    if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                        val grp = line.substringAfter(":").trim()
                        if (grp.isNotBlank()) pendingGroup = grp
                    }
                }

                isValidStreamUrl(line) -> {
                    val url = line
                    val fallbackName = url.substringAfterLast('/')
                        .substringBefore('?')
                        .ifBlank { "Stream ${results.size + 1}" }

                    results.add(
                        ParsedChannel(
                            name = pendingName ?: fallbackName,
                            streamUrl = url,
                            logoUrl = pendingLogo,
                            groupTitle = pendingGroup,
                            userAgent = pendingUserAgent
                        )
                    )
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = "General"
                    pendingUserAgent = null
                }
            }
        }
        return results
    }

    fun generateM3u(
        channels: List<ParsedChannel>,
        playlistTitle: String? = null
    ): String = buildString {
        appendLine("#EXTM3U")
        val cleanTitle = sanitizeHeader(playlistTitle.orEmpty())
        if (cleanTitle.isNotBlank()) {
            appendLine("#PLAYLIST:$cleanTitle")
        }
        appendLine("# Generated with Ali Shan IPTV")
        channels.forEach { channel ->
            val safeName = sanitizeHeader(channel.name).ifBlank { "Channel" }
            val safeGroup = sanitizeAttr(channel.groupTitle.ifBlank { "General" })
            val attrs = buildString {
                if (!channel.logoUrl.isNullOrBlank() && isValidStreamUrl(channel.logoUrl)) {
                    append(" tvg-logo=\"")
                    append(sanitizeAttr(channel.logoUrl))
                    append("\"")
                }
                append(" group-title=\"")
                append(safeGroup)
                append("\"")
            }
            appendLine("#EXTINF:-1$attrs,$safeName")
            if (!channel.userAgent.isNullOrBlank()) {
                appendLine("#EXTVLCOPT:http-user-agent=${sanitizeHeader(channel.userAgent)}")
            }
            appendLine(channel.streamUrl.trim())
        }
    }

    private fun sanitizeAttr(value: String): String =
        value.replace("\"", "'").replace('\n', ' ').replace('\r', ' ').trim()

    private fun sanitizeHeader(value: String): String =
        value.replace('\n', ' ').replace('\r', ' ').trim()

    private fun findTitleCommaIndex(extInfLine: String): Int {
        var inQuotes = false
        for (i in extInfLine.indices) {
            when (extInfLine[i]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) return i
            }
        }
        return -1
    }
}
