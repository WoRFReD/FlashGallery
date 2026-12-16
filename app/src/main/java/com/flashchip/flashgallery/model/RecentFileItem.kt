// Version 1.28 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.model

import android.net.Uri
import java.io.File

enum class RecentFileType(val title: String) {
    ALL("Todo"),
    IMAGE("Fotos"),
    VIDEO("Vídeos"),
    AUDIO("Audios"),
    DOCUMENT("Docs"),
    APK("APKs"),
    OTHER("Otros")
}

data class RecentFileItem(
    val file: File,
    val name: String,
    val path: String,
    val parentFolderName: String,
    val extension: String,
    val sizeBytes: Long,
    val sizeFormatted: String,
    val lastModified: Long,
    val fileType: RecentFileType,
    val mimeType: String,
    val uri: Uri
)
