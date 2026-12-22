package com.gunturaa.pocketcare.core

import android.os.Environment
import android.webkit.MimeTypeMap
import com.gunturaa.pocketcare.data.ScannedFile
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.data.StorageScanResult
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

class StorageScanner {

    fun scanStorage(nowMs: Long = System.currentTimeMillis()): StorageScanResult {
        val started = System.currentTimeMillis()
        val root = Environment.getExternalStorageDirectory()
        if (!root.exists() || !root.canRead()) {
            return StorageScanResult(emptyList(), 0, 0L)
        }

        val collected = mutableListOf<ScannedFile>()
        val sizeBuckets = hashMapOf<Long, MutableList<File>>()
        var scannedCount = 0

        val scanRoots = listOf(
            File(root, "Download"),
            File(root, "Documents"),
            File(root, "DCIM"),
            File(root, "Pictures"),
            File(root, "Movies"),
            File(root, "WhatsApp/Media"),
            File(root, "Android/media/com.whatsapp/WhatsApp/Media")
        ).filter { it.exists() && it.canRead() }

        val sevenDaysAgo = nowMs - 7L * 24L * 60L * 60L * 1000L

        for (dir in scanRoots) {
            walkSafe(dir, maxDepth = 6) { file ->
                scannedCount++
                val size = file.length()
                if (size <= 0L) return@walkSafe

                val pathLower = file.absolutePath.lowercase()
                val nameLower = file.name.lowercase()

                if (size >= MIN_DUPLICATE_SIZE && size <= MAX_HASH_FILE_SIZE) {
                    sizeBuckets.getOrPut(size) { mutableListOf() }.add(file)
                }

                val category = when {
                    nameLower.endsWith(".apk") -> StorageCategory.APK
                    (pathLower.contains("screenshots") || nameLower.startsWith("screenshot")) &&
                        file.lastModified() < sevenDaysAgo -> StorageCategory.SCREENSHOT
                    pathLower.contains("whatsapp/media") && size >= WHATSAPP_MIN_SIZE -> StorageCategory.WHATSAPP
                    size >= LARGE_FILE_THRESHOLD -> StorageCategory.LARGE
                    else -> null
                }

                if (category != null) {
                    collected += file.toScanned(category)
                }
            }
        }

        // Two-stage duplicate check: hash only files that share an identical byte size.
        val existingPaths = collected.map { it.path }.toHashSet()
        for ((_, candidates) in sizeBuckets) {
            if (candidates.size < 2) continue
            val seenHashes = hashSetOf<String>()
            for (file in candidates.sortedBy { it.lastModified() }) {
                val hash = quickSha256(file) ?: continue
                if (!seenHashes.add(hash) && existingPaths.add(file.absolutePath)) {
                    collected += file.toScanned(StorageCategory.DUPLICATE)
                }
            }
        }

        val sorted = collected.sortedByDescending { it.sizeBytes }
        return StorageScanResult(
            files = sorted,
            scannedCount = scannedCount,
            durationMs = (System.currentTimeMillis() - started).coerceAtLeast(1L)
        )
    }

    fun deleteFiles(paths: Collection<String>): Pair<Int, Long> {
        var deletedCount = 0
        var freedBytes = 0L
        for (path in paths) {
            val file = File(path)
            if (file.exists() && file.isFile) {
                val len = file.length()
                if (file.delete()) {
                    deletedCount++
                    freedBytes += len
                }
            }
        }
        return deletedCount to freedBytes
    }

    private fun walkSafe(dir: File, maxDepth: Int, onFile: (File) -> Unit) {
        if (maxDepth < 0) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.name.startsWith(".")) continue
            if (child.isDirectory) {
                walkSafe(child, maxDepth - 1, onFile)
            } else if (child.isFile) {
                onFile(child)
            }
        }
    }

    private fun quickSha256(file: File): String? {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            FileInputStream(file).use { input ->
                var read = input.read(buffer)
                while (read != -1) {
                    md.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun File.toScanned(category: StorageCategory): ScannedFile {
        val ext = extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        return ScannedFile(
            path = absolutePath,
            name = name,
            sizeBytes = length(),
            lastModifiedMs = lastModified(),
            category = category,
            mimeType = mime
        )
    }

    companion object {
        const val LARGE_FILE_THRESHOLD = 20L * 1024L * 1024L
        const val WHATSAPP_MIN_SIZE = 2L * 1024L * 1024L
        const val MIN_DUPLICATE_SIZE = 256L * 1024L
        const val MAX_HASH_FILE_SIZE = 40L * 1024L * 1024L
    }
}
