// Version 1.28 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.data

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.flashchip.flashgallery.model.RecentFileItem
import com.flashchip.flashgallery.model.RecentFileType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class RecentRepository(private val context: Context) {

    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "dng", "avif")
    private val videoExts = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v", "ts")
    private val audioExts = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "amr", "3ga", "wma", "mid")
    private val docExts = setOf(
        "pdf", "txt", "log", "md", "csv", "ini", "conf",
        "xml", "json", "html", "htm", "css", "js", "yaml", "yml",
        "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf",
        "epub", "mobi", "fb2", "cbr", "cbz"
    )
    private val ignoredExts = setOf(
        "tmp", "temp", "part", "crdownload", "nomedia", "bak", "db", "db-wal", "db-shm",
        "crypt", "crypt12", "crypt14", "crypt15", "thumb", "thumbnails", "exo", "chck", "pending"
    )

    suspend fun scanRecentFiles(limit: Int = 250): List<RecentFileItem> = withContext(Dispatchers.IO) {
        val candidateFiles = LinkedHashMap<String, File>()

        fun addCandidate(file: File) {
            if (!file.exists() || !file.isFile) return
            val name = file.name
            if (name.startsWith(".") || name.startsWith(".trashed") || name.startsWith(".pending")) return
            val ext = file.extension.lowercase(Locale.ROOT)
            if (ext in ignoredExts) return
            if (file.length() <= 0L) return
            val abs = file.absolutePath
            if (abs.contains("/.thumbnails/", ignoreCase = true) ||
                abs.contains("/cache/", ignoreCase = true) ||
                abs.contains("/Android/data/", ignoreCase = true) ||
                abs.contains("/Android/obb/", ignoreCase = true) ||
                abs.contains("/WhatsApp/Databases", ignoreCase = true) ||
                abs.contains("/WhatsApp/Backups", ignoreCase = true) ||
                abs.contains("/.Statuses", ignoreCase = true)
            ) return

            try {
                candidateFiles[file.canonicalPath] = file
            } catch (_: Exception) {
                candidateFiles[abs] = file
            }
        }

        // 1. Consulta ultrarrápida a MediaStore ordenada por fecha descendente
        queryMediaStoreRecent(limit) { file -> addCandidate(file) }

        // 2. Escaneo directo en carpetas clave de entrada (WhatsApp, WhatsApp Business, Telegram, Download, Recordings, etc.)
        val extStorage = Environment.getExternalStorageDirectory()
        if (extStorage != null && extStorage.exists()) {
            val priorityDirs = listOf(
                File(extStorage, "Download"),
                File(extStorage, "Downloads"),
                File(extStorage, "Documents"),
                File(extStorage, "DCIM"),
                File(extStorage, "Pictures"),
                File(extStorage, "Movies"),
                File(extStorage, "Music"),
                File(extStorage, "Recordings"),
                File(extStorage, "Bluetooth"),
                File(extStorage, "Telegram"),
                File(extStorage, "WhatsApp/Media"),
                File(extStorage, "Android/media/com.whatsapp/WhatsApp/Media"),
                File(extStorage, "Android/media/com.whatsapp.w4b/WhatsApp Business/Media"),
                File(extStorage, "Android/media/org.telegram.messenger/Telegram")
            )
            val visitedDirs = HashSet<String>()
            for (dir in priorityDirs) {
                if (dir.exists() && dir.isDirectory) {
                    scanDirFast(dir, visitedDirs, depth = 0, maxDepth = 4) { file ->
                        addCandidate(file)
                    }
                }
            }
        }

        // 3. Ordenar del más nuevo al más antiguo y quedarnos con el top [limit]
        val sortedTop = candidateFiles.values
            .sortedByDescending { it.lastModified() }
            .take(limit)

        sortedTop.mapNotNull { file ->
            try {
                val ext = file.extension.lowercase(Locale.ROOT)
                val type = resolveFileType(ext)
                val mime = resolveMimeType(ext, type)
                val uri = try {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } catch (_: Exception) {
                    Uri.fromFile(file)
                }
                val sizeBytes = file.length()
                RecentFileItem(
                    file = file,
                    name = file.name,
                    path = file.absolutePath,
                    parentFolderName = file.parentFile?.name ?: "Raíz",
                    extension = ext,
                    sizeBytes = sizeBytes,
                    sizeFormatted = formatFileSize(sizeBytes),
                    lastModified = file.lastModified(),
                    fileType = type,
                    mimeType = mime,
                    uri = uri
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun queryMediaStoreRecent(limit: Int, onFileFound: (File) -> Unit) {
        try {
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.SIZE
            )
            val selection = "${MediaStore.Files.FileColumns.SIZE} > 0"
            val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

            context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { cursor ->
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                var count = 0
                while (cursor.moveToNext() && count < limit * 2) {
                    if (dataCol != -1) {
                        val path = cursor.getString(dataCol)
                        if (!path.isNullOrBlank()) {
                            onFileFound(File(path))
                            count++
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun scanDirFast(
        dir: File,
        visited: MutableSet<String>,
        depth: Int,
        maxDepth: Int,
        onFileFound: (File) -> Unit
    ) {
        if (depth > maxDepth) return
        val key = try { dir.canonicalPath } catch (_: Exception) { dir.absolutePath }
        if (!visited.add(key)) return

        val name = dir.name
        if (name.startsWith(".") || name.equals("Sent", ignoreCase = true) ||
            name.equals("Private", ignoreCase = true) || name.equals("cache", ignoreCase = true)
        ) {
            return
        }

        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                scanDirFast(child, visited, depth + 1, maxDepth, onFileFound)
            } else if (child.isFile) {
                onFileFound(child)
            }
        }
    }

    private fun resolveFileType(ext: String): RecentFileType {
        return when {
            ext in imageExts -> RecentFileType.IMAGE
            ext in videoExts -> RecentFileType.VIDEO
            ext in audioExts -> RecentFileType.AUDIO
            ext == "apk" -> RecentFileType.APK
            ext in docExts -> RecentFileType.DOCUMENT
            else -> RecentFileType.OTHER
        }
    }

    private fun resolveMimeType(ext: String, type: RecentFileType): String {
        if (ext == "opus") return "audio/ogg"
        if (ext == "apk") return "application/vnd.android.package-archive"
        val mapMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!mapMime.isNullOrBlank()) return mapMime
        return when (type) {
            RecentFileType.IMAGE -> "image/*"
            RecentFileType.VIDEO -> "video/*"
            RecentFileType.AUDIO -> "audio/*"
            RecentFileType.APK -> "application/vnd.android.package-archive"
            RecentFileType.DOCUMENT -> "application/*"
            else -> "*/*"
        }
    }

    fun openExternal(item: RecentFileItem) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(item.uri, item.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir ${item.name}"))
        } catch (_: Exception) {
            Toast.makeText(context, "No hay aplicación instalada para abrir este archivo", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun deleteFile(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val deleted = file.delete()
            if (deleted) {
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            }
            deleted
        } catch (_: Exception) {
            false
        }
    }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_073_741_824 -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
            bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            bytes >= 1024 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
