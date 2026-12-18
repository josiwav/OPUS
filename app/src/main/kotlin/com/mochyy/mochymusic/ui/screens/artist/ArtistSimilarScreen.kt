// ArtistSimilarScreen.kt

package com.mochyy.mochymusic.ui.screens.artist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.ui.utils.resize
import com.mochyy.mochymusic.utils.ArtistPageCache
import com.mochyy.mochymusic.viewmodels.ArtistSimilarViewModel
import com.mochyy.mochymusic.viewmodels.artistProfilePhotos

/** "similar to <artist>": the artists around them, the playlists they're on, those artists' songs */
@Composable
fun ArtistSimilarScreen(
    navController: NavController,
    viewModel: ArtistSimilarViewModel = hiltViewModel(),
) {
    val page by viewModel.page.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val deepLoading by viewModel.deepLoading.collectAsState()
    val libraryArtist by viewModel.libraryArtist.collectAsState(initial = null)
    val header = ArtistPageCache.header(viewModel.artistId)
    val artistId = viewModel.artistId
    val appleProfilePhoto by viewModel.appleProfilePhoto.collectAsState()
    val photos = remember(artistId, page, libraryArtist, header, viewModel.picks, appleProfilePhoto) {
        (artistProfilePhotos(artistId, page, libraryArtist?.artist, appleProfilePhoto) + listOfNotNull(
            header?.takeIf { it.id == artistId }?.avatarUrl,
            viewModel.picks?.takeIf { it.artistId == artistId }?.artistThumbnailUrl
                ?.takeUnless { it.contains(".mzstatic.com/") },
        )).filter(String::isNotBlank).map { it.resize(1200, 1200) }.distinct()
    }
    var unavailablePhotos by remember(artistId, photos) { mutableStateOf(emptySet<String>()) }

    SimilarPage(
        navController = navController,
        bandImageUrl = photos.firstOrNull { it !in unavailablePhotos },
        onBandImageError = { url -> unavailablePhotos = unavailablePhotos + url },
        smallLine = "similar to",
        bigLine = header?.name ?: page?.artist?.title ?: viewModel.picks?.artistName.orEmpty(),
        groups = groups,
        deepLoading = deepLoading,
        artistsTitle = "Similar Artist",
    )
}
