package com.example.data.repository

import com.example.data.model.EpgSourceEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistKind

object IptvPresets {

    const val DEFAULT_PLAYLIST_ID = "iptv_org_featured"

    val builtInPlaylists: List<PlaylistEntity> = listOf(
        PlaylistEntity(
            id = "iptv_org_featured",
            name = "iptv-org News & Global",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u",
            description = "Curated international live news streams from iptv-org.github.io — fast launch",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_categories_all",
            name = "iptv-org All Categories",
            url = "https://iptv-org.github.io/iptv/index.category.m3u",
            description = "Full worldwide directory organized by category (News, Movies, Sports, Music…)",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_movies",
            name = "Movies & Cinema",
            url = "https://iptv-org.github.io/iptv/categories/movies.m3u",
            description = "Public movie and classic cinema live streams",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_sports",
            name = "Sports Live",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            description = "Global sports, athletics, and motorsport feeds",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_music",
            name = "Music TV",
            url = "https://iptv-org.github.io/iptv/categories/music.m3u",
            description = "24/7 music videos, concerts, and radio TV streams",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_documentary",
            name = "Documentary",
            url = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            description = "History, nature, wildlife, and investigative docs",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_science",
            name = "Science & Space",
            url = "https://iptv-org.github.io/iptv/categories/science.m3u",
            description = "Space missions, engineering, and science broadcasts",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_entertainment",
            name = "Entertainment",
            url = "https://iptv-org.github.io/iptv/categories/entertainment.m3u",
            description = "Variety, lifestyle, comedy, and general entertainment",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_kids",
            name = "Kids & Animation",
            url = "https://iptv-org.github.io/iptv/categories/kids.m3u",
            description = "Family-friendly cartoons, learning, and kids TV",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "iptv_org_world_index",
            name = "iptv-org Full World",
            url = "https://iptv-org.github.io/iptv/index.m3u",
            description = "Complete public index.m3u from iptv-org.github.io (thousands of channels)",
            kind = PlaylistKind.IPTV_ORG_CATEGORY.name,
            isBuiltIn = true,
        ),
        // Country Packs
        PlaylistEntity(
            id = "country_us",
            name = "United States",
            url = "https://iptv-org.github.io/iptv/countries/us.m3u",
            description = "Publicly available US television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_gb",
            name = "United Kingdom",
            url = "https://iptv-org.github.io/iptv/countries/gb.m3u",
            description = "Publicly available UK television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_in",
            name = "India",
            url = "https://iptv-org.github.io/iptv/countries/in.m3u",
            description = "Publicly available Indian television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_ca",
            name = "Canada",
            url = "https://iptv-org.github.io/iptv/countries/ca.m3u",
            description = "Publicly available Canadian television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_de",
            name = "Germany",
            url = "https://iptv-org.github.io/iptv/countries/de.m3u",
            description = "Publicly available German television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_fr",
            name = "France",
            url = "https://iptv-org.github.io/iptv/countries/fr.m3u",
            description = "Publicly available French television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_jp",
            name = "Japan",
            url = "https://iptv-org.github.io/iptv/countries/jp.m3u",
            description = "Publicly available Japanese television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
        PlaylistEntity(
            id = "country_au",
            name = "Australia",
            url = "https://iptv-org.github.io/iptv/countries/au.m3u",
            description = "Publicly available Australian television channels",
            kind = PlaylistKind.IPTV_ORG_COUNTRY.name,
            isBuiltIn = true,
        ),
    )

    val builtInEpgSources: List<EpgSourceEntity> = listOf(
        EpgSourceEntity(
            id = "epg_us_share",
            name = "United States EPG (epgshare01)",
            url = "https://epgshare01.online/epgshare01/epg_ripper_US1.xml.gz",
            isBuiltIn = true,
        ),
        EpgSourceEntity(
            id = "epg_uk_share",
            name = "United Kingdom EPG (epgshare01)",
            url = "https://epgshare01.online/epgshare01/epg_ripper_UK1.xml.gz",
            isBuiltIn = true,
        ),
        EpgSourceEntity(
            id = "epg_in_share",
            name = "India EPG (epgshare01)",
            url = "https://epgshare01.online/epgshare01/epg_ripper_IN1.xml.gz",
            isBuiltIn = true,
        ),
        EpgSourceEntity(
            id = "epg_ca_share",
            name = "Canada EPG (epgshare01)",
            url = "https://epgshare01.online/epgshare01/epg_ripper_CA1.xml.gz",
            isBuiltIn = true,
        ),
        EpgSourceEntity(
            id = "epg_pluto_us",
            name = "Pluto TV US (i.mjh.nz)",
            url = "https://i.mjh.nz/PlutoTV/us.xml.gz",
            isBuiltIn = true,
        ),
    )
}
