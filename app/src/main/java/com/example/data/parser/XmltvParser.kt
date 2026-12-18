package com.example.data.parser

import android.util.Xml
import com.example.data.model.EpgProgramEntity
import com.example.data.model.normalizeChannelKey
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

object XmltvParser {

    data class ParseResult(
        val programs: List<EpgProgramEntity>,
        val channelCount: Int,
    )

    fun parse(
        rawStream: InputStream,
        urlHint: String,
        sourceId: String,
        targetChannelIds: Set<String> = emptySet(),
        targetNormalizedNames: Set<String> = emptySet(),
        windowStartMs: Long = System.currentTimeMillis() - 6 * 3600_000L,
        windowEndMs: Long = System.currentTimeMillis() + 48 * 3600_000L,
        maxPrograms: Int = 25_000,
    ): ParseResult {
        val buffered = BufferedInputStream(rawStream, 32 * 1024)
        buffered.mark(4)
        val header = ByteArray(2)
        val readCount = buffered.read(header)
        buffered.reset()
        val isGzip = (readCount == 2 && header[0] == 0x1f.toByte() && header[1] == 0x8b.toByte()) ||
            urlHint.endsWith(".gz", ignoreCase = true)

        val stream = if (isGzip) GZIPInputStream(buffered, 32 * 1024) else buffered

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        val channelNames = HashMap<String, String>(2048)
        val matchedChannelIds = HashSet<String>()
        val programs = ArrayList<EpgProgramEntity>(2048)
        val filterActive = targetChannelIds.isNotEmpty() || targetNormalizedNames.isNotEmpty()

        var eventType = parser.eventType
        var currentTag: String? = null
        var inChannel = false
        var inProgramme = false

        var channelId = ""
        var channelDisplayName = ""

        var progChannel = ""
        var progStart = 0L
        var progStop = 0L
        var progTitle = ""
        var progDesc: String? = null
        var progCategory: String? = null

        val dateFormatWithTz = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
        val dateFormatNoTz = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        try {
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name
                        currentTag = name
                        when (name) {
                            "channel" -> {
                                inChannel = true
                                channelId = parser.getAttributeValue(null, "id").orEmpty().trim()
                                channelDisplayName = ""
                            }

                            "programme" -> {
                                if (programs.size >= maxPrograms) break
                                inProgramme = true
                                progChannel = parser.getAttributeValue(null, "channel").orEmpty().trim()
                                progStart = parseXmltvTime(
                                    parser.getAttributeValue(null, "start"),
                                    dateFormatWithTz,
                                    dateFormatNoTz,
                                )
                                progStop = parseXmltvTime(
                                    parser.getAttributeValue(null, "stop"),
                                    dateFormatWithTz,
                                    dateFormatNoTz,
                                )
                                progTitle = ""
                                progDesc = null
                                progCategory = null
                            }
                        }
                    }

                    XmlPullParser.TEXT -> {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            if (inChannel && currentTag == "display-name" && channelDisplayName.isEmpty()) {
                                channelDisplayName = text
                            } else if (inProgramme) {
                                when (currentTag) {
                                    "title" -> if (progTitle.isEmpty()) progTitle = text
                                    "desc" -> if (progDesc.isNullOrEmpty()) progDesc = text
                                    "category" -> if (progCategory.isNullOrEmpty()) progCategory = text
                                }
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        val name = parser.name
                        when (name) {
                            "channel" -> {
                                if (channelId.isNotEmpty() && channelDisplayName.isNotEmpty()) {
                                    channelNames[channelId] = channelDisplayName
                                }
                                inChannel = false
                            }

                            "programme" -> {
                                if (progTitle.isNotEmpty() && progStart > 0L && progStop > progStart) {
                                    if (progStop >= windowStartMs && progStart <= windowEndMs) {
                                        val display = channelNames[progChannel] ?: progChannel
                                        val normalizedName = normalizeChannelKey(display)
                                        val idLower = progChannel.lowercase()
                                        val baseId = idLower.substringBefore('@')
                                        val matchesTarget = !filterActive ||
                                            idLower in targetChannelIds ||
                                            baseId in targetChannelIds ||
                                            (normalizedName.isNotEmpty() && normalizedName in targetNormalizedNames)

                                        if (matchesTarget) {
                                            matchedChannelIds.add(progChannel)
                                            programs.add(
                                                EpgProgramEntity(
                                                    sourceId = sourceId,
                                                    epgChannelId = progChannel,
                                                    channelDisplayName = display,
                                                    normalizedChannelName = normalizedName,
                                                    title = progTitle,
                                                    description = progDesc,
                                                    category = progCategory,
                                                    startTimeMs = progStart,
                                                    endTimeMs = progStop,
                                                )
                                            )
                                        }
                                    }
                                }
                                inProgramme = false
                            }
                        }
                        currentTag = null
                    }
                }
                eventType = parser.next()
            }
        } finally {
            runCatching { stream.close() }
        }

        return ParseResult(
            programs = programs,
            channelCount = if (matchedChannelIds.isNotEmpty()) matchedChannelIds.size else channelNames.size,
        )
    }

    private fun parseXmltvTime(
        raw: String?,
        withTz: SimpleDateFormat,
        noTz: SimpleDateFormat,
    ): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        return runCatching {
            if (trimmed.contains(' ') && (trimmed.contains('+') || trimmed.lastIndexOf('-') > 8)) {
                withTz.parse(trimmed)?.time ?: 0L
            } else {
                val digits = trimmed.take(14)
                if (digits.length >= 14) noTz.parse(digits)?.time ?: 0L else 0L
            }
        }.getOrDefault(0L)
    }
}
