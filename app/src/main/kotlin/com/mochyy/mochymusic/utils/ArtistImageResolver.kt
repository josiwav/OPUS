package com.mochyy.mochymusic.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.YTItem
import com.music.innertube.pages.ArtistPage
import com.music.innertube.pages.artistAliasKey
import com.music.innertube.pages.isYouTubeArtistProfileId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import android.util.Log
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ArtistImageResolver {
    enum class Source { Apple, YouTube, Local, None }
    enum class Reason { Verified, NoProfile, NoPortrait, Ambiguous, Unconfirmed, Network, Parse, Decode, Offline }
    data class Portrait(val url: String?, val source: Source, val reason: Reason, val appleId: String? = null) {
        val transient get() = reason in setOf(Reason.Network, Reason.Parse, Reason.Decode, Reason.Offline)
    }

    private data class Profile(val id: String, val url: String?, val albums: Set<String>)
    private data class Decision(val portrait: Portrait, val expires: Long, val evaluatedCatalogue: Boolean)
    private data class VerifiedPhoto(val portrait: Portrait, val refreshAfter: Long)
    private class UnexpectedProfile : IOException()
    private const val RETRY_MS = 30_000L
    private val client by lazy {
        OkHttpClient.Builder().dispatcher(AppProxy.dispatcher).connectionPool(AppProxy.connectionPool)
            .callTimeout(7, TimeUnit.SECONDS).build()
    }
    private val permits = Semaphore(3)
    private val active = Array(48) { Mutex() }
    private val cache = android.util.LruCache<String, Decision>(192)
    private lateinit var context: Context
    private lateinit var verified: SharedPreferences

    fun initialize(application: Context) {
        context = application.applicationContext
        verified = context.getSharedPreferences("opus_verified_artist_portraits", Context.MODE_PRIVATE)
    }

    suspend fun resolveThumbnail(artist: ArtistEntity): String? =
        resolve(artist.id, artist.name, artist.thumbnailUrl).url

    fun rememberedApplePhoto(id: String?): String? =
        id?.takeIf { ::verified.isInitialized && it.isYouTubeArtistProfileId() }
            ?.let(::readVerified)?.portrait?.url

    suspend fun resolve(
        id: String,
        name: String,
        fallback: String?,
        page: ArtistPage? = null,
    ): Portrait {
        if (!id.isYouTubeArtistProfileId()) {
            val image = fallback?.takeUnless { it.isBlank() || it.contains(".mzstatic.com/") }
            return Portrait(image, if (image == null) Source.None else Source.Local, Reason.Unconfirmed)
        }
        val mutex = active[(id.hashCode() and Int.MAX_VALUE) % active.size]
        return mutex.withLock {
            val now = System.currentTimeMillis()
            val stored = cache.get(id)?.takeIf { it.expires > now }
            if (stored != null && (stored.portrait.url != null || fallback == null) &&
                (stored.portrait.reason != Reason.Unconfirmed || page == null || stored.evaluatedCatalogue)
            ) {
                log(id, stored.portrait, "memory")
                return@withLock stored.portrait
            }

            permits.withPermit {
                var knownPage = page?.takeIf { it.artist.id == id } ?: ArtistPageCache.page(id)
                val saved = readVerified(id)
                var apple = if (OfflineMode.isOn) Portrait(null, Source.None, Reason.Offline) else {
                    try {
                        if (saved != null) {
                            if (saved.refreshAfter > now) saved.portrait
                            else {
                                val appleId = requireNotNull(saved.portrait.appleId)
                                withContext(Dispatchers.IO) {
                                    loadProfile(appleId, "https://music.apple.com/us/artist/$appleId").portrait()
                                }
                            }
                        } else {
                            val matches = withContext(Dispatchers.IO) { search(name) }
                            if (matches.isEmpty()) Portrait(null, Source.None, Reason.NoProfile) else {
                                if (knownPage == null) {
                                    knownPage = YouTube.artist(id).getOrNull()
                                    if (knownPage == null) throw IOException("Artist catalogue unavailable")
                                }
                                val albums = knownPage.sections.flatMap { it.items }.filterIsInstance<AlbumItem>()
                                    .filter { album -> album.artists.orEmpty().any { credit -> credit.id == id } }
                                    .map { albumKey(it.title) }.filter(String::isNotBlank).toSet()
                                selectProfile(matches, albums)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: UnexpectedProfile) {
                        Portrait(null, Source.None, Reason.Parse)
                    } catch (_: org.json.JSONException) {
                        Portrait(null, Source.None, Reason.Parse)
                    } catch (_: IOException) {
                        Portrait(null, Source.None, Reason.Network)
                    }
                }
                if (apple.url != null && (saved == null || saved.refreshAfter <= now)) {
                    val request = ImageRequest.Builder(context).data(apple.url).size(192).build()
                    if (context.imageLoader.execute(request) is SuccessResult) {
                        writeVerified(id, apple, now)
                    } else {
                        apple = Portrait(null, Source.None, Reason.Decode)
                    }
                }
                if (apple.reason == Reason.NoPortrait && saved != null) verified.edit().remove(id).apply()
                if (apple.transient && saved != null) apple = saved.portrait.copy(reason = apple.reason)
                if (apple.url == null && knownPage == null && !OfflineMode.isOn &&
                    (fallback == null || !isYouTubePortrait(fallback))
                ) {
                    knownPage = YouTube.artist(id).getOrNull()
                }
                val youtube = sequenceOf(knownPage?.profilePhotoUrl, knownPage?.artist?.thumbnail, fallback)
                    .filterNotNull().firstOrNull(::isYouTubePortrait)
                val result = if (apple.url != null) apple else
                    Portrait(youtube, if (youtube == null) Source.None else Source.YouTube, apple.reason)
                val ttl = when {
                    result.transient -> RETRY_MS
                    result.source == Source.Apple -> (readVerified(id)?.refreshAfter ?: now) - now
                    else -> TimeUnit.MINUTES.toMillis(15)
                }
                cache.put(id, Decision(result, now + ttl, knownPage != null))
                log(id, result, if (saved == null) "resolved" else "disk")
                result
            }
        }
    }

    private fun readVerified(id: String): VerifiedPhoto? =
        verified.getString(id, null)?.split('|', limit = 3)?.takeIf {
            it.size == 3 && it[0].toLongOrNull() != null && it[1].isNotEmpty() &&
                it[1].all(Char::isDigit) && isApplePortrait(it[2])
        }?.let { VerifiedPhoto(Portrait(it[2], Source.Apple, Reason.Verified, it[1]), it[0].toLong()) }

    private fun writeVerified(id: String, portrait: Portrait, now: Long) {
        val expires = now + TimeUnit.HOURS.toMillis(12)
        verified.edit().putString(id, "$expires|${portrait.appleId}|${portrait.url}").apply()
    }

    private fun log(id: String, portrait: Portrait, cache: String) {
        if (Log.isLoggable("ArtistPortrait", Log.DEBUG)) {
            Log.i("ArtistPortrait", "artist=$id source=${portrait.source} reason=${portrait.reason} cache=$cache")
        }
    }

    private fun search(name: String): Map<String, String> {
        val encoded = URLEncoder.encode(name, Charsets.UTF_8.name())
        val request = Request.Builder()
            .url("https://itunes.apple.com/search?term=$encoded&media=music&entity=musicArtist&limit=15").build()
        val result = JSONObject(read(request)).getJSONArray("results")
        return buildMap {
            for (i in 0 until result.length()) {
                val row = result.optJSONObject(i) ?: continue
                if (row.optString("wrapperType") != "artist" || row.optString("artistName").artistAliasKey() != name.artistAliasKey()) continue
                val id = row.optLong("artistId").takeIf { it > 0 }?.toString() ?: continue
                val url = row.optString("artistLinkUrl").toHttpUrlOrNull() ?: continue
                if (url.isHttps && url.host in setOf("music.apple.com", "itunes.apple.com") &&
                    "artist" in url.pathSegments && url.pathSegments.last() == id
                ) put(id, url.newBuilder().host("music.apple.com").query(null).build().toString())
            }
        }
    }

    private suspend fun selectProfile(candidates: Map<String, String>, albums: Set<String>): Portrait {
        if (albums.isEmpty()) return Portrait(null, Source.None, Reason.Unconfirmed)
        val profiles = candidates.entries.chunked(3).flatMap { batch ->
            coroutineScope {
                batch.map { (id, url) ->
                    async(Dispatchers.IO) { loadProfile(id, url) }
                }.awaitAll()
            }
        }
        val matches = profiles.filter { profile ->
            profile.albums.intersect(albums).let { shared -> shared.size >= 2 || shared.any { it.length > 10 } }
        }
        val profile = matches.singleOrNull()
            ?: return Portrait(null, Source.None, if (matches.size > 1) Reason.Ambiguous else Reason.Unconfirmed)
        return profile.portrait()
    }

    private fun Profile.portrait() = if (url == null) Portrait(null, Source.None, Reason.NoPortrait, id)
        else Portrait(url, Source.Apple, Reason.Verified, id)

    private fun loadProfile(id: String, url: String) =
        parseProfile(read(Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()), id)

    private fun read(request: Request): String = client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("Apple HTTP ${response.code}")
        response.body?.string() ?: throw UnexpectedProfile()
    }

    private val serverData = Regex("""<script\b[^>]*\bid="serialized-server-data"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)

    private fun parseProfile(html: String, id: String): Profile {
        val data = serverData.find(html)?.groupValues?.get(1) ?: throw UnexpectedProfile()
        val pages = JSONObject(data).getJSONArray("data")
        for (pageIndex in 0 until pages.length()) {
            val page = pages.optJSONObject(pageIndex) ?: continue
            val intent = page.optJSONObject("intent")?.optJSONObject("contentDescriptor") ?: continue
            if (intent.optString("kind") != "artist" ||
                intent.optJSONObject("identifiers")?.optString("storeAdamID") != id
            ) continue
            val sections = page.optJSONObject("data")?.getJSONArray("sections") ?: throw UnexpectedProfile()
            for (index in 0 until sections.length()) {
                val section = sections.optJSONObject(index) ?: continue
                if (section.optString("itemKind") != "artistDetailHeader") continue
                val header = section.optJSONArray("items")?.optJSONObject(0) ?: continue
                if (header.optString("id") != id) continue
                val artwork = header.optJSONObject("circleArtwork")
                val crop = artwork?.optString("cropStyle")?.takeIf { it.matches(Regex("[a-z]{2}")) } ?: "bb"
                val url = artwork?.optJSONObject("dictionary")?.optString("url")
                    ?.replace("{w}", "1200")?.replace("{h}", "1200")?.replace("{c}", crop)?.replace("{f}", "jpg")
                    ?.takeIf(::isApplePortrait)
                if (artwork != null && url == null) throw UnexpectedProfile()
                return Profile(id, url, profileAlbumTitles(sections))
            }
        }
        throw UnexpectedProfile()
    }

    private fun profileAlbumTitles(sections: JSONArray): Set<String> = buildSet {
        for (index in 0 until sections.length()) {
            val section = sections.optJSONObject(index) ?: continue
            val sectionId = section.optString("id")
            if (".marker.Albums-" !in sectionId && ".marker.ArtistSingles-" !in sectionId) continue
            val items = section.optJSONArray("items") ?: continue
            for (itemIndex in 0 until items.length()) {
                val item = items.optJSONObject(itemIndex) ?: continue
                if (item.optJSONObject("contentDescriptor")?.optString("kind") != "album") continue
                val title = item.optJSONArray("titleLinks")?.optJSONObject(0)?.optString("title")
                if (!title.isNullOrBlank()) add(albumKey(title))
            }
        }
    }

    private fun albumKey(name: String): String = name.artistAliasKey().removeSuffix(" - single").removeSuffix(" - ep")
    private fun isApplePortrait(url: String): Boolean = url.toHttpUrlOrNull()?.let {
        it.isHttps && it.host.endsWith(".mzstatic.com") && it.encodedPath.startsWith("/image/thumb/")
    } == true

    private fun isYouTubePortrait(url: String): Boolean = url.toHttpUrlOrNull()?.let {
        it.isHttps && (it.host == "yt3.ggpht.com" || it.host.endsWith(".googleusercontent.com"))
    } == true
}

/** Only the current artist's completed decision can update its image. */
@Composable
fun rememberArtistPortrait(id: String?, name: String, fallback: String?, page: ArtistPage? = null): String? {
    val context = LocalContext.current
    return key(id, name) {
        val state = produceState(ArtistImageResolver.rememberedApplePhoto(id), context, page, fallback) {
            if (id.isNullOrBlank() || name.isBlank()) return@produceState
            var result = ArtistImageResolver.resolve(id, name, fallback, page)
            value = result.url
            if (result.transient) {
                delay(31_000)
                result = ArtistImageResolver.resolve(id, name, fallback, page)
                value = result.url
            }
        }
        state.value
    }
}

@Composable
fun YTItem.displayArtwork(): String? =
    when (this) {
        is ArtistItem -> rememberArtistPortrait(id, title, thumbnail)
        is com.music.innertube.models.SongItem ->
            com.mochyy.mochymusic.models.rememberRecordingArtwork(id, album?.id, thumbnail)
        else -> thumbnail
    }
