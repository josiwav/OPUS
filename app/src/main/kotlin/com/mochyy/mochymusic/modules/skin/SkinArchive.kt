package com.mochyy.mochymusic.modules.skin

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Stage beside the live directory so an incomplete read cannot replace a working skin. */
internal object SkinArchive {
    @Synchronized
    fun install(target: File, stream: InputStream, root: String, keep: (String) -> Boolean, validate: (File) -> Unit): File? {
        val parent = requireNotNull(target.parentFile)
        parent.mkdirs()
        val backup = File(parent, ".previous-${target.name}")
        val stage = File(parent, ".stage-${target.name}")
        if (backup.exists()) {
            if (target.exists()) require(backup.deleteRecursively()) else require(backup.renameTo(target))
        }
        require(stage.deleteRecursively() && stage.mkdir())
        try {
            val count = extract(stage, stream, root, keep, validate)
            if (target.exists() && !target.renameTo(backup)) throw IOException("Cannot save current skin")
            if (count > 0 && !stage.renameTo(target)) {
                if (backup.exists()) backup.renameTo(target)
                throw IOException("Cannot activate skin")
            }
            backup.deleteRecursively()
            return target.takeIf { count > 0 }
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun extract(dir: File, stream: InputStream, root: String, keep: (String) -> Boolean, validate: (File) -> Unit): Int {
        val buffer = ByteArray(16384)
        val prefix = dir.canonicalPath + File.separator
        var entries = 0
        var kept = 0
        var total = 0L
        var assets = 0L
        ZipInputStream(stream.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(++entries <= 4096)
                val name = entry.name
                val relative = name.removePrefix(root)
                val file = if (!entry.isDirectory && name.startsWith(root) && keep(relative)) {
                    val candidate = File(dir, relative)
                    require(++kept <= 200 && candidate.canonicalPath.startsWith(prefix) && !candidate.exists())
                    candidate.parentFile?.mkdirs()
                    candidate
                } else null
                var size = 0L
                file?.outputStream().use { out ->
                    while (true) {
                        val n = zip.read(buffer)
                        if (n < 0) break
                        size += n
                        total += n
                        // Also bound the work of draining entries we do not install.
                        require(total <= 128L * 1024 * 1024)
                        if (out != null) {
                            assets += n
                            require(size <= 24L * 1024 * 1024 && assets <= 48L * 1024 * 1024)
                            out.write(buffer, 0, n)
                        }
                    }
                }
                if (file != null) {
                    require(size > 0 && !exceedsCompressionRatio(size, entry.compressedSize))
                    validate(file)
                }
            }
        }
        require(entries > 0)
        return kept
    }

    fun exceedsCompressionRatio(written: Long, compressedSize: Long) =
        compressedSize > 0 && written > 1024L * 1024 && written > compressedSize * 100
}
