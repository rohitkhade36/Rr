package com.example.data.parser

import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.CategoryMeta
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.ChannelMeta
import com.example.data.model.CountryMeta
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStreamReader

class IptvOrgApiClient(private val httpClient: OkHttpClient) {

    companion object {
        const val BASE_API_URL = "https://iptv-org.github.io/api"
        const val COUNTRIES_URL = "$BASE_API_URL/countries.json"
        const val CATEGORIES_URL = "$BASE_API_URL/categories.json"
        const val CHANNELS_URL = "$BASE_API_URL/channels.json"
        const val GUIDES_URL = "$BASE_API_URL/guides.json"
    }

    fun fetchCountries(): Map<String, CountryMeta> {
        val result = HashMap<String, CountryMeta>(260)
        executeStream(COUNTRIES_URL) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var code = ""
                var name = ""
                var flag = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "code" -> code = readNullableString(reader).orEmpty()
                        "name" -> name = readNullableString(reader).orEmpty()
                        "flag" -> flag = readNullableString(reader).orEmpty()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (code.isNotBlank()) {
                    result[code.uppercase()] = CountryMeta(code.uppercase(), name, flag)
                }
            }
            reader.endArray()
        }
        return result
    }

    fun fetchCategories(): List<CategoryMeta> {
        val result = ArrayList<CategoryMeta>(32)
        executeStream(CATEGORIES_URL) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var id = ""
                var name = ""
                var desc = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = readNullableString(reader).orEmpty()
                        "name" -> name = readNullableString(reader).orEmpty()
                        "description" -> desc = readNullableString(reader).orEmpty()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isNotBlank()) {
                    result.add(CategoryMeta(id, name.ifBlank { id }, desc))
                }
            }
            reader.endArray()
        }
        return result
    }

    fun fetchChannelsMeta(neededIds: Set<String> = emptySet()): Map<String, ChannelMeta> {
        val result = HashMap<String, ChannelMeta>(2048)
        executeStream(CHANNELS_URL) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var id = ""
                var name = ""
                var country: String? = null
                var network: String? = null
                var website: String? = null
                var isNsfw = false
                var closed: String? = null
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "id" -> id = readNullableString(reader).orEmpty()
                        "name" -> name = readNullableString(reader).orEmpty()
                        "country" -> country = readNullableString(reader)
                        "network" -> network = readNullableString(reader)
                        "website" -> website = readNullableString(reader)
                        "is_nsfw" -> isNsfw = readBoolean(reader)
                        "closed" -> closed = readNullableString(reader)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                if (id.isNotBlank() && (neededIds.isEmpty() || id in neededIds)) {
                    result[id] = ChannelMeta(
                        id = id,
                        name = name,
                        country = country?.uppercase(),
                        network = network,
                        website = website,
                        isNsfw = isNsfw,
                        isClosed = !closed.isNullOrBlank(),
                    )
                }
            }
            reader.endArray()
        }
        return result
    }

    fun fetchGuideRefs(neededChannelIds: Set<String>): List<ChannelGuideRefEntity> {
        val result = ArrayList<ChannelGuideRefEntity>(1024)
        var counter = 0
        executeStream(GUIDES_URL) { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                var channel: String? = null
                var site = ""
                var siteId = ""
                var siteName = ""
                var lang = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "channel" -> channel = readNullableString(reader)
                        "site" -> site = readNullableString(reader).orEmpty()
                        "site_id" -> siteId = readNullableString(reader).orEmpty()
                        "site_name" -> siteName = readNullableString(reader).orEmpty()
                        "lang" -> lang = readNullableString(reader).orEmpty()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                val ch = channel?.takeIf { it.isNotBlank() } ?: continue
                if (neededChannelIds.isEmpty() || ch in neededChannelIds || ch.substringBefore('@') in neededChannelIds) {
                    if (result.size < 4000) {
                        result.add(
                            ChannelGuideRefEntity(
                                id = "${ch}_${site}_${counter++}",
                                channelId = ch,
                                site = site,
                                siteId = siteId,
                                siteName = siteName.ifBlank { ch },
                                lang = lang.ifBlank { "en" },
                            )
                        )
                    }
                }
            }
            reader.endArray()
        }
        return result
    }

    private inline fun executeStream(url: String, block: (JsonReader) -> Unit) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SignalTV-Android/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $url")
            val body = response.body ?: throw IOException("Empty response for $url")
            JsonReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use(block)
        }
    }

    private fun readNullableString(reader: JsonReader): String? {
        return if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            null
        } else {
            reader.nextString()
        }
    }

    private fun readBoolean(reader: JsonReader): Boolean {
        return if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            false
        } else {
            reader.nextBoolean()
        }
    }
}
