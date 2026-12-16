// Version 1.28 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flashchip.flashgallery.data.ApkRepository
import com.flashchip.flashgallery.data.DocRepository
import com.flashchip.flashgallery.data.MediaRepository
import com.flashchip.flashgallery.data.OtaRepository
import com.flashchip.flashgallery.data.RecentRepository
import com.flashchip.flashgallery.model.ApkItem
import com.flashchip.flashgallery.model.AppFolder
import com.flashchip.flashgallery.model.DocCategory
import com.flashchip.flashgallery.model.DocItem
import com.flashchip.flashgallery.model.ExifMetadata
import com.flashchip.flashgallery.model.GalleryItem
import com.flashchip.flashgallery.model.MediaItem
import com.flashchip.flashgallery.model.OtaReleaseInfo
import com.flashchip.flashgallery.model.RecentFileItem
import com.flashchip.flashgallery.model.RecentFileType
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val currentTab: Int = 0, // 0: Fotos, 1: Recientes, 2: APKs, 3: Documentos
    val hasStoragePermission: Boolean = false,
    val hasAllFilesPermission: Boolean = false,

    // Photos
    val photoViewMode: Int = 0, // 0: Cronológico Todo, 1: De tus apps
    val timelineItems: List<GalleryItem> = emptyList(),
    val appFolders: List<AppFolder> = emptyList(),
    val selectedAppFolder: AppFolder? = null,
    val gridColumns: Int = 3,
    val selectedMediaIds: Set<Long> = emptySet(),
    val lastSelectedMediaId: Long? = null,
    val isSelectionMode: Boolean = false,
    val activeViewerItem: MediaItem? = null,
    val viewerMediaList: List<MediaItem> = emptyList(),
    val viewerInitialIndex: Int = 0,
    val activeExifMetadata: ExifMetadata? = null,
    val isExifSheetVisible: Boolean = false,
    val isLoadingMedia: Boolean = false,
    val isMoveFolderDialogVisible: Boolean = false,
    val pendingGenericFilesToMove: List<File> = emptyList(),
    val moveDialogTitle: String = "",
    val availableFolders: List<File> = emptyList(),
    val isDeleteSelectedMediaDialogVisible: Boolean = false,

    // Recents (Todos los archivos nuevos del móvil)
    val recentList: List<RecentFileItem> = emptyList(),
    val selectedRecentType: RecentFileType = RecentFileType.ALL,
    val recentSearchQuery: String = "",
    val isLoadingRecents: Boolean = false,
    val recentToDelete: RecentFileItem? = null,
    val isDeleteRecentDialogVisible: Boolean = false,
    val activeAudioItem: RecentFileItem? = null,

    // APKs
    val apkList: List<ApkItem> = emptyList(),
    val apkToDelete: ApkItem? = null,
    val isDeleteApkDialogVisible: Boolean = false,
    val postInstallApk: ApkItem? = null,
    val isLoadingApks: Boolean = false,

    // Documents
    val docList: List<DocItem> = emptyList(),
    val selectedDocCategory: DocCategory = DocCategory.ALL,
    val docSearchQuery: String = "",
    val docToDelete: DocItem? = null,
    val isDeleteDocDialogVisible: Boolean = false,
    val isLoadingDocs: Boolean = false,
    val activePdfDoc: DocItem? = null,
    val activeCodeDoc: DocItem? = null,
    val activeOfficeDoc: DocItem? = null,

    // OTA Updates (GitHub Releases)
    val otaReleaseInfo: OtaReleaseInfo? = null,
    val isOtaDialogVisible: Boolean = false,
    val isOtaDownloading: Boolean = false,
    val otaDownloadProgress: Float = 0f,
    val otaDownloadedBytes: Long = 0L,
    val otaTotalBytes: Long = 0L,
    val isCheckingOta: Boolean = false,

    // General
    val isAboutDialogVisible: Boolean = false,
    val totalPhotosCount: Int = 0,
    val totalVideosCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaRepository = MediaRepository(application)
    private val apkRepository = ApkRepository(application)
    private val docRepository = DocRepository(application)
    private val recentRepository = RecentRepository(application)
    private val otaRepository = OtaRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun setPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasStoragePermission = granted) }
        if (granted) {
            refreshAll()
        }
    }

    fun setAllFilesPermissionGranted(granted: Boolean) {
        val previous = _uiState.value.hasAllFilesPermission
        _uiState.update { it.copy(hasAllFilesPermission = granted) }
        // Si el usuario acaba de conceder el permiso de acceso a archivos, refrescamos Recientes, APKs y Docs
        if (granted && !previous) {
            loadRecents()
            loadApks()
            loadDocs()
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(currentTab = index) }
        when (index) {
            0 -> if (_uiState.value.timelineItems.isEmpty()) loadMedia()
            1 -> loadRecents()
            2 -> if (_uiState.value.apkList.isEmpty()) loadApks()
            3 -> if (_uiState.value.docList.isEmpty()) loadDocs()
        }
    }

    fun refreshAll() {
        loadMedia()
        loadRecents()
        loadApks()
        loadDocs()
        checkForUpdates(manual = false)
    }

    // --- Media / Fotos ---
    fun loadMedia() {
        viewModelScope.launch {
            if (_uiState.value.timelineItems.isEmpty()) {
                _uiState.update { it.copy(isLoadingMedia = true) }
            }
            try {
                // Carga progresiva: el primer lote aparece de inmediato en <30ms
                val (timeline, folders) = mediaRepository.loadMediaProgressive { fastTimeline, fastFolders ->
                    if (_uiState.value.timelineItems.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                timelineItems = fastTimeline,
                                appFolders = fastFolders,
                                isLoadingMedia = false
                            )
                        }
                    }
                }
                var photoCount = 0
                var videoCount = 0
                for (item in timeline) {
                    if (item is GalleryItem.Media) {
                        if (item.item.isVideo) videoCount++ else photoCount++
                    }
                }
                _uiState.update {
                    it.copy(
                        timelineItems = timeline,
                        appFolders = folders,
                        totalPhotosCount = photoCount,
                        totalVideosCount = videoCount,
                        isLoadingMedia = false
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoadingMedia = false) }
            }
        }
    }

    fun setPhotoViewMode(mode: Int) {
        _uiState.update { it.copy(photoViewMode = mode, selectedAppFolder = null) }
    }

    fun openAppFolder(folder: AppFolder?) {
        _uiState.update { it.copy(selectedAppFolder = folder) }
    }

    fun toggleGridColumns() {
        _uiState.update {
            val next = if (it.gridColumns == 3) 5 else 3
            it.copy(gridColumns = next)
        }
    }

    fun toggleSelectMedia(item: MediaItem) {
        _uiState.update { state ->
            val set = state.selectedMediaIds.toMutableSet()
            val newAnchor: Long?
            if (set.contains(item.id)) {
                set.remove(item.id)
                newAnchor = if (state.lastSelectedMediaId == item.id) {
                    set.lastOrNull()
                } else {
                    state.lastSelectedMediaId
                }
            } else {
                set.add(item.id)
                newAnchor = item.id
            }
            state.copy(
                selectedMediaIds = set,
                lastSelectedMediaId = if (set.isNotEmpty()) newAnchor else null,
                isSelectionMode = set.isNotEmpty()
            )
        }
    }

    /**
     * Selección por rango ("Desde aquí hasta allí" / Shift-Click táctil)
     * Selecciona todos los elementos existentes entre el último elemento seleccionado (ancla)
     * y el elemento de destino [targetItem].
     * @return El número de elementos seleccionados en el rango.
     */
    fun selectMediaRangeTo(targetItem: MediaItem): Int {
        var rangeCount = 0
        _uiState.update { state ->
            val currentList: List<MediaItem> = if (state.selectedAppFolder != null) {
                state.selectedAppFolder.items
            } else {
                state.timelineItems.filterIsInstance<GalleryItem.Media>().map { it.item }
            }

            val targetIndex = currentList.indexOfFirst { it.id == targetItem.id }
            if (targetIndex == -1) return@update state

            val anchorId = state.lastSelectedMediaId
            val anchorIndex = if (anchorId != null) {
                currentList.indexOfFirst { it.id == anchorId }
            } else -1

            val fromIndex: Int
            val toIndex: Int

            if (anchorIndex != -1) {
                fromIndex = minOf(anchorIndex, targetIndex)
                toIndex = maxOf(anchorIndex, targetIndex)
            } else {
                val firstSelectedIndex = currentList.indexOfFirst { state.selectedMediaIds.contains(it.id) }
                if (firstSelectedIndex != -1) {
                    fromIndex = minOf(firstSelectedIndex, targetIndex)
                    toIndex = maxOf(firstSelectedIndex, targetIndex)
                } else {
                    fromIndex = targetIndex
                    toIndex = targetIndex
                }
            }

            val set = state.selectedMediaIds.toMutableSet()
            for (i in fromIndex..toIndex) {
                set.add(currentList[i].id)
            }
            rangeCount = (toIndex - fromIndex + 1)

            state.copy(
                selectedMediaIds = set,
                lastSelectedMediaId = targetItem.id,
                isSelectionMode = set.isNotEmpty()
            )
        }
        return rangeCount
    }

    fun selectMonthBatch(monthItem: GalleryItem.MonthHeader) {
        _uiState.update { state ->
            val set = state.selectedMediaIds.toMutableSet()
            val monthIds = monthItem.mediaList.map { it.id }
            val allSelected = monthIds.all { set.contains(it) }

            if (allSelected) {
                set.removeAll(monthIds.toSet())
            } else {
                set.addAll(monthIds)
            }
            state.copy(
                selectedMediaIds = set,
                lastSelectedMediaId = if (set.isNotEmpty()) monthIds.lastOrNull() else null,
                isSelectionMode = set.isNotEmpty()
            )
        }
    }

    fun clearMediaSelection() {
        _uiState.update { it.copy(selectedMediaIds = emptySet(), lastSelectedMediaId = null, isSelectionMode = false) }
    }

    fun getSelectedMediaItems(): List<MediaItem> {
        val ids = _uiState.value.selectedMediaIds
        if (ids.isEmpty()) return emptyList()
        val allMedia = if (_uiState.value.selectedAppFolder != null) {
            _uiState.value.selectedAppFolder!!.items
        } else {
            _uiState.value.timelineItems.filterIsInstance<GalleryItem.Media>().map { it.item }
        }
        return allMedia.filter { ids.contains(it.id) }
    }

    fun openViewer(item: MediaItem?, list: List<MediaItem>? = null) {
        if (item == null) {
            _uiState.update {
                it.copy(
                    activeViewerItem = null,
                    viewerMediaList = emptyList(),
                    viewerInitialIndex = 0,
                    activeExifMetadata = null,
                    isExifSheetVisible = false
                )
            }
            return
        }

        val targetList = list ?: if (_uiState.value.selectedAppFolder != null) {
            _uiState.value.selectedAppFolder!!.items
        } else {
            _uiState.value.timelineItems.filterIsInstance<GalleryItem.Media>().map { it.item }
        }

        val index = targetList.indexOfFirst { it.id == item.id }.let { if (it >= 0) it else 0 }

        _uiState.update {
            it.copy(
                activeViewerItem = item,
                viewerMediaList = targetList,
                viewerInitialIndex = index,
                activeExifMetadata = null,
                isExifSheetVisible = false
            )
        }
    }

    fun loadExif(item: MediaItem) {
        viewModelScope.launch {
            val exif = mediaRepository.getExifMetadata(item)
            _uiState.update {
                it.copy(activeExifMetadata = exif, isExifSheetVisible = true)
            }
        }
    }

    fun closeExifSheet() {
        _uiState.update { it.copy(isExifSheetVisible = false) }
    }

    fun deleteViewerItem(item: MediaItem) {
        viewModelScope.launch {
            val success = mediaRepository.deleteMedia(item)
            if (success) {
                val currentList = _uiState.value.viewerMediaList.filter { it.id != item.id }
                if (currentList.isEmpty()) {
                    openViewer(null)
                } else {
                    val nextItem = currentList.firstOrNull()
                    _uiState.update {
                        it.copy(
                            activeViewerItem = nextItem,
                            viewerMediaList = currentList,
                            viewerInitialIndex = 0
                        )
                    }
                }
                loadMedia()
            }
        }
    }

    fun selectAllMedia(select: Boolean) {
        _uiState.update { state ->
            val allIds = if (state.selectedAppFolder != null) {
                state.selectedAppFolder.items.map { it.id }.toSet()
            } else {
                state.timelineItems.filterIsInstance<GalleryItem.Media>().map { it.item.id }.toSet()
            }
            state.copy(
                selectedMediaIds = if (select) allIds else emptySet(),
                lastSelectedMediaId = if (select) allIds.firstOrNull() else null,
                isSelectionMode = select && allIds.isNotEmpty()
            )
        }
    }

    fun confirmDeleteSelectedMedia(show: Boolean) {
        _uiState.update { it.copy(isDeleteSelectedMediaDialogVisible = show) }
    }

    fun showMoveFolderDialog(show: Boolean) {
        if (show) {
            viewModelScope.launch {
                val folders = mediaRepository.getAvailableFolders()
                val count = _uiState.value.selectedMediaIds.size
                _uiState.update {
                    it.copy(
                        isMoveFolderDialogVisible = true,
                        pendingGenericFilesToMove = emptyList(),
                        moveDialogTitle = "Mover a carpeta ($count seleccionados)",
                        availableFolders = folders
                    )
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    isMoveFolderDialogVisible = false,
                    pendingGenericFilesToMove = emptyList(),
                    moveDialogTitle = ""
                )
            }
        }
    }

    /**
     * Abre el diálogo de mover a carpeta para cualquier archivo (APK, PDF, Audio, Documento o Recientes).
     */
    fun requestMoveGenericFiles(files: List<File>, label: String) {
        if (files.isEmpty()) return
        viewModelScope.launch {
            val folders = mediaRepository.getAvailableFolders()
            _uiState.update {
                it.copy(
                    isMoveFolderDialogVisible = true,
                    pendingGenericFilesToMove = files,
                    moveDialogTitle = "Mover $label",
                    availableFolders = folders
                )
            }
        }
    }

    fun moveSelectedMediaToFolder(targetFolder: File, onMoved: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val genericFiles = _uiState.value.pendingGenericFilesToMove
            if (genericFiles.isNotEmpty()) {
                val moved = mediaRepository.moveGenericFiles(genericFiles, targetFolder)
                _uiState.update {
                    it.copy(
                        isMoveFolderDialogVisible = false,
                        pendingGenericFilesToMove = emptyList(),
                        moveDialogTitle = ""
                    )
                }
                onMoved(moved)
                kotlinx.coroutines.delay(200)
                loadMedia()
                loadRecents()
                loadApks()
                loadDocs()
                return@launch
            }

            val ids = _uiState.value.selectedMediaIds
            val all = mutableListOf<MediaItem>()
            _uiState.value.timelineItems.forEach { gItem ->
                when (gItem) {
                    is GalleryItem.MonthHeader -> all.addAll(gItem.mediaList)
                    is GalleryItem.Media -> all.add(gItem.item)
                }
            }
            _uiState.value.selectedAppFolder?.items?.let { all.addAll(it) }
            val itemsToMove = all.distinctBy { it.id }.filter { ids.contains(it.id) }

            var moved = 0
            if (itemsToMove.isNotEmpty()) {
                moved = mediaRepository.moveMedia(itemsToMove, targetFolder)
            }

            _uiState.update {
                it.copy(
                    isMoveFolderDialogVisible = false,
                    pendingGenericFilesToMove = emptyList(),
                    moveDialogTitle = "",
                    selectedMediaIds = emptySet(),
                    isSelectionMode = false
                )
            }
            onMoved(moved)
            kotlinx.coroutines.delay(200)
            loadMedia()
            loadRecents()
        }
    }

    // --- Recientes (Radar universal de archivos nuevos) ---
    fun loadRecents() {
        viewModelScope.launch {
            if (_uiState.value.recentList.isEmpty()) {
                _uiState.update { it.copy(isLoadingRecents = true) }
            }
            try {
                val recents = recentRepository.scanRecentFiles(limit = 250)
                _uiState.update { it.copy(recentList = recents, isLoadingRecents = false) }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.update { it.copy(isLoadingRecents = false) }
            }
        }
    }

    fun setRecentType(type: RecentFileType) {
        _uiState.update { it.copy(selectedRecentType = type) }
    }

    fun setRecentSearchQuery(query: String) {
        _uiState.update { it.copy(recentSearchQuery = query) }
    }

    fun openRecentItem(item: RecentFileItem) {
        when (item.fileType) {
            RecentFileType.IMAGE, RecentFileType.VIDEO -> {
                val media = MediaItem(
                    id = item.path.hashCode().toLong(),
                    uri = item.uri,
                    path = item.path,
                    name = item.name,
                    dateTaken = item.lastModified,
                    isVideo = item.fileType == RecentFileType.VIDEO,
                    sizeBytes = item.sizeBytes,
                    bucketName = item.parentFolderName
                )
                openViewer(media, listOf(media))
            }
            RecentFileType.AUDIO -> {
                _uiState.update { it.copy(activeAudioItem = item) }
            }
            RecentFileType.APK -> {
                val existingApk = _uiState.value.apkList.firstOrNull { it.file.absolutePath == item.path }
                if (existingApk != null) {
                    installApk(existingApk)
                } else {
                    val tempApk = ApkItem(
                        file = item.file,
                        fileName = item.name,
                        appLabel = item.file.nameWithoutExtension,
                        packageName = "",
                        versionName = "1.0",
                        versionCode = 1L,
                        sizeBytes = item.sizeBytes,
                        sizeFormatted = item.sizeFormatted,
                        lastModified = item.lastModified,
                        icon = null,
                        uri = item.uri
                    )
                    installApk(tempApk)
                }
            }
            RecentFileType.DOCUMENT -> {
                val doc = DocItem(
                    file = item.file,
                    name = item.name,
                    extension = item.extension,
                    sizeBytes = item.sizeBytes,
                    sizeFormatted = item.sizeFormatted,
                    lastModified = item.lastModified,
                    category = DocCategory.ALL,
                    uri = item.uri
                )
                openDocument(doc)
            }
            else -> {
                recentRepository.openExternal(item)
            }
        }
    }

    fun closeAudioPlayer() {
        _uiState.update { it.copy(activeAudioItem = null) }
    }

    fun confirmDeleteRecent(item: RecentFileItem?) {
        _uiState.update {
            it.copy(recentToDelete = item, isDeleteRecentDialogVisible = item != null)
        }
    }

    fun executeDeleteRecent() {
        val item = _uiState.value.recentToDelete ?: return
        viewModelScope.launch {
            recentRepository.deleteFile(item.file)
            _uiState.update { it.copy(recentToDelete = null, isDeleteRecentDialogVisible = false) }
            loadRecents()
            loadMedia()
            loadApks()
            loadDocs()
        }
    }

    fun deleteSelectedMedia() {
        viewModelScope.launch {
            val ids = _uiState.value.selectedMediaIds
            val all = mutableListOf<MediaItem>()
            _uiState.value.timelineItems.forEach { gItem ->
                when (gItem) {
                    is GalleryItem.MonthHeader -> all.addAll(gItem.mediaList)
                    is GalleryItem.Media -> all.add(gItem.item)
                }
            }
            _uiState.value.selectedAppFolder?.items?.let { all.addAll(it) }
            val itemsToDelete = all.distinctBy { it.id }.filter { ids.contains(it.id) }
            for (media in itemsToDelete) {
                mediaRepository.deleteMedia(media)
            }
            _uiState.update {
                it.copy(
                    selectedMediaIds = emptySet(),
                    isSelectionMode = false,
                    isDeleteSelectedMediaDialogVisible = false
                )
            }
            loadMedia()
        }
    }

    // --- APKs ---
    fun loadApks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApks = true) }
            val apks = apkRepository.scanApks()
            _uiState.update { it.copy(apkList = apks, isLoadingApks = false) }
        }
    }

    fun installApk(apk: ApkItem) {
        apkRepository.launchInstaller(apk)
        _uiState.update { it.copy(postInstallApk = apk) }
    }

    fun confirmDeleteApk(apk: ApkItem?) {
        _uiState.update {
            it.copy(apkToDelete = apk, isDeleteApkDialogVisible = apk != null)
        }
    }

    fun executeDeleteApk() {
        val apk = _uiState.value.apkToDelete ?: return
        viewModelScope.launch {
            apkRepository.deleteApk(apk)
            _uiState.update {
                it.copy(
                    apkToDelete = null,
                    isDeleteApkDialogVisible = false,
                    postInstallApk = if (it.postInstallApk?.file?.path == apk.file.path) null else it.postInstallApk
                )
            }
            loadApks()
        }
    }

    fun dismissPostInstallPrompt() {
        _uiState.update { it.copy(postInstallApk = null) }
    }

    // --- Documentos ---
    fun loadDocs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDocs = true) }
            val docs = docRepository.scanDocuments()
            _uiState.update { it.copy(docList = docs, isLoadingDocs = false) }
        }
    }

    fun setDocCategory(category: DocCategory) {
        _uiState.update { it.copy(selectedDocCategory = category) }
    }

    fun setDocSearchQuery(query: String) {
        _uiState.update { it.copy(docSearchQuery = query) }
    }

    fun openDocument(doc: DocItem) {
        val ext = doc.extension.lowercase()
        if (ext == "pdf") {
            _uiState.update { it.copy(activePdfDoc = doc) }
        } else if (isOfficeDoc(ext)) {
            _uiState.update { it.copy(activeOfficeDoc = doc) }
        } else if (isCodeOrText(ext)) {
            _uiState.update { it.copy(activeCodeDoc = doc) }
        } else {
            docRepository.openDocument(doc)
        }
    }

    fun closePdfViewer() {
        _uiState.update { it.copy(activePdfDoc = null) }
    }

    fun closeCodeViewer() {
        _uiState.update { it.copy(activeCodeDoc = null) }
    }

    fun closeOfficeViewer() {
        _uiState.update { it.copy(activeOfficeDoc = null) }
    }

    fun openDocumentExternal(doc: DocItem) {
        docRepository.openDocument(doc)
    }

    fun getMimeType(extension: String): String = docRepository.getMimeType(extension)

    private fun isOfficeDoc(ext: String): Boolean {
        return when (ext) {
            "docx", "doc", "odt", "rtf",
            "xlsx", "xls", "ods",
            "pptx", "ppt", "odp" -> true
            else -> false
        }
    }

    private fun isCodeOrText(ext: String): Boolean {
        return when (ext) {
            "txt", "log", "md", "csv", "ini", "conf", "properties", "cfg",
            "xml", "json", "html", "htm", "css", "js", "ts", "yaml", "yml",
            "java", "kt", "kts", "py", "c", "cpp", "h", "hpp", "cs", "sql",
            "sh", "bat", "cmd", "gradle", "svg" -> true
            else -> false
        }
    }

    fun confirmDeleteDoc(doc: DocItem?) {
        _uiState.update {
            it.copy(docToDelete = doc, isDeleteDocDialogVisible = doc != null)
        }
    }

    fun executeDeleteDoc() {
        val doc = _uiState.value.docToDelete ?: return
        viewModelScope.launch {
            docRepository.deleteDocument(doc)
            _uiState.update { it.copy(docToDelete = null, isDeleteDocDialogVisible = false) }
            loadDocs()
        }
    }

    fun handleExternalUri(context: android.content.Context, uri: android.net.Uri, mimeType: String?) {
        viewModelScope.launch {
            val resolvedType = mimeType ?: context.contentResolver.getType(uri) ?: ""

            // 1. Imagen o Vídeo
            if (resolvedType.startsWith("image/") || resolvedType.startsWith("video/")) {
                val mediaItem = mediaRepository.createMediaItemFromUri(context, uri, resolvedType)
                if (mediaItem != null) {
                    openViewer(mediaItem, listOf(mediaItem))
                    return@launch
                }
            }

            // 2. Documentos (PDF, Office, Código / Texto)
            val docItem = docRepository.createDocItemFromUri(context, uri, resolvedType)
            if (docItem != null) {
                openDocument(docItem)
            }
        }
    }

    // --- Info / Credits ---
    fun showAboutDialog(show: Boolean) {
        _uiState.update { it.copy(isAboutDialogVisible = show) }
    }

    // --- OTA Updates (GitHub Releases) ---
    fun checkForUpdates(manual: Boolean = false, onUpToDate: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingOta = true) }
            val currentVersion = try {
                val app = getApplication<Application>()
                val pInfo = app.packageManager.getPackageInfo(app.packageName, 0)
                pInfo.versionName ?: "1.13"
            } catch (e: Exception) {
                "1.13"
            }
            val release = otaRepository.checkLatestRelease(currentVersion)
            _uiState.update { it.copy(isCheckingOta = false) }
            if (release != null && release.isNewer) {
                _uiState.update {
                    it.copy(otaReleaseInfo = release, isOtaDialogVisible = true)
                }
            } else if (manual) {
                onUpToDate?.invoke()
            }
        }
    }

    fun startOtaDownload() {
        val release = _uiState.value.otaReleaseInfo ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isOtaDownloading = true,
                    otaDownloadProgress = 0f,
                    otaDownloadedBytes = 0L,
                    otaTotalBytes = release.apkSizeBytes
                )
            }
            val apkFile = otaRepository.downloadApk(release.downloadUrl) { progress, downloaded, total ->
                _uiState.update {
                    it.copy(
                        otaDownloadProgress = progress,
                        otaDownloadedBytes = downloaded,
                        otaTotalBytes = total
                    )
                }
            }
            _uiState.update { it.copy(isOtaDownloading = false, isOtaDialogVisible = false) }
            if (apkFile != null && apkFile.exists()) {
                otaRepository.installApk(apkFile)
            }
        }
    }

    fun dismissOtaDialog() {
        if (!_uiState.value.isOtaDownloading) {
            _uiState.update { it.copy(isOtaDialogVisible = false) }
        }
    }
}
