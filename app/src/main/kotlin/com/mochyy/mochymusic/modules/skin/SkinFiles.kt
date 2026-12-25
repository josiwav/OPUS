// a zip module's pictures and fonts, unpacked into the app's own files so its look works offline

package com.mochyy.mochymusic.modules.skin

import android.content.Context
import android.net.Uri
import com.mochyy.mochymusic.modules.security.ModuleSanitizer
import java.io.File

internal object SkinFiles {

    fun folderFor(context: Context, moduleId: String): File =
        File(context.filesDir, "module_files/" + ModuleSanitizer.safeSegment(moduleId))

    /** unpacks the pictures and fonts under [root], the manifest's folder in the zip; null when nothing was kept */
    fun unpack(context: Context, uri: Uri, moduleId: String, root: String): File? {
        val target = folderFor(context, moduleId)
        val stream = requireNotNull(context.contentResolver.openInputStream(uri))
        return stream.use {
            SkinArchive.install(target, it, root, ::keeps) { file ->
                if (file.extension.lowercase() in Images) {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(file.path, bounds)
                    require(bounds.outWidth > 0 && bounds.outHeight > 0 &&
                        bounds.outWidth.toLong() * bounds.outHeight <= 16_777_216L)
                }
            }
        }
    }

    fun delete(context: Context, moduleId: String) {
        folderFor(context, moduleId).deleteRecursively()
    }

    // pictures, fonts, shaders and safe surface data files only, blocking traversal, backslashes and hidden macos copies
    private fun keeps(path: String): Boolean {
        if ('\\' in path || '\u0000' in path) return false
        val parts = path.split('/')
        if (parts.any { it.isEmpty() || it == "." || it == ".." || it == "__MACOSX" || it.startsWith(".") }) return false
        return path.substringAfterLast('.', "").lowercase() in Kinds
    }

    internal fun exceedsCompressionRatio(written: Long, compressedSize: Long) =
        SkinArchive.exceedsCompressionRatio(written, compressedSize)

    private val Images = setOf("png", "jpg", "jpeg", "webp", "gif")
    internal val SurfaceAssetKinds = setOf("wad", "pk3", "wl6", "wl1", "pak", "rom", "gb", "gbc", "gba", "nes", "sfc", "smc", "ch8", "dat", "bin")
    // eel is an audio module's liveprog scripts; the mixer runs them sandboxed, away from files
    private val Kinds = Images + setOf( "ttf", "otf", "agsl", "sksl", "eel") + SurfaceAssetKinds
}
