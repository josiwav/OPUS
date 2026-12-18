package com.mochyy.mochymusic.utils

import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.ui.utils.resize
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.pages.ArtistPage
import com.music.innertube.pages.artistCreditKey
import com.music.innertube.pages.isYouTubeArtistProfileId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ArtistImageResolver {
    private val client by lazy {
        OkHttpClient.Builder()
            .dispatcher(AppProxy.dispatcher)
            .connectionPool(AppProxy.connectionPool)
            .callTimeout(8, TimeUnit.SECONDS)
            .build()
    }
    private data class Photo(val url: String?, val timestamp: Long)
    private val applePhotos = ConcurrentHashMap<Pair<String, Set<String>>, Photo>()

    suspend fun resolveThumbnail(artist: ArtistEntity): String? {
        if (artist.isLocal || artist.isPrivatelyOwnedArtist) return null
        return resolveAppleProfilePhoto(artist.name) ?: artist.id.takeIf { it.isYouTubeArtistProfileId() }
            ?.let { YouTube.artist(it).getOrNull() }
            ?.let { it.profilePhotoUrl ?: it.artist.thumbnail }
            ?.resize(544, 544)
    }

    suspend fun resolveAppleProfilePhoto(name: String, page: ArtistPage?): String? =
        resolveAppleProfilePhoto(name, page?.sections.orEmpty().flatMap { it.items }.filterIsInstance<AlbumItem>().map { it.title })

    suspend fun resolveAppleProfilePhoto(name: String, albumTitles: List<String> = emptyList()): String? = withContext(Dispatchers.IO) {
        val nameKey = name.artistCreditKey()
        if (nameKey.isBlank()) return@withContext null
        val albums = albumTitles.map { it.artistCreditKey() }.filter(String::isNotBlank).toSet()
        val key = nameKey to albums
        val now = System.currentTimeMillis()
        applePhotos[key]?.let { cached ->
            val ttl = if (cached.url == null) TimeUnit.MINUTES.toMillis(5) else TimeUnit.HOURS.toMillis(12)
            if (now - cached.timestamp < ttl) return@withContext cached.url
        }
        val url = runCatching { fetchAppleArtistProfile(name, nameKey, albums) }.getOrNull()
        applePhotos[key] = Photo(url, now)
        url
    }

    private fun fetchAppleArtistProfile(name: String, nameKey: String, albums: Set<String>): String? {
        val encoded = URLEncoder.encode(name, Charsets.UTF_8.name())
        val search = Request.Builder()
            .url("https://itunes.apple.com/search?term=$encoded&media=music&entity=musicArtist&limit=15")
            .build()
        val candidates = client.newCall(search).execute().use { response ->
            if (!response.isSuccessful) return null
            val results = JSONObject(response.body?.string() ?: return null).optJSONArray("results") ?: return null
            (0 until results.length()).mapNotNull { index ->
                val record = results.optJSONObject(index) ?: return@mapNotNull null
                if (record.optString("wrapperType") != "artist" ||
                    record.optString("artistName").artistCreditKey() != nameKey
                ) return@mapNotNull null
                val id = record.optLong("artistId").takeIf { it > 0 }?.toString() ?: return@mapNotNull null
                id to record.optString("artistLinkUrl").toHttpUrlOrNull()
            }.distinctBy { it.first }
        }
        if (candidates.size > 3 || (candidates.size > 1 && albums.isEmpty())) return null
        return candidates.mapNotNull { (id, profile) ->
            fetchProfilePhoto(id, profile, nameKey, if (candidates.size > 1) albums else emptySet())
        }.singleOrNull()
    }

    private fun fetchProfilePhoto(
        id: String,
        profile: HttpUrl?,
        nameKey: String,
        corroboratingAlbums: Set<String>,
    ): String? {
        if (profile == null || profile.host !in setOf("music.apple.com", "itunes.apple.com") ||
            !profile.isHttps || "artist" !in profile.pathSegments || profile.pathSegments.last() != id
        ) return null
        val request = Request.Builder()
            .url(profile.newBuilder().host("music.apple.com").query(null).build())
            .header("User-Agent", "Mozilla/5.0")
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful || response.request.url.host != "music.apple.com" ||
                response.request.url.pathSegments.last() != id
            ) return null
            artistPhotoFromApplePage(response.body?.string() ?: return null, id, nameKey, corroboratingAlbums)
        }
    }

    private val serverData = Regex("""<script\b[^>]*\bid="serialized-server-data"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)

    internal fun artistPhotoFromApplePage(
        html: String,
        id: String,
        nameKey: String,
        corroboratingAlbums: Set<String> = emptySet(),
    ): String? {
        val data = serverData.find(html)?.groupValues?.get(1) ?: return null
        val pages = JSONObject(data).optJSONArray("data") ?: return null
        for (pageIndex in 0 until pages.length()) {
            val page = pages.optJSONObject(pageIndex) ?: continue
            val intent = page.optJSONObject("intent")?.optJSONObject("contentDescriptor") ?: continue
            if (intent.optString("kind") != "artist" ||
                intent.optJSONObject("identifiers")?.optString("storeAdamID") != id
            ) continue
            val sections = page.optJSONObject("data")?.optJSONArray("sections") ?: continue
            if (corroboratingAlbums.isNotEmpty() && corroboratingAlbums.intersect(profileAlbumTitles(sections)).isEmpty()) continue
            for (index in 0 until sections.length()) {
                val section = sections.optJSONObject(index) ?: continue
                if (section.optString("itemKind") != "artistDetailHeader") continue
                val header = section.optJSONArray("items")?.optJSONObject(0) ?: continue
                if (header.optString("id") != id || header.optString("title").artistCreditKey() != nameKey) continue
                val artwork = header.optJSONObject("circleArtwork") ?: continue
                val template = artwork.optJSONObject("dictionary")?.optString("url") ?: continue
                val crop = artwork.optString("cropStyle").takeIf { it.matches(Regex("[a-z]{2}")) } ?: "bb"
                val url = template.replace("{w}", "1200").replace("{h}", "1200")
                    .replace("{c}", crop).replace("{f}", "jpg").toHttpUrlOrNull() ?: continue
                if (url.isHttps && url.host.endsWith(".mzstatic.com")) return url.toString()
            }
        }
        return null
    }

    private fun profileAlbumTitles(sections: JSONArray): Set<String> = buildSet {
        for (index in 0 until sections.length()) {
            val section = sections.optJSONObject(index) ?: continue
            if (".marker.Albums-" !in section.optString("id")) continue
            val items = section.optJSONArray("items") ?: continue
            for (itemIndex in 0 until items.length()) {
                val item = items.optJSONObject(itemIndex) ?: continue
                if (item.optJSONObject("contentDescriptor")?.optString("kind") != "album") continue
                val title = item.optJSONArray("titleLinks")?.optJSONObject(0)?.optString("title")
                if (!title.isNullOrBlank()) add(title.artistCreditKey())
            }
        }
    }
}
