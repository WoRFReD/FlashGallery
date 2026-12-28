// Version 1.31 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.flashchip.flashgallery.model.RecentFileType
import com.flashchip.flashgallery.ui.screens.DocsScreen
import com.flashchip.flashgallery.ui.screens.PhotosScreen
import com.flashchip.flashgallery.ui.screens.RecentsScreen
import com.flashchip.flashgallery.ui.theme.BgDark
import com.flashchip.flashgallery.ui.theme.FlashCyan
import com.flashchip.flashgallery.ui.theme.FlashGalleryTheme
import com.flashchip.flashgallery.ui.theme.SurfaceDark
import com.flashchip.flashgallery.ui.theme.TextPrimary
import com.flashchip.flashgallery.ui.theme.TextSecondary
import com.flashchip.flashgallery.viewmodel.MainViewModel
import java.io.File

/**
 * Actividad dedicada al Modo Selector de Android (ACTION_GET_CONTENT / ACTION_PICK).
 * Permite que FlashGallery aparezca en el selector de archivos de Antigravity, Chrome,
 * WhatsApp, Telegram y cualquier otra app para adjuntar fotos, vídeos, audios o documentos.
 */
class PickerActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val allowMultiple = intent?.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false) ?: false
        val requestedMime = intent?.type?.lowercase() ?: "*/*"

        setContent {
            FlashGalleryTheme {
                PickerScreen(
                    viewModel = viewModel,
                    allowMultiple = allowMultiple,
                    requestedMime = requestedMime,
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                    onReturnUris = { uris ->
                        deliverPickedUris(uris)
                    }
                )
            }
        }
    }

    private fun deliverPickedUris(rawUris: List<Uri>) {
        if (rawUris.isEmpty()) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val safeUris = rawUris.map { uri ->
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                try {
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", File(uri.path!!))
                } catch (_: Exception) {
                    uri
                }
            } else {
                uri
            }
        }

        val resultIntent = Intent().apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (safeUris.size == 1) {
                data = safeUris.first()
            } else {
                val clipData = ClipData.newRawUri("FlashGallery", safeUris.first())
                for (i in 1 until safeUris.size) {
                    clipData.addItem(ClipData.Item(safeUris[i]))
                }
                this.clipData = clipData
                data = safeUris.first()
            }
        }

        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerScreen(
    viewModel: MainViewModel,
    allowMultiple: Boolean,
    requestedMime: String,
    onCancel: () -> Unit,
    onReturnUris: (List<Uri>) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val initialTab = remember(requestedMime) {
        when {
            requestedMime.startsWith("audio/") -> 1 // Recientes
            requestedMime == "application/pdf" ||
                requestedMime.startsWith("text/") ||
                requestedMime.contains("word") ||
                requestedMime.contains("excel") ||
                requestedMime.contains("sheet") -> 2 // Documentos
            else -> 0 // Fotos y Vídeos
        }
    }

    var pickerTab by remember { mutableIntStateOf(initialTab) }

    LaunchedEffect(Unit) {
        val hasStorage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

        val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            hasStorage
        }

        viewModel.setAllFilesPermissionGranted(hasAllFiles)
        viewModel.setPermissionGranted(hasStorage || hasAllFiles)

        if (requestedMime.startsWith("audio/")) {
            viewModel.setRecentType(RecentFileType.AUDIO)
        }
    }

    BackHandler(enabled = uiState.isSelectionMode) {
        viewModel.clearMediaSelection()
    }
    BackHandler(enabled = uiState.selectedAppFolder != null) {
        viewModel.openAppFolder(null)
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = FlashCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = if (uiState.isSelectionMode) {
                                        "${uiState.selectedMediaIds.size} seleccionados"
                                    } else {
                                        "Elegir con FlashGallery"
                                    },
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (allowMultiple) {
                                        "Toca para enviar • Mantén pulsado para varios"
                                    } else {
                                        "Toca cualquier archivo para adjuntarlo"
                                    },
                                    color = FlashCyan,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (uiState.isSelectionMode) {
                                viewModel.clearMediaSelection()
                            } else {
                                onCancel()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancelar",
                                tint = TextPrimary
                            )
                        }
                    },
                    actions = {
                        if (uiState.isSelectionMode && uiState.selectedMediaIds.isNotEmpty()) {
                            Button(
                                onClick = {
                                    val uris = viewModel.getSelectedMediaItems().map { it.uri }
                                    onReturnUris(uris)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FlashCyan,
                                    contentColor = BgDark
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Adjuntar (${uiState.selectedMediaIds.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
                )

                ScrollableTabRow(
                    selectedTabIndex = pickerTab,
                    containerColor = SurfaceDark,
                    contentColor = FlashCyan,
                    edgePadding = 8.dp,
                    indicator = { tabPositions ->
                        if (pickerTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[pickerTab]),
                                color = FlashCyan,
                                height = 3.dp
                            )
                        }
                    },
                    divider = {}
                ) {
                    Tab(
                        selected = pickerTab == 0,
                        onClick = {
                            pickerTab = 0
                            if (uiState.timelineItems.isEmpty()) viewModel.loadMedia()
                        },
                        text = { Text("Fotos y Vídeos", fontSize = 13.sp, maxLines = 1, softWrap = false) },
                        icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        selectedContentColor = FlashCyan,
                        unselectedContentColor = TextSecondary
                    )
                    Tab(
                        selected = pickerTab == 1,
                        onClick = {
                            pickerTab = 1
                            viewModel.loadRecents()
                        },
                        text = { Text("Recientes", fontSize = 13.sp, maxLines = 1, softWrap = false) },
                        icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        selectedContentColor = FlashCyan,
                        unselectedContentColor = TextSecondary
                    )
                    Tab(
                        selected = pickerTab == 2,
                        onClick = {
                            pickerTab = 2
                            if (uiState.docList.isEmpty()) viewModel.loadDocs()
                        },
                        text = { Text("Documentos", fontSize = 13.sp, maxLines = 1, softWrap = false) },
                        icon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        selectedContentColor = FlashCyan,
                        unselectedContentColor = TextSecondary
                    )
                }
            }
        },
        containerColor = BgDark
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDark)
                .padding(innerPadding)
        ) {
            when (pickerTab) {
                0 -> PhotosScreen(
                    timelineItems = uiState.timelineItems,
                    appFolders = uiState.appFolders,
                    selectedAppFolder = uiState.selectedAppFolder,
                    photoViewMode = uiState.photoViewMode,
                    gridColumns = uiState.gridColumns,
                    selectedMediaIds = uiState.selectedMediaIds,
                    isSelectionMode = uiState.isSelectionMode,
                    isLoading = uiState.isLoadingMedia,
                    onViewModeChange = { viewModel.setPhotoViewMode(it) },
                    onToggleColumns = { viewModel.toggleGridColumns() },
                    onSelectFolder = { viewModel.openAppFolder(it) },
                    onMediaClick = { media ->
                        onReturnUris(listOf(media.uri))
                    },
                    onToggleSelectMedia = { media ->
                        if (allowMultiple) {
                            viewModel.toggleSelectMedia(media)
                        } else {
                            onReturnUris(listOf(media.uri))
                        }
                    },
                    onSelectMediaRange = { targetMedia ->
                        if (allowMultiple) {
                            val count = viewModel.selectMediaRangeTo(targetMedia)
                            if (count > 1) {
                                Toast.makeText(context, "⚡ $count seleccionados", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            onReturnUris(listOf(targetMedia.uri))
                        }
                    },
                    onSelectMonthBatch = { month ->
                        if (allowMultiple) {
                            viewModel.selectMonthBatch(month)
                        }
                    }
                )

                1 -> RecentsScreen(
                    recentList = uiState.recentList,
                    selectedType = uiState.selectedRecentType,
                    searchQuery = uiState.recentSearchQuery,
                    isLoading = uiState.isLoadingRecents,
                    recentToDelete = null,
                    isDeleteDialogVisible = false,
                    hasAllFilesPermission = uiState.hasAllFilesPermission,
                    onRequestAllFilesPermission = {},
                    onTypeChange = { viewModel.setRecentType(it) },
                    onSearchChange = { viewModel.setRecentSearchQuery(it) },
                    onOpenRecent = { item ->
                        onReturnUris(listOf(item.uri))
                    },
                    onMoveFiles = { files, _ ->
                        val uris = files.map { file ->
                            try {
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            } catch (_: Exception) {
                                Uri.fromFile(file)
                            }
                        }
                        onReturnUris(uris)
                    },
                    onConfirmDelete = {},
                    onExecuteDelete = {}
                )

                2 -> DocsScreen(
                    docList = uiState.docList,
                    selectedCategory = uiState.selectedDocCategory,
                    searchQuery = uiState.docSearchQuery,
                    isLoading = uiState.isLoadingDocs,
                    docToDelete = null,
                    isDeleteDialogVisible = false,
                    hasAllFilesPermission = uiState.hasAllFilesPermission,
                    onRequestAllFilesPermission = {},
                    onCategoryChange = { viewModel.setDocCategory(it) },
                    onSearchChange = { viewModel.setDocSearchQuery(it) },
                    onOpenDoc = { doc ->
                        onReturnUris(listOf(doc.uri))
                    },
                    onMoveDoc = { doc ->
                        onReturnUris(listOf(doc.uri))
                    },
                    onConfirmDelete = {},
                    onExecuteDelete = {}
                )
            }
        }
    }
}
