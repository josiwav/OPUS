package com.mochyy.mochymusic.automix

import android.content.Context
import android.os.Build
import android.os.Process
import com.mochyy.mochymusic.utils.OfflineMode
import com.music.bitchord.playback.smart.BeatTracker
import com.music.bitchord.playback.smart.VocalTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/** The original BitChord checkpoints, pinned to their published files and downloaded only for AutoMix. */
internal class AutomixModels(context: Context) {
    private data class Model(val name: String, val size: Long, val sha256: String)

    private val beat = Model(
        BeatTracker.MODEL_ASSET, 23_138_816,
        "7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd",
    )
    private val vocal = Model(
        VocalTracker.MODEL_ASSET, 9_054_206,
        "a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb",
    )
    private val directory = File(context.filesDir, "bit-chord-automix-models")
    private val downloadLock = Mutex()
    private val verificationLock = Mutex()
    private val client by lazy { OkHttpClient.Builder().callTimeout(90, TimeUnit.SECONDS).build() }
    private val runtimeSupported = if (Process.is64Bit()) {
        Build.SUPPORTED_64_BIT_ABIS.firstOrNull() in setOf("arm64-v8a", "x86_64")
    } else {
        Build.SUPPORTED_32_BIT_ABIS.firstOrNull() == "armeabi-v7a"
    }
    @Volatile private var verified: Set<String> = emptySet()
    private var inspected = false
    private var nextAttemptAt = 0L

    val beatPath: String get() = File(directory, beat.name).absolutePath
    val vocalPath: String get() = File(directory, vocal.name).absolutePath
    val hasBeat: Boolean get() = beat.name in verified
    val hasVocal: Boolean get() = vocal.name in verified

    suspend fun verifyInstalled() = withContext(Dispatchers.IO) {
        if (!runtimeSupported) return@withContext
        verificationLock.withLock {
            if (inspected) return@withLock
            verified = listOf(beat, vocal).filter { model ->
                val target = File(directory, model.name)
                target.isFile && target.length() == model.size &&
                    runCatching { sha256(target) == model.sha256 }.getOrDefault(false)
            }.mapTo(mutableSetOf()) { it.name }
            inspected = true
        }
    }

    suspend fun prepare() = withContext(Dispatchers.IO) {
        if (!runtimeSupported) return@withContext
        verifyInstalled()
        downloadLock.withLock {
            val now = android.os.SystemClock.elapsedRealtime()
            if ((hasBeat && hasVocal) || OfflineMode.isOn || now < nextAttemptAt) return@withLock
            if (!directory.isDirectory && !directory.mkdirs()) return@withLock
            for (model in listOf(beat, vocal)) {
                coroutineContext.ensureActive()
                if (model.name in verified) continue
                if (download(model, File(directory, model.name))) verified += model.name
            }
            if (!hasBeat || !hasVocal) nextAttemptAt = now + 120_000
        }
    }

    private suspend fun download(model: Model, target: File): Boolean {
        val temporary = File(directory, "${model.name}.part")
        return try {
            val url = "https://github.com/TeamBitChord/BitChord/releases/download/v1.12/model_${model.name}"
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return false
                val digest = MessageDigest.getInstance("SHA-256")
                var length = 0L
                response.body.byteStream().use { input ->
                    temporary.outputStream().buffered().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            if (OfflineMode.isOn) return false
                            val read = input.read(buffer)
                            if (read < 0) break
                            length += read
                            if (length > model.size) return false
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                }
                length == model.size && digest.digest().hex() == model.sha256 && temporary.renameTo(target)
            }
        } catch (error: java.io.IOException) {
            android.util.Log.w("OpusAutoMix", "Model unavailable: ${model.name}", error)
            false
        } finally {
            temporary.delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().hex()
    }

    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }
}
