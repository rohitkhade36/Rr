package com.example.data.parser

import com.example.data.model.ChannelEntity
import com.example.data.model.normalizeChannelKey
import java.io.BufferedReader
import java.io.Reader
import java.security.MessageDigest

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val qualityRegex = Regex("""\((\d{3,4}p|4K|UHD|FHD|HD|SD)\)""", RegexOption.IGNORE_CASE)
    private val bracketTagRegex = Regex("""\[([^\]]+)]""")
    private val countrySuffixRegex = Regex("""\.([a-z]{2})(?:@.*)?$""", RegexOption.IGNORE_CASE)

    fun parse(
        reader: Reader,
        playlistId: String,
        defaultGroup: String = "General",
        maxChannels: Int = 6000,
    ): List<ChannelEntity> {
        val buffered = if (reader is BufferedReader) reader else BufferedReader(reader, 16 * 1024)
        val channels = ArrayList<ChannelEntity>(512)
        val seenUrls = HashSet<String>()

        var pendingName = ""
        var pendingTvgId = ""
        var pendingLogo: String? = null
        var pendingGroup = defaultGroup
        var pendingChno = 0
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null
        var hasExtInf = false
        var autoNumber = 1

        buffered.forEachLine { rawLine ->
            if (channels.size >= maxChannels) return@forEachLine
            val line = rawLine.trim()
            if (line.isEmpty() || line == "#EXTM3U") return@forEachLine

            when {
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    hasExtInf = true
                    val commaIndex = findMetadataComma(line)
                    val headerPart = if (commaIndex > 0) line.substring(0, commaIndex) else line
                    val rawTitle = if (commaIndex > 0) line.substring(commaIndex + 1).trim() else ""

                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(headerPart).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }

                    pendingTvgId = attrs["tvg-id"].orEmpty()
                    val tvgName = attrs["tvg-name"].orEmpty()
                    pendingName = rawTitle.ifBlank { tvgName.ifBlank { "Live Channel $autoNumber" } }
                    pendingLogo = attrs["tvg-logo"]?.takeIf { it.startsWith("http", ignoreCase = true) }
                    pendingGroup = attrs["group-title"]
                        ?.split(';')
                        ?.firstOrNull()
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?.replaceFirstChar { it.uppercase() }
                        ?: defaultGroup
                    pendingChno = attrs["tvg-chno"]?.toIntOrNull() ?: 0
                    pendingUserAgent = attrs["http-user-agent"]?.takeIf { it.isNotBlank() }
                        ?: attrs["user-agent"]?.takeIf { it.isNotBlank() }
                    pendingReferrer = attrs["http-referrer"]?.takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(':', "")
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                            pendingUserAgent = opt.substringAfter('=').trim().takeIf { it.isNotBlank() }
                        }
                        opt.startsWith("http-referrer=", ignoreCase = true) -> {
                            pendingReferrer = opt.substringAfter('=').trim().takeIf { it.isNotBlank() }
                        }
                    }
                }

                line.startsWith("#") -> {
                    // Skip comments / #EXTGRP / #KODIPROP
                    if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                        val grp = line.substringAfter(':').trim()
                        if (grp.isNotBlank()) pendingGroup = grp
                    }
                }

                hasExtInf && (line.startsWith("http://", true) || line.startsWith("https://", true) || line.startsWith("rtsp://", true)) -> {
                    if (seenUrls.add(line)) {
                        val quality = qualityRegex.find(pendingName)?.groupValues?.get(1)?.uppercase()
                        val tags = bracketTagRegex.findAll(pendingName).map { it.groupValues[1].lowercase() }.toList()
                        val isGeoBlocked = tags.any { it.contains("geo-blocked") || it.contains("geoblocked") }
                        val isNot247 = tags.any { it.contains("not 24/7") }

                        val displayName = pendingName
                            .replace(qualityRegex, "")
                            .replace(bracketTagRegex, "")
                            .replace(Regex("""\s{2,}"""), " ")
                            .trim()
                            .ifBlank { pendingName }

                        val countryCode = countrySuffixRegex.find(pendingTvgId)?.groupValues?.get(1)?.uppercase()
                        val uniqueId = shortHash("$playlistId|$line")
                        val number = if (pendingChno > 0) pendingChno else autoNumber

                        channels.add(
                            ChannelEntity(
                                id = uniqueId,
                                playlistId = playlistId,
                                tvgId = pendingTvgId,
                                name = displayName,
                                normalizedName = normalizeChannelKey(displayName),
                                streamUrl = line,
                                logoUrl = pendingLogo,
                                groupTitle = pendingGroup,
                                countryCode = countryCode,
                                quality = quality,
                                channelNumber = number,
                                userAgent = pendingUserAgent,
                                referrer = pendingReferrer,
                                isGeoBlocked = isGeoBlocked,
                                isNot247 = isNot247,
                            )
                        )
                        autoNumber++
                    }
                    hasExtInf = false
                    pendingName = ""
                    pendingTvgId = ""
                    pendingLogo = null
                    pendingGroup = defaultGroup
                    pendingChno = 0
                    pendingUserAgent = null
                    pendingReferrer = null
                }
            }
        }

        return channels
    }

    private fun findMetadataComma(line: String): Int {
        var inQuotes = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') inQuotes = !inQuotes
            else if (c == ',' && !inQuotes) return i
        }
        return line.lastIndexOf(',')
    }

    private fun shortHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return buildString(20) {
            for (i in 0 until 10) {
                append("%02x".format(digest[i]))
            }
        }
    }
}
