// Version 1.36 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoSizeSelectActual
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.flashchip.flashgallery.data.DocumentQuad
import com.flashchip.flashgallery.data.DocumentScannerHelper
import com.flashchip.flashgallery.model.MediaItem
import com.flashchip.flashgallery.ui.theme.BgDark
import com.flashchip.flashgallery.ui.theme.BorderDark
import com.flashchip.flashgallery.ui.theme.FlashAmber
import com.flashchip.flashgallery.ui.theme.FlashCyan
import com.flashchip.flashgallery.ui.theme.FlashGreen
import com.flashchip.flashgallery.ui.theme.FlashRed
import com.flashchip.flashgallery.ui.theme.SurfaceDark
import com.flashchip.flashgallery.ui.theme.SurfaceDarkVariant
import com.flashchip.flashgallery.ui.theme.TextPrimary
import com.flashchip.flashgallery.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Tipos de herramientas de marcado
 */
enum class MarkupTool {
    PEN,       // Pincel libre
    ARROW,     // Flecha de señalización
    RECTANGLE, // Recuadro / caja
    MOSAIC,    // Censura / Pixelado
    REDACT     // Tachador confidencial oscuro
}

/**
 * Pestañas principales de edición
 */
enum class EditorTab {
    CROP,     // Recorte libre y por proporciones (1:1, 16:9, 4:3, A4...)
    SCANNER,  // Escáner mágico de documentos con perspectiva 4 esquinas
    MARKUP,   // Anotaciones y dibujo
    ROTATE,   // Rotación y giro
    FILTERS,  // Modo Documento / B&N / Realce
    RESIZE    // Calidad y compresión
}

/**
 * Proporciones rápidas para recorte
 */
enum class CropAspectPreset(val label: String, val ratio: Float?) {
    FREE("Libre", null),
    SQUARE("1:1", 1f),
    R_4_3("4:3", 4f / 3f),
    R_3_4("3:4", 3f / 4f),
    R_16_9("16:9", 16f / 9f),
    R_9_16("9:16", 9f / 16f),
    A4("A4", 210f / 297f)
}

/**
 * Modos de filtro de imagen
 */
enum class ImageFilterMode(val label: String) {
    NONE("Original"),
    DOC_BW("Documento"),     // Alto contraste B/N para tickets y textos
    GRAYSCALE("B/N Suave"),  // Blanco y negro fotográfico
    ENHANCE("Realce")        // Mayor saturación y contraste
}

/**
 * Acciones de dibujo normalizadas (coordenadas entre 0.0 y 1.0)
 */
sealed class DrawAction {
    data class PathStroke(
        val points: List<Offset>,
        val color: Color,
        val strokeWidthNorm: Float
    ) : DrawAction()

    data class Arrow(
        val start: Offset,
        val end: Offset,
        val color: Color,
        val strokeWidthNorm: Float
    ) : DrawAction()

    data class Rectangle(
        val start: Offset,
        val end: Offset,
        val color: Color,
        val strokeWidthNorm: Float
    ) : DrawAction()

    data class Mosaic(
        val points: List<Offset>,
        val radiusNorm: Float
    ) : DrawAction()

    data class Redact(
        val points: List<Offset>,
        val strokeWidthNorm: Float
    ) : DrawAction()
}

@Composable
fun PhotoEditorDialog(
    item: MediaItem,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Carga segura del bitmap original con orientación EXIF
    val baseBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.uri) {
        value = withContext(Dispatchers.IO) {
            loadSafeBitmap(context, item.uri)
        }
    }

    // Bitmap de trabajo actual (se actualiza al aplicar Recorte o Escáner Mágico, con historial de Undo)
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val bitmapUndoStack = remember { mutableStateListOf<Bitmap>() }

    LaunchedEffect(baseBitmap) {
        if (baseBitmap != null && workingBitmap == null) {
            workingBitmap = baseBitmap
        }
    }

    // Estados de edición
    var activeTab by remember { mutableStateOf(EditorTab.CROP) }
    var activeTool by remember { mutableStateOf(MarkupTool.ARROW) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var isFlippedHorizontal by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(ImageFilterMode.NONE) }
    var exportResolutionMaxDim by remember { mutableIntStateOf(0) } // 0 = original

    // Estados de Recorte Interactivo (normalizados 0.0..1.0 para modo Libre)
    var cropPreset by remember { mutableStateOf(CropAspectPreset.FREE) }
    var cropLeft by remember { mutableFloatStateOf(0.05f) }
    var cropTop by remember { mutableFloatStateOf(0.05f) }
    var cropRight by remember { mutableFloatStateOf(0.95f) }
    var cropBottom by remember { mutableFloatStateOf(0.95f) }

    // Estados de encuadre de imagen para proporciones fijas (1:1, 16:9, 4:3, A4...):
    // el recuadro permanece fijo y se mueve/hace zoom a la imagen por detrás
    var fixedCropZoom by remember { mutableFloatStateOf(1f) }
    var fixedCropPan by remember { mutableStateOf(Offset.Zero) }

    // Estados de Escáner Mágico de Documentos (4 esquinas libres 0.0..1.0)
    var docQuad by remember { mutableStateOf(DocumentQuad()) }
    var hasAutoDetectedScanner by remember { mutableStateOf(false) }
    var isProcessingScan by remember { mutableStateOf(false) }

    // Esquina activa siendo arrastrada para mostrar la lupa de precisión en la esquina contraria
    // (-1 = ninguna, 0 = TL, 1 = TR, 2 = BR, 3 = BL)
    var activeLoupeCorner by remember { mutableIntStateOf(-1) }

    // Helper para calcular el recuadro fijo centrado en pantalla cuando hay proporción fija
    fun calculateFixedCropFrame(canvasSize: Size, ratio: Float, marginPx: Float): Rect {
        val availW = (canvasSize.width - marginPx * 2f).coerceAtLeast(100f)
        val availH = (canvasSize.height - marginPx * 2f).coerceAtLeast(100f)
        val (frameW, frameH) = if (availW / availH > ratio) {
            Pair(availH * ratio, availH)
        } else {
            Pair(availW, availW / ratio)
        }
        return Rect(
            left = (canvasSize.width - frameW) / 2f,
            top = (canvasSize.height - frameH) / 2f,
            right = (canvasSize.width + frameW) / 2f,
            bottom = (canvasSize.height + frameH) / 2f
        )
    }

    // Helper para calcular los límites en pantalla de la imagen bajo el recuadro fijo (con zoom y pan acotados)
    fun calculateFixedImageBounds(
        frame: Rect,
        bmp: Bitmap,
        rotation: Int,
        zoom: Float,
        pan: Offset
    ): Rect {
        val effW = if (rotation % 180 != 0) bmp.height.toFloat() else bmp.width.toFloat()
        val effH = if (rotation % 180 != 0) bmp.width.toFloat() else bmp.height.toFloat()
        val minScale = maxOf(frame.width / effW.coerceAtLeast(1f), frame.height / effH.coerceAtLeast(1f))
        val scale = minScale * zoom.coerceIn(1f, 5f)
        val renderedW = effW * scale
        val renderedH = effH * scale
        val maxPanX = ((renderedW - frame.width) / 2f).coerceAtLeast(0f)
        val maxPanY = ((renderedH - frame.height) / 2f).coerceAtLeast(0f)
        val cx = frame.center.x + pan.x.coerceIn(-maxPanX, maxPanX)
        val cy = frame.center.y + pan.y.coerceIn(-maxPanY, maxPanY)
        return Rect(cx - renderedW / 2f, cy - renderedH / 2f, cx + renderedW / 2f, cy + renderedH / 2f)
    }

    // Helper para cambiar entre recorte Libre y proporciones fijas
    fun applyCropPreset(preset: CropAspectPreset, bmp: Bitmap?) {
        cropPreset = preset
        fixedCropZoom = 1f
        fixedCropPan = Offset.Zero
        if (preset.ratio == null || bmp == null) {
            cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
        }
    }

    // Helper para hornear rotación/espejo en el bitmap actual antes de recortar o escanear
    fun getBakedBitmap(bmp: Bitmap): Bitmap {
        if (rotationDegrees == 0 && !isFlippedHorizontal) return bmp
        val m = Matrix().apply {
            if (isFlippedHorizontal) postScale(-1f, 1f)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    // Auto-detectar bordes del documento la primera vez que entra en Escáner
    LaunchedEffect(activeTab, workingBitmap) {
        if (activeTab == EditorTab.SCANNER && workingBitmap != null && !hasAutoDetectedScanner) {
            isProcessingScan = true
            val bmp = workingBitmap!!
            val detected = withContext(Dispatchers.IO) {
                val baked = getBakedBitmap(bmp)
                DocumentScannerHelper.detectDocumentCorners(baked)
            }
            docQuad = detected
            hasAutoDetectedScanner = true
            isProcessingScan = false
        }
    }

    // Colores y grosor
    val palette = listOf(FlashCyan, FlashAmber, FlashGreen, FlashRed, Color.White, Color.Black)
    var selectedColor by remember { mutableStateOf(FlashCyan) }
    var strokeThickness by remember { mutableFloatStateOf(8f) } // en dp aproximado

    // Historial de acciones (para Deshacer / Undo)
    val actions = remember { mutableStateListOf<DrawAction>() }

    // Trazo en curso mientras se arrastra el dedo
    var currentDragPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var currentDragStart by remember { mutableStateOf<Offset?>(null) }
    var currentDragEnd by remember { mutableStateOf<Offset?>(null) }

    // Estado de guardado
    var isSaving by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BgDark
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // TopBar del Editor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SurfaceDarkVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancelar",
                                tint = FlashRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "Editor FlashChip",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.name,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Botón Deshacer (Undo: deshace trazos, recortes o escaneos)
                        val canUndo = actions.isNotEmpty() || bitmapUndoStack.isNotEmpty()
                        IconButton(
                            onClick = {
                                if (actions.isNotEmpty()) {
                                    actions.removeAt(actions.size - 1)
                                } else if (bitmapUndoStack.isNotEmpty()) {
                                    workingBitmap = bitmapUndoStack.removeAt(bitmapUndoStack.size - 1)
                                    cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                                    cropPreset = CropAspectPreset.FREE
                                    hasAutoDetectedScanner = false
                                }
                            },
                            enabled = canUndo,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = "Deshacer",
                                tint = if (canUndo) FlashAmber else TextSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Botón Guardar Copia
                        IconButton(
                            onClick = {
                                if (!isSaving && workingBitmap != null) {
                                    isSaving = true
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val savedFile = saveEditedImage(
                                            context = context,
                                            sourceItem = item,
                                            baseBitmap = workingBitmap!!,
                                            actions = actions.toList(),
                                            rotation = rotationDegrees,
                                            flipped = isFlippedHorizontal,
                                            filter = activeFilter,
                                            maxDim = exportResolutionMaxDim
                                        )
                                        withContext(Dispatchers.Main) {
                                            isSaving = false
                                            if (savedFile != null) {
                                                Toast.makeText(
                                                    context,
                                                    "Copia guardada con éxito:\n${savedFile.name}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                onSaved()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Error al guardar imagen",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving && workingBitmap != null,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(FlashCyan.copy(alpha = 0.15f))
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    color = FlashCyan,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Guardar",
                                    tint = FlashCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Lienzo interactivo central
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF090D14)),
                    contentAlignment = Alignment.Center
                ) {
                    if (workingBitmap != null) {
                        val currentBmp = workingBitmap!!

                        // Canvas de dibujo, recorte interactivo, escáner 4 esquinas y previsualización
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeTab, activeTool, selectedColor, strokeThickness, cropPreset, currentBmp, rotationDegrees) {
                                    when (activeTab) {
                                        EditorTab.CROP -> {
                                            val fixedRatio = cropPreset.ratio
                                            if (fixedRatio != null) {
                                                // MODO PROPORCIÓN FIJA (1:1, 16:9, 4:3, A4...):
                                                // El recuadro queda FIJO y los gestos mueven y hacen zoom a la IMAGEN
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false)
                                                    val canvasSize = size.toSize()
                                                    val frame = calculateFixedCropFrame(canvasSize, fixedRatio, 24.dp.toPx())
                                                    val effW = if (rotationDegrees % 180 != 0) currentBmp.height.toFloat() else currentBmp.width.toFloat()
                                                    val effH = if (rotationDegrees % 180 != 0) currentBmp.width.toFloat() else currentBmp.height.toFloat()
                                                    val minScale = maxOf(frame.width / effW.coerceAtLeast(1f), frame.height / effH.coerceAtLeast(1f))

                                                    do {
                                                        val event = awaitPointerEvent()
                                                        val zoomChange = event.calculateZoom()
                                                        val panChange = event.calculatePan()
                                                        event.changes.forEach { it.consume() }

                                                        val nextZoom = (fixedCropZoom * zoomChange).coerceIn(1f, 5f)
                                                        val scale = minScale * nextZoom
                                                        val renderedW = effW * scale
                                                        val renderedH = effH * scale
                                                        val maxPanX = ((renderedW - frame.width) / 2f).coerceAtLeast(0f)
                                                        val maxPanY = ((renderedH - frame.height) / 2f).coerceAtLeast(0f)

                                                        val nextPanX = (fixedCropPan.x + panChange.x).coerceIn(-maxPanX, maxPanX)
                                                        val nextPanY = (fixedCropPan.y + panChange.y).coerceIn(-maxPanY, maxPanY)

                                                        fixedCropZoom = nextZoom
                                                        fixedCropPan = Offset(nextPanX, nextPanY)

                                                        // Mantener sincronizadas las coordenadas normalizadas exactas para "Aplicar recorte"
                                                        val imgBounds = calculateFixedImageBounds(frame, currentBmp, rotationDegrees, nextZoom, fixedCropPan)
                                                        cropLeft = ((frame.left - imgBounds.left) / imgBounds.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                        cropTop = ((frame.top - imgBounds.top) / imgBounds.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                        cropRight = ((frame.right - imgBounds.left) / imgBounds.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                        cropBottom = ((frame.bottom - imgBounds.top) / imgBounds.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                    } while (event.changes.any { it.pressed })
                                                }
                                            } else {
                                                // MODO LIBRE: la imagen queda fija y el usuario mueve las 4 esquinas y el recuadro
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val bounds = calculateImageBounds(size.toSize(), currentBmp, rotationDegrees)
                                                    val touchRadius = 46.dp.toPx()

                                                    val cTL = fromNorm(Offset(cropLeft, cropTop), bounds)
                                                    val cTR = fromNorm(Offset(cropRight, cropTop), bounds)
                                                    val cBR = fromNorm(Offset(cropRight, cropBottom), bounds)
                                                    val cBL = fromNorm(Offset(cropLeft, cropBottom), bounds)

                                                    // 0=TL, 1=TR, 2=BR, 3=BL, 4=MOVE_BOX, -1=NONE
                                                    var activeHandle = when {
                                                        hypot((down.position.x - cTL.x).toDouble(), (down.position.y - cTL.y).toDouble()) <= touchRadius -> 0
                                                        hypot((down.position.x - cTR.x).toDouble(), (down.position.y - cTR.y).toDouble()) <= touchRadius -> 1
                                                        hypot((down.position.x - cBR.x).toDouble(), (down.position.y - cBR.y).toDouble()) <= touchRadius -> 2
                                                        hypot((down.position.x - cBL.x).toDouble(), (down.position.y - cBL.y).toDouble()) <= touchRadius -> 3
                                                        down.position.x in cTL.x..cBR.x && down.position.y in cTL.y..cBR.y -> 4
                                                        else -> -1
                                                    }

                                                    val minSpan = 0.10f
                                                    if (activeHandle in 0..3) {
                                                        activeLoupeCorner = activeHandle
                                                    }

                                                    try {
                                                        do {
                                                            val event = awaitPointerEvent()
                                                            val pressedCount = event.changes.count { it.pressed }
                                                            if (pressedCount == 1 && activeHandle != -1) {
                                                                val change = event.changes.first()
                                                                val dx = (change.position.x - change.previousPosition.x) / bounds.width.coerceAtLeast(1f)
                                                                val dy = (change.position.y - change.previousPosition.y) / bounds.height.coerceAtLeast(1f)
                                                                change.consume()

                                                                when (activeHandle) {
                                                                    4 -> {
                                                                        val w = cropRight - cropLeft
                                                                        val h = cropBottom - cropTop
                                                                        val nL = (cropLeft + dx).coerceIn(0f, 1f - w)
                                                                        val nT = (cropTop + dy).coerceIn(0f, 1f - h)
                                                                        cropLeft = nL
                                                                        cropTop = nT
                                                                        cropRight = nL + w
                                                                        cropBottom = nT + h
                                                                    }
                                                                    0 -> {
                                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                                                    }
                                                                    1 -> {
                                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minSpan)
                                                                    }
                                                                    2 -> {
                                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + minSpan, 1f)
                                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                                                    }
                                                                    3 -> {
                                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minSpan)
                                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + minSpan, 1f)
                                                                    }
                                                                }
                                                            }
                                                        } while (event.changes.any { it.pressed })
                                                    } finally {
                                                        activeLoupeCorner = -1
                                                    }
                                                }
                                            }
                                        }

                                        EditorTab.SCANNER -> {
                                            // Gestos de Escáner Mágico: arrastrar cualquiera de las 4 esquinas independientemente
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val bounds = calculateImageBounds(size.toSize(), currentBmp, rotationDegrees)
                                                val touchRadius = 56.dp.toPx()

                                                val pts = listOf(
                                                    fromNorm(docQuad.topLeft, bounds),
                                                    fromNorm(docQuad.topRight, bounds),
                                                    fromNorm(docQuad.bottomRight, bounds),
                                                    fromNorm(docQuad.bottomLeft, bounds)
                                                )
                                                var activeCorner = -1
                                                var minDist = touchRadius.toDouble()
                                                pts.forEachIndexed { idx, p ->
                                                    val d = hypot((down.position.x - p.x).toDouble(), (down.position.y - p.y).toDouble())
                                                    if (d < minDist) {
                                                        minDist = d
                                                        activeCorner = idx
                                                    }
                                                }

                                                if (activeCorner != -1) {
                                                    down.consume()
                                                    activeLoupeCorner = activeCorner
                                                    try {
                                                        do {
                                                            val event = awaitPointerEvent()
                                                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                                                ?: event.changes.firstOrNull()
                                                            if (pointer != null && pointer.pressed) {
                                                                pointer.consume()
                                                                val norm = toNorm(pointer.position, bounds)
                                                                docQuad = when (activeCorner) {
                                                                    0 -> docQuad.copy(topLeft = Offset(norm.x.coerceIn(0.01f, 0.90f), norm.y.coerceIn(0.01f, 0.90f)))
                                                                    1 -> docQuad.copy(topRight = Offset(norm.x.coerceIn(0.10f, 0.99f), norm.y.coerceIn(0.01f, 0.90f)))
                                                                    2 -> docQuad.copy(bottomRight = Offset(norm.x.coerceIn(0.10f, 0.99f), norm.y.coerceIn(0.10f, 0.99f)))
                                                                    3 -> docQuad.copy(bottomLeft = Offset(norm.x.coerceIn(0.01f, 0.90f), norm.y.coerceIn(0.10f, 0.99f)))
                                                                    else -> docQuad
                                                                }
                                                            }
                                                        } while (event.changes.any { it.pressed })
                                                    } finally {
                                                        activeLoupeCorner = -1
                                                    }
                                                }
                                            }
                                        }

                                        EditorTab.MARKUP -> {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    val bounds = calculateImageBounds(size.toSize(), currentBmp, rotationDegrees)
                                                    if (bounds.contains(offset)) {
                                                        val norm = toNorm(offset, bounds)
                                                        when (activeTool) {
                                                            MarkupTool.PEN, MarkupTool.MOSAIC, MarkupTool.REDACT -> {
                                                                currentDragPoints = listOf(norm)
                                                            }
                                                            MarkupTool.ARROW, MarkupTool.RECTANGLE -> {
                                                                currentDragStart = norm
                                                                currentDragEnd = norm
                                                            }
                                                        }
                                                    }
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val bounds = calculateImageBounds(size.toSize(), currentBmp, rotationDegrees)
                                                    val norm = toNorm(change.position, bounds)
                                                    when (activeTool) {
                                                        MarkupTool.PEN, MarkupTool.MOSAIC, MarkupTool.REDACT -> {
                                                            currentDragPoints = currentDragPoints + norm
                                                        }
                                                        MarkupTool.ARROW, MarkupTool.RECTANGLE -> {
                                                            currentDragEnd = norm
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    val normThickness = strokeThickness / 1000f
                                                    when (activeTool) {
                                                        MarkupTool.PEN -> {
                                                            if (currentDragPoints.size > 1) {
                                                                actions.add(DrawAction.PathStroke(currentDragPoints, selectedColor, normThickness))
                                                            }
                                                        }
                                                        MarkupTool.MOSAIC -> {
                                                            if (currentDragPoints.isNotEmpty()) {
                                                                actions.add(DrawAction.Mosaic(currentDragPoints, 0.05f))
                                                            }
                                                        }
                                                        MarkupTool.REDACT -> {
                                                            if (currentDragPoints.isNotEmpty()) {
                                                                actions.add(DrawAction.Redact(currentDragPoints, normThickness * 3f))
                                                            }
                                                        }
                                                        MarkupTool.ARROW -> {
                                                            if (currentDragStart != null && currentDragEnd != null && currentDragStart != currentDragEnd) {
                                                                actions.add(DrawAction.Arrow(currentDragStart!!, currentDragEnd!!, selectedColor, normThickness))
                                                            }
                                                        }
                                                        MarkupTool.RECTANGLE -> {
                                                            if (currentDragStart != null && currentDragEnd != null && currentDragStart != currentDragEnd) {
                                                                actions.add(DrawAction.Rectangle(currentDragStart!!, currentDragEnd!!, selectedColor, normThickness))
                                                            }
                                                        }
                                                    }
                                                    currentDragPoints = emptyList()
                                                    currentDragStart = null
                                                    currentDragEnd = null
                                                },
                                                onDragCancel = {
                                                    currentDragPoints = emptyList()
                                                    currentDragStart = null
                                                    currentDragEnd = null
                                                }
                                            )
                                        }

                                        else -> {}
                                    }
                                }
                        ) {
                            val isFixedCropMode = activeTab == EditorTab.CROP && cropPreset.ratio != null
                            val fixedFrameRect = if (isFixedCropMode) {
                                calculateFixedCropFrame(size, cropPreset.ratio!!, 24.dp.toPx())
                            } else null

                            val bounds = if (isFixedCropMode && fixedFrameRect != null) {
                                calculateFixedImageBounds(fixedFrameRect, currentBmp, rotationDegrees, fixedCropZoom, fixedCropPan)
                            } else {
                                calculateImageBounds(size, currentBmp, rotationDegrees)
                            }

                            // Si acabamos de seleccionar una proporción fija sin haber arrastrado aún,
                            // sincronizar las coordenadas normalizadas de recorte inicial
                            if (isFixedCropMode && fixedFrameRect != null) {
                                val initL = ((fixedFrameRect.left - bounds.left) / bounds.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val initT = ((fixedFrameRect.top - bounds.top) / bounds.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val initR = ((fixedFrameRect.right - bounds.left) / bounds.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val initB = ((fixedFrameRect.bottom - bounds.top) / bounds.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                cropLeft = initL; cropTop = initT; cropRight = initR; cropBottom = initB
                            }

                            // 1. Matriz de dibujo de la imagen con rotación y espejo
                            val matrix = Matrix().apply {
                                val scaleX = bounds.width / currentBmp.width * (if (isFlippedHorizontal) -1f else 1f)
                                val scaleY = bounds.height / currentBmp.height
                                postScale(scaleX, scaleY)
                                postRotate(rotationDegrees.toFloat(), bounds.width / 2f, bounds.height / 2f)
                                postTranslate(bounds.left + if (isFlippedHorizontal) bounds.width else 0f, bounds.top)
                            }

                            val activePaint = Paint().apply {
                                isAntiAlias = true
                                isFilterBitmap = true
                                when (activeFilter) {
                                    ImageFilterMode.DOC_BW -> {
                                        val cm = ColorMatrix(floatArrayOf(
                                            2.2f, 0f, 0f, 0f, -140f,
                                            0f, 2.2f, 0f, 0f, -140f,
                                            0f, 0f, 2.2f, 0f, -140f,
                                            0f, 0f, 0f, 1f, 0f
                                        ))
                                        val gray = ColorMatrix().apply { setSaturation(0f) }
                                        cm.preConcat(gray)
                                        colorFilter = ColorMatrixColorFilter(cm)
                                    }
                                    ImageFilterMode.GRAYSCALE -> {
                                        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                                    }
                                    ImageFilterMode.ENHANCE -> {
                                        val cm = ColorMatrix(floatArrayOf(
                                            1.25f, 0f, 0f, 0f, -15f,
                                            0f, 1.25f, 0f, 0f, -15f,
                                            0f, 0f, 1.25f, 0f, -15f,
                                            0f, 0f, 0f, 1f, 0f
                                        ))
                                        cm.postConcat(ColorMatrix().apply { setSaturation(1.3f) })
                                        colorFilter = ColorMatrixColorFilter(cm)
                                    }
                                    ImageFilterMode.NONE -> {}
                                }
                            }

                            // Pintura grisácea/oscurecida para las zonas que quedan FUERA del recorte o escáner
                            val dimmedGrayPaint = Paint().apply {
                                isAntiAlias = true
                                isFilterBitmap = true
                                val gray = ColorMatrix().apply { setSaturation(0f) }
                                val dim = ColorMatrix(floatArrayOf(
                                    0.42f, 0f, 0f, 0f, 0f,
                                    0f, 0.42f, 0f, 0f, 0f,
                                    0f, 0f, 0.42f, 0f, 0f,
                                    0f, 0f, 0f, 1f, 0f
                                ))
                                dim.preConcat(gray)
                                colorFilter = ColorMatrixColorFilter(dim)
                            }

                            // Previsualizar bitmap:
                            // En CROP o SCANNER, el exterior se ve grisáceo/oscuro y el interior en color vivo
                            drawIntoCanvas { canvas ->
                                val nc = canvas.nativeCanvas
                                if (activeTab == EditorTab.CROP) {
                                    // Fondo completo en grisáceo oscurecido
                                    nc.drawBitmap(currentBmp, matrix, dimmedGrayPaint)
                                    // Interior del recuadro a todo color (fijo en 1:1/16:9... o móvil en Libre)
                                    val cTL = fixedFrameRect?.topLeft ?: fromNorm(Offset(cropLeft, cropTop), bounds)
                                    val cBR = fixedFrameRect?.bottomRight ?: fromNorm(Offset(cropRight, cropBottom), bounds)
                                    nc.save()
                                    nc.clipRect(cTL.x, cTL.y, cBR.x, cBR.y)
                                    nc.drawBitmap(currentBmp, matrix, activePaint)
                                    nc.restore()
                                } else if (activeTab == EditorTab.SCANNER) {
                                    // Fondo completo en grisáceo oscurecido
                                    nc.drawBitmap(currentBmp, matrix, dimmedGrayPaint)
                                    // Interior del polígono de 4 esquinas a todo color
                                    val pTL = fromNorm(docQuad.topLeft, bounds)
                                    val pTR = fromNorm(docQuad.topRight, bounds)
                                    val pBR = fromNorm(docQuad.bottomRight, bounds)
                                    val pBL = fromNorm(docQuad.bottomLeft, bounds)
                                    val clipPath = android.graphics.Path().apply {
                                        moveTo(pTL.x, pTL.y)
                                        lineTo(pTR.x, pTR.y)
                                        lineTo(pBR.x, pBR.y)
                                        lineTo(pBL.x, pBL.y)
                                        close()
                                    }
                                    nc.save()
                                    nc.clipPath(clipPath)
                                    nc.drawBitmap(currentBmp, matrix, activePaint)
                                    nc.restore()
                                } else {
                                    nc.drawBitmap(currentBmp, matrix, activePaint)
                                }
                            }

                            // 2. Dibujar acciones guardadas en el historial
                            for (action in actions) {
                                renderAction(action, bounds)
                            }

                            // 3. Dibujar acción en curso (arrastre activo en MARKUP)
                            if (currentDragPoints.isNotEmpty()) {
                                when (activeTool) {
                                    MarkupTool.PEN -> {
                                        val normThickness = strokeThickness / 1000f
                                        renderAction(DrawAction.PathStroke(currentDragPoints, selectedColor, normThickness), bounds)
                                    }
                                    MarkupTool.MOSAIC -> {
                                        renderAction(DrawAction.Mosaic(currentDragPoints, 0.05f), bounds)
                                    }
                                    MarkupTool.REDACT -> {
                                        val normThickness = strokeThickness / 1000f
                                        renderAction(DrawAction.Redact(currentDragPoints, normThickness * 3f), bounds)
                                    }
                                    else -> {}
                                }
                            } else if (currentDragStart != null && currentDragEnd != null) {
                                val normThickness = strokeThickness / 1000f
                                when (activeTool) {
                                    MarkupTool.ARROW -> {
                                        renderAction(DrawAction.Arrow(currentDragStart!!, currentDragEnd!!, selectedColor, normThickness), bounds)
                                    }
                                    MarkupTool.RECTANGLE -> {
                                        renderAction(DrawAction.Rectangle(currentDragStart!!, currentDragEnd!!, selectedColor, normThickness), bounds)
                                    }
                                    else -> {}
                                }
                            }

                            // 4. Overlay visual del marco de Recorte (regla de tercios + 4 esquinas en L)
                            if (activeTab == EditorTab.CROP) {
                                val cTL = fixedFrameRect?.topLeft ?: fromNorm(Offset(cropLeft, cropTop), bounds)
                                val cBR = fixedFrameRect?.bottomRight ?: fromNorm(Offset(cropRight, cropBottom), bounds)
                                val rectW = (cBR.x - cTL.x).coerceAtLeast(1f)
                                val rectH = (cBR.y - cTL.y).coerceAtLeast(1f)

                                // Borde principal
                                drawRect(
                                    color = FlashCyan,
                                    topLeft = cTL,
                                    size = Size(rectW, rectH),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                // Rejilla de regla de tercios (3x3)
                                val gridColor = Color.White.copy(alpha = 0.45f)
                                val gridStroke = 1.dp.toPx()
                                for (i in 1..2) {
                                    val vx = cTL.x + rectW * (i / 3f)
                                    drawLine(gridColor, Offset(vx, cTL.y), Offset(vx, cBR.y), strokeWidth = gridStroke)
                                    val hy = cTL.y + rectH * (i / 3f)
                                    drawLine(gridColor, Offset(cTL.x, hy), Offset(cBR.x, hy), strokeWidth = gridStroke)
                                }
                                // 4 escuadras gruesas en las esquinas para agarrar fácilmente
                                val arm = 22.dp.toPx().coerceAtMost(minOf(rectW, rectH) / 2.2f)
                                val cornerStroke = 4.dp.toPx()
                                // TL
                                drawLine(FlashCyan, cTL, Offset(cTL.x + arm, cTL.y), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                drawLine(FlashCyan, cTL, Offset(cTL.x, cTL.y + arm), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                // TR
                                val cTR = Offset(cBR.x, cTL.y)
                                drawLine(FlashCyan, cTR, Offset(cTR.x - arm, cTR.y), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                drawLine(FlashCyan, cTR, Offset(cTR.x, cTR.y + arm), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                // BR
                                drawLine(FlashCyan, cBR, Offset(cBR.x - arm, cBR.y), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                drawLine(FlashCyan, cBR, Offset(cBR.x, cBR.y - arm), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                // BL
                                val cBL = Offset(cTL.x, cBR.y)
                                drawLine(FlashCyan, cBL, Offset(cBL.x + arm, cBL.y), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                                drawLine(FlashCyan, cBL, Offset(cBL.x, cBL.y - arm), strokeWidth = cornerStroke, cap = StrokeCap.Round)
                            }

                            // 5. Overlay visual del Escáner Mágico (polígono de 4 esquinas libres)
                            if (activeTab == EditorTab.SCANNER) {
                                val pTL = fromNorm(docQuad.topLeft, bounds)
                                val pTR = fromNorm(docQuad.topRight, bounds)
                                val pBR = fromNorm(docQuad.bottomRight, bounds)
                                val pBL = fromNorm(docQuad.bottomLeft, bounds)

                                val edgeStroke = 2.5.dp.toPx()
                                drawLine(FlashGreen, pTL, pTR, strokeWidth = edgeStroke)
                                drawLine(FlashGreen, pTR, pBR, strokeWidth = edgeStroke)
                                drawLine(FlashGreen, pBR, pBL, strokeWidth = edgeStroke)
                                drawLine(FlashGreen, pBL, pTL, strokeWidth = edgeStroke)

                                listOf(pTL, pTR, pBR, pBL).forEach { corner ->
                                    drawCircle(
                                        color = FlashCyan.copy(alpha = 0.25f),
                                        radius = 18.dp.toPx(),
                                        center = corner
                                    )
                                    drawCircle(
                                        color = SurfaceDark,
                                        radius = 11.dp.toPx(),
                                        center = corner
                                    )
                                    drawCircle(
                                        color = FlashCyan,
                                        radius = 11.dp.toPx(),
                                        center = corner,
                                        style = Stroke(width = 2.5.dp.toPx())
                                    )
                                    drawCircle(
                                        color = FlashGreen,
                                        radius = 3.dp.toPx(),
                                        center = corner
                                    )
                                }
                            }

                            // 6. Lupa de precisión (zoom 2.8x) en la esquina CONTRARIA a la esquina que se está tocando
                            if (activeLoupeCorner in 0..3 && (activeTab == EditorTab.SCANNER || (activeTab == EditorTab.CROP && cropPreset.ratio == null))) {
                                val targetCornerPx = if (activeTab == EditorTab.SCANNER) {
                                    when (activeLoupeCorner) {
                                        0 -> fromNorm(docQuad.topLeft, bounds)
                                        1 -> fromNorm(docQuad.topRight, bounds)
                                        2 -> fromNorm(docQuad.bottomRight, bounds)
                                        else -> fromNorm(docQuad.bottomLeft, bounds)
                                    }
                                } else {
                                    when (activeLoupeCorner) {
                                        0 -> fromNorm(Offset(cropLeft, cropTop), bounds)
                                        1 -> fromNorm(Offset(cropRight, cropTop), bounds)
                                        2 -> fromNorm(Offset(cropRight, cropBottom), bounds)
                                        else -> fromNorm(Offset(cropLeft, cropBottom), bounds)
                                    }
                                }

                                val loupeRadius = 56.dp.toPx()
                                val loupeMargin = 16.dp.toPx()
                                // Esquina contraria:
                                // 0 (TL) -> Bottom-Right, 1 (TR) -> Bottom-Left, 2 (BR) -> Top-Left, 3 (BL) -> Top-Right
                                val loupeCenter = when (activeLoupeCorner) {
                                    0 -> Offset(size.width - loupeMargin - loupeRadius, size.height - loupeMargin - loupeRadius)
                                    1 -> Offset(loupeMargin + loupeRadius, size.height - loupeMargin - loupeRadius)
                                    2 -> Offset(loupeMargin + loupeRadius, loupeMargin + loupeRadius)
                                    else -> Offset(size.width - loupeMargin - loupeRadius, loupeMargin + loupeRadius)
                                }

                                val zoomFactor = 2.8f
                                val loupeMatrix = Matrix(matrix).apply {
                                    postScale(zoomFactor, zoomFactor, targetCornerPx.x, targetCornerPx.y)
                                    postTranslate(loupeCenter.x - targetCornerPx.x, loupeCenter.y - targetCornerPx.y)
                                }

                                drawIntoCanvas { canvas ->
                                    val nc = canvas.nativeCanvas
                                    val clipCircle = android.graphics.Path().apply {
                                        addCircle(loupeCenter.x, loupeCenter.y, loupeRadius, android.graphics.Path.Direction.CW)
                                    }
                                    nc.save()
                                    nc.clipPath(clipCircle)
                                    nc.drawColor(android.graphics.Color.parseColor("#0A0E17"))
                                    nc.drawBitmap(currentBmp, loupeMatrix, activePaint)
                                    nc.restore()
                                }

                                // Mira telescópica en el centro exacto de la lupa
                                val crossLen = 14.dp.toPx()
                                val crossStroke = 1.5.dp.toPx()
                                drawLine(
                                    color = FlashCyan,
                                    start = Offset(loupeCenter.x - crossLen, loupeCenter.y),
                                    end = Offset(loupeCenter.x + crossLen, loupeCenter.y),
                                    strokeWidth = crossStroke
                                )
                                drawLine(
                                    color = FlashCyan,
                                    start = Offset(loupeCenter.x, loupeCenter.y - crossLen),
                                    end = Offset(loupeCenter.x, loupeCenter.y + crossLen),
                                    strokeWidth = crossStroke
                                )
                                drawCircle(
                                    color = FlashGreen,
                                    radius = 3.dp.toPx(),
                                    center = loupeCenter
                                )
                                // Aro exterior Cyberpunk de la lupa
                                drawCircle(
                                    color = FlashCyan,
                                    radius = loupeRadius,
                                    center = loupeCenter,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }
                        }

                        if (isProcessingScan) {
                            CircularProgressIndicator(color = FlashCyan)
                        }
                    } else {
                        CircularProgressIndicator(color = FlashCyan)
                    }
                }

                // Panel Inferior de Herramientas (Estilo Cyberpunk)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark)
                        .padding(12.dp)
                ) {
                    // Contenido contextual según la pestaña activa
                    when (activeTab) {
                        EditorTab.CROP -> {
                            // Selector de proporciones rápidas (Libre, 1:1, 4:3, 3:4, 16:9, 9:16, A4)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (preset in CropAspectPreset.values()) {
                                    FilterBadge(
                                        label = preset.label,
                                        selected = cropPreset == preset,
                                        onClick = { applyCropPreset(preset, workingBitmap) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ActionButton(
                                    icon = Icons.Default.Undo,
                                    text = "Restablecer",
                                    onClick = {
                                        cropPreset = CropAspectPreset.FREE
                                        fixedCropZoom = 1f
                                        fixedCropPan = Offset.Zero
                                        cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                                    }
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val bmp = workingBitmap ?: return@clickable
                                            isProcessingScan = true
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val baked = getBakedBitmap(bmp)
                                                val cropped = DocumentScannerHelper.cropBitmapNormalized(
                                                    baked, cropLeft, cropTop, cropRight, cropBottom
                                                )
                                                withContext(Dispatchers.Main) {
                                                    bitmapUndoStack.add(bmp)
                                                    workingBitmap = cropped
                                                    rotationDegrees = 0
                                                    isFlippedHorizontal = false
                                                    actions.clear()
                                                    cropPreset = CropAspectPreset.FREE
                                                    fixedCropZoom = 1f
                                                    fixedCropPan = Offset.Zero
                                                    cropLeft = 0.05f; cropTop = 0.05f; cropRight = 0.95f; cropBottom = 0.95f
                                                    hasAutoDetectedScanner = false
                                                    isProcessingScan = false
                                                    Toast.makeText(context, "✂️ Recorte aplicado (${cropped.width}×${cropped.height})", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                    color = FlashCyan,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = BgDark, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Aplicar recorte", color = BgDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        EditorTab.SCANNER -> {
                            Text(
                                text = "Arrastra las 4 esquinas al borde del documento/cartel y pulsa Enderezar",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ActionButton(
                                    icon = Icons.Default.AutoFixHigh,
                                    text = "Auto-detectar",
                                    onClick = {
                                        val bmp = workingBitmap ?: return@ActionButton
                                        isProcessingScan = true
                                        coroutineScope.launch(Dispatchers.IO) {
                                            val baked = getBakedBitmap(bmp)
                                            val detected = DocumentScannerHelper.detectDocumentCorners(baked)
                                            withContext(Dispatchers.Main) {
                                                docQuad = detected
                                                isProcessingScan = false
                                                Toast.makeText(context, "✨ Bordes detectados", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                )

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val bmp = workingBitmap ?: return@clickable
                                            isProcessingScan = true
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val baked = getBakedBitmap(bmp)
                                                val warped = DocumentScannerHelper.warpPerspectiveDocument(baked, docQuad)
                                                withContext(Dispatchers.Main) {
                                                    bitmapUndoStack.add(bmp)
                                                    workingBitmap = warped
                                                    rotationDegrees = 0
                                                    isFlippedHorizontal = false
                                                    actions.clear()
                                                    docQuad = DocumentQuad()
                                                    isProcessingScan = false
                                                    activeTab = EditorTab.FILTERS
                                                    Toast.makeText(context, "📄 Documento enderezado", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                    color = FlashCyan,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.DocumentScanner, contentDescription = null, tint = BgDark, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Enderezar", color = BgDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val bmp = workingBitmap ?: return@clickable
                                            isProcessingScan = true
                                            coroutineScope.launch(Dispatchers.IO) {
                                                val baked = getBakedBitmap(bmp)
                                                val warped = DocumentScannerHelper.warpPerspectiveDocument(baked, docQuad)
                                                withContext(Dispatchers.Main) {
                                                    bitmapUndoStack.add(bmp)
                                                    workingBitmap = warped
                                                    rotationDegrees = 0
                                                    isFlippedHorizontal = false
                                                    actions.clear()
                                                    activeFilter = ImageFilterMode.DOC_BW
                                                    docQuad = DocumentQuad()
                                                    isProcessingScan = false
                                                    activeTab = EditorTab.FILTERS
                                                    Toast.makeText(context, "🖨️ Escaneado en B/N listo", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                    color = FlashGreen,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = BgDark, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Escanear B/N", color = BgDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        EditorTab.MARKUP -> {
                            // Sub-barra de herramientas: Pincel, Flecha, Caja, Censura, Tachador
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolIconBadge(
                                    icon = Icons.Default.TrendingFlat,
                                    label = "Flecha",
                                    selected = activeTool == MarkupTool.ARROW,
                                    onClick = { activeTool = MarkupTool.ARROW }
                                )
                                ToolIconBadge(
                                    icon = Icons.Default.Draw,
                                    label = "Pincel",
                                    selected = activeTool == MarkupTool.PEN,
                                    onClick = { activeTool = MarkupTool.PEN }
                                )
                                ToolIconBadge(
                                    icon = Icons.Default.Crop,
                                    label = "Recuadro",
                                    selected = activeTool == MarkupTool.RECTANGLE,
                                    onClick = { activeTool = MarkupTool.RECTANGLE }
                                )
                                ToolIconBadge(
                                    icon = Icons.Default.Lock,
                                    label = "Pixelar",
                                    selected = activeTool == MarkupTool.MOSAIC,
                                    onClick = { activeTool = MarkupTool.MOSAIC }
                                )
                                ToolIconBadge(
                                    icon = Icons.Default.BorderColor,
                                    label = "Tachar",
                                    selected = activeTool == MarkupTool.REDACT,
                                    onClick = { activeTool = MarkupTool.REDACT }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Paleta de colores y grosor si la herramienta lo permite
                            if (activeTool != MarkupTool.MOSAIC && activeTool != MarkupTool.REDACT) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Colores
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (color in palette) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .clickable { selectedColor = color }
                                                    .border(
                                                        width = if (selectedColor == color) 2.dp else 1.dp,
                                                        color = if (selectedColor == color) Color.White else Color.Black.copy(alpha = 0.4f),
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }

                                    // Selector de grosor
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ThicknessBadge("Fino", 4f, strokeThickness) { strokeThickness = 4f }
                                        ThicknessBadge("Medio", 8f, strokeThickness) { strokeThickness = 8f }
                                        ThicknessBadge("Grueso", 14f, strokeThickness) { strokeThickness = 14f }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (activeTool == MarkupTool.MOSAIC) "Desliza el dedo sobre caras, DNI o matrículas para pixelar" else "Pasa el rotulador para ocultar datos confidenciales",
                                    color = FlashAmber,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                        }

                        EditorTab.ROTATE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ActionButton(
                                    icon = Icons.Default.RotateRight,
                                    text = "Girar 90°",
                                    onClick = { rotationDegrees = (rotationDegrees + 90) % 360 }
                                )
                                ActionButton(
                                    icon = Icons.Default.Flip,
                                    text = "Espejo",
                                    onClick = { isFlippedHorizontal = !isFlippedHorizontal }
                                )
                                ActionButton(
                                    icon = Icons.Default.Undo,
                                    text = "Restablecer",
                                    onClick = {
                                        rotationDegrees = 0
                                        isFlippedHorizontal = false
                                    }
                                )
                            }
                        }

                        EditorTab.FILTERS -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (mode in ImageFilterMode.values()) {
                                    FilterBadge(
                                        label = mode.label,
                                        selected = activeFilter == mode,
                                        onClick = { activeFilter = mode }
                                    )
                                }
                            }
                        }

                        EditorTab.RESIZE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QualityBadge("Original", 0, exportResolutionMaxDim) { exportResolutionMaxDim = 0 }
                                QualityBadge("1080p (FHD)", 1920, exportResolutionMaxDim) { exportResolutionMaxDim = 1920 }
                                QualityBadge("720p (Rápido)", 1280, exportResolutionMaxDim) { exportResolutionMaxDim = 1280 }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selector de Pestaña Principal (Recortar / Escáner / Anotar / Girar / Filtros / Tamaño)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceDarkVariant)
                            .horizontalScroll(rememberScrollState())
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TabBadge("Recortar", Icons.Default.Crop, activeTab == EditorTab.CROP) { activeTab = EditorTab.CROP }
                        TabBadge("Escáner", Icons.Default.DocumentScanner, activeTab == EditorTab.SCANNER) { activeTab = EditorTab.SCANNER }
                        TabBadge("Anotar", Icons.Default.Draw, activeTab == EditorTab.MARKUP) { activeTab = EditorTab.MARKUP }
                        TabBadge("Girar", Icons.Default.RotateRight, activeTab == EditorTab.ROTATE) { activeTab = EditorTab.ROTATE }
                        TabBadge("Filtros", Icons.Default.Filter, activeTab == EditorTab.FILTERS) { activeTab = EditorTab.FILTERS }
                        TabBadge("Tamaño", Icons.Default.PhotoSizeSelectActual, activeTab == EditorTab.RESIZE) { activeTab = EditorTab.RESIZE }
                    }
                }
            }
        }
    }
}

// =========================================================================
// Helpers de UI para el Editor
// =========================================================================

@Composable
private fun ToolIconBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(if (selected) FlashCyan.copy(alpha = 0.2f) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) FlashCyan else TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = if (selected) FlashCyan else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun TabBadge(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .background(if (selected) FlashCyan else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) BgDark else TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = if (selected) BgDark else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ThicknessBadge(
    label: String,
    thickness: Float,
    current: Float,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = if (current == thickness) FlashCyan.copy(alpha = 0.2f) else SurfaceDarkVariant,
        border = BorderStroke(1.dp, if (current == thickness) FlashCyan else BorderDark)
    ) {
        Text(
            text = label,
            color = if (current == thickness) FlashCyan else TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = SurfaceDarkVariant,
        border = BorderStroke(1.dp, BorderDark)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = FlashCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = text, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FilterBadge(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) FlashCyan.copy(alpha = 0.25f) else SurfaceDarkVariant,
        border = BorderStroke(1.dp, if (selected) FlashCyan else BorderDark)
    ) {
        Text(
            text = label,
            color = if (selected) FlashCyan else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun QualityBadge(
    label: String,
    maxDim: Int,
    current: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (current == maxDim) FlashCyan.copy(alpha = 0.25f) else SurfaceDarkVariant,
        border = BorderStroke(1.dp, if (current == maxDim) FlashCyan else BorderDark)
    ) {
        Text(
            text = label,
            color = if (current == maxDim) FlashCyan else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (current == maxDim) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

// =========================================================================
// Funciones de Dibujo en Compose Canvas
// =========================================================================

private fun androidx.compose.ui.graphics.drawscope.DrawScope.renderAction(action: DrawAction, bounds: Rect) {
    when (action) {
        is DrawAction.PathStroke -> {
            if (action.points.size > 1) {
                val realThickness = action.strokeWidthNorm * bounds.width
                for (i in 0 until action.points.size - 1) {
                    val p1 = fromNorm(action.points[i], bounds)
                    val p2 = fromNorm(action.points[i + 1], bounds)
                    drawLine(
                        color = action.color,
                        start = p1,
                        end = p2,
                        strokeWidth = realThickness,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        is DrawAction.Arrow -> {
            val p1 = fromNorm(action.start, bounds)
            val p2 = fromNorm(action.end, bounds)
            val realThickness = action.strokeWidthNorm * bounds.width
            drawLine(
                color = action.color,
                start = p1,
                end = p2,
                strokeWidth = realThickness,
                cap = StrokeCap.Round
            )
            // Cabeza de la flecha
            val angle = atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble())
            val headLen = (realThickness * 2.8f + 14f).toDouble()
            val arrowAngle = Math.PI / 6.0 // 30 grados
            val wing1 = Offset(
                (p2.x - headLen * cos(angle - arrowAngle)).toFloat(),
                (p2.y - headLen * sin(angle - arrowAngle)).toFloat()
            )
            val wing2 = Offset(
                (p2.x - headLen * cos(angle + arrowAngle)).toFloat(),
                (p2.y - headLen * sin(angle + arrowAngle)).toFloat()
            )
            drawLine(color = action.color, start = p2, end = wing1, strokeWidth = realThickness, cap = StrokeCap.Round)
            drawLine(color = action.color, start = p2, end = wing2, strokeWidth = realThickness, cap = StrokeCap.Round)
        }
        is DrawAction.Rectangle -> {
            val p1 = fromNorm(action.start, bounds)
            val p2 = fromNorm(action.end, bounds)
            val left = minOf(p1.x, p2.x)
            val top = minOf(p1.y, p2.y)
            val w = kotlin.math.abs(p2.x - p1.x)
            val h = kotlin.math.abs(p2.y - p1.y)
            val realThickness = action.strokeWidthNorm * bounds.width
            drawRect(
                color = action.color,
                topLeft = Offset(left, top),
                size = Size(w, h),
                style = Stroke(width = realThickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        is DrawAction.Mosaic -> {
            // Previsualización de censura pixelada sobre el canvas
            val blockSize = 14f
            for (pt in action.points) {
                val center = fromNorm(pt, bounds)
                val rad = action.radiusNorm * bounds.width
                val left = center.x - rad
                val top = center.y - rad
                var cy = top
                while (cy < top + rad * 2) {
                    var cx = left
                    while (cx < left + rad * 2) {
                        drawRect(
                            color = Color(0x992B3A4F),
                            topLeft = Offset(cx, cy),
                            size = Size(blockSize - 1f, blockSize - 1f)
                        )
                        cx += blockSize
                    }
                    cy += blockSize
                }
            }
        }
        is DrawAction.Redact -> {
            val realThickness = action.strokeWidthNorm * bounds.width
            for (i in 0 until action.points.size - 1) {
                val p1 = fromNorm(action.points[i], bounds)
                val p2 = fromNorm(action.points[i + 1], bounds)
                drawLine(
                    color = Color.Black.copy(alpha = 0.95f),
                    start = p1,
                    end = p2,
                    strokeWidth = realThickness,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun calculateImageBounds(canvasSize: Size, bmp: Bitmap, rotation: Int): Rect {
    val isRotated90 = (rotation % 180) != 0
    val bmpW = if (isRotated90) bmp.height.toFloat() else bmp.width.toFloat()
    val bmpH = if (isRotated90) bmp.width.toFloat() else bmp.height.toFloat()
    val bmpAspect = bmpW / bmpH
    val canvasAspect = canvasSize.width / canvasSize.height

    val (w, h) = if (canvasAspect > bmpAspect) {
        Pair(canvasSize.height * bmpAspect, canvasSize.height)
    } else {
        Pair(canvasSize.width, canvasSize.width / bmpAspect)
    }
    val left = (canvasSize.width - w) / 2f
    val top = (canvasSize.height - h) / 2f
    return Rect(left, top, left + w, top + h)
}

private fun toNorm(pt: Offset, bounds: Rect): Offset {
    val nx = ((pt.x - bounds.left) / bounds.width).coerceIn(0f, 1f)
    val ny = ((pt.y - bounds.top) / bounds.height).coerceIn(0f, 1f)
    return Offset(nx, ny)
}

private fun fromNorm(norm: Offset, bounds: Rect): Offset {
    return Offset(bounds.left + norm.x * bounds.width, bounds.top + norm.y * bounds.height)
}

// =========================================================================
// Procesamiento de Bitmap y Guardado Final
// =========================================================================

private fun loadSafeBitmap(context: Context, uri: Uri, maxDim: Int = 2560): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
        var inSampleSize = 1
        while (options.outWidth / inSampleSize > maxDim || options.outHeight / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return null

        // Corregir orientación EXIF si está girada en origen
        val exif = context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) }
        val rotation = when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
    } catch (_: Exception) {
        null
    }
}

private fun saveEditedImage(
    context: Context,
    sourceItem: MediaItem,
    baseBitmap: Bitmap,
    actions: List<DrawAction>,
    rotation: Int,
    flipped: Boolean,
    filter: ImageFilterMode,
    maxDim: Int
): File? {
    return try {
        // 1. Aplicar rotación y espejo
        var processed = if (rotation != 0 || flipped) {
            val matrix = Matrix().apply {
                if (flipped) postScale(-1f, 1f)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            Bitmap.createBitmap(baseBitmap, 0, 0, baseBitmap.width, baseBitmap.height, matrix, true)
        } else {
            baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        }

        // 2. Aplicar filtro si se seleccionó
        processed = when (filter) {
            ImageFilterMode.DOC_BW -> applyDocumentFilter(processed)
            ImageFilterMode.GRAYSCALE -> applyGrayscaleFilter(processed)
            ImageFilterMode.ENHANCE -> applyEnhanceFilter(processed)
            ImageFilterMode.NONE -> processed
        }

        // 3. Renderizar acciones de dibujo y censura pixelada sobre el bitmap nativo
        val canvas = Canvas(processed)
        val paint = Paint().apply {
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val bmpBounds = Rect(0f, 0f, processed.width.toFloat(), processed.height.toFloat())

        for (action in actions) {
            when (action) {
                is DrawAction.PathStroke -> {
                    if (action.points.size > 1) {
                        paint.color = action.color.toArgb()
                        paint.strokeWidth = action.strokeWidthNorm * bmpBounds.width
                        paint.style = Paint.Style.STROKE
                        val path = android.graphics.Path()
                        val p0 = fromNorm(action.points[0], bmpBounds)
                        path.moveTo(p0.x, p0.y)
                        for (i in 1 until action.points.size) {
                            val pt = fromNorm(action.points[i], bmpBounds)
                            path.lineTo(pt.x, pt.y)
                        }
                        canvas.drawPath(path, paint)
                    }
                }
                is DrawAction.Arrow -> {
                    paint.color = action.color.toArgb()
                    val strokeW = action.strokeWidthNorm * bmpBounds.width
                    paint.strokeWidth = strokeW
                    paint.style = Paint.Style.STROKE
                    val p1 = fromNorm(action.start, bmpBounds)
                    val p2 = fromNorm(action.end, bmpBounds)
                    canvas.drawLine(p1.x, p1.y, p2.x, p2.y, paint)

                    val angle = atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble())
                    val headLen = (strokeW * 3f + 20f).toDouble()
                    val arrowAngle = Math.PI / 6.0
                    val wing1X = (p2.x - headLen * cos(angle - arrowAngle)).toFloat()
                    val wing1Y = (p2.y - headLen * sin(angle - arrowAngle)).toFloat()
                    val wing2X = (p2.x - headLen * cos(angle + arrowAngle)).toFloat()
                    val wing2Y = (p2.y - headLen * sin(angle + arrowAngle)).toFloat()
                    canvas.drawLine(p2.x, p2.y, wing1X, wing1Y, paint)
                    canvas.drawLine(p2.x, p2.y, wing2X, wing2Y, paint)
                }
                is DrawAction.Rectangle -> {
                    paint.color = action.color.toArgb()
                    val strokeW = action.strokeWidthNorm * bmpBounds.width
                    paint.strokeWidth = strokeW
                    paint.style = Paint.Style.STROKE
                    val p1 = fromNorm(action.start, bmpBounds)
                    val p2 = fromNorm(action.end, bmpBounds)
                    canvas.drawRect(minOf(p1.x, p2.x), minOf(p1.y, p2.y), maxOf(p1.x, p2.x), maxOf(p1.y, p2.y), paint)
                }
                is DrawAction.Mosaic -> {
                    // Pixelado real en los píxeles del bitmap
                    val pixelRadius = (action.radiusNorm * bmpBounds.width).toInt().coerceAtLeast(10)
                    for (pt in action.points) {
                        val center = fromNorm(pt, bmpBounds)
                        pixelateRegion(processed, center.x.toInt(), center.y.toInt(), pixelRadius, blockSize = 24)
                    }
                }
                is DrawAction.Redact -> {
                    paint.color = android.graphics.Color.BLACK
                    paint.strokeWidth = action.strokeWidthNorm * bmpBounds.width
                    paint.style = Paint.Style.STROKE
                    val path = android.graphics.Path()
                    val p0 = fromNorm(action.points[0], bmpBounds)
                    path.moveTo(p0.x, p0.y)
                    for (i in 1 until action.points.size) {
                        val pt = fromNorm(action.points[i], bmpBounds)
                        path.lineTo(pt.x, pt.y)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        // 4. Redimensionar si se solicitó calidad FHD o HD
        if (maxDim > 0 && (processed.width > maxDim || processed.height > maxDim)) {
            val scale = minOf(maxDim.toFloat() / processed.width, maxDim.toFloat() / processed.height)
            val newW = (processed.width * scale).toInt()
            val newH = (processed.height * scale).toInt()
            processed = Bitmap.createScaledBitmap(processed, newW, newH, true)
        }

        // 5. Guardar en carpeta pública Pictures/FlashGallery
        val picturesDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "FlashGallery")
        if (!picturesDir.exists()) {
            picturesDir.mkdirs()
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val rawName = sourceItem.name.substringBeforeLast(".")
        val targetFile = File(picturesDir, "${rawName}_edit_${timeStamp}.jpg")

        FileOutputStream(targetFile).use { out ->
            processed.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        // 6. Indexar inmediatamente con MediaScanner para que aparezca en la galería
        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf("image/jpeg"),
            null
        )

        targetFile
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun pixelateRegion(bitmap: Bitmap, centerX: Int, centerY: Int, radius: Int, blockSize: Int = 20) {
    val left = (centerX - radius).coerceIn(0, bitmap.width - 1)
    val right = (centerX + radius).coerceIn(0, bitmap.width)
    val top = (centerY - radius).coerceIn(0, bitmap.height - 1)
    val bottom = (centerY + radius).coerceIn(0, bitmap.height)
    if (right <= left || bottom <= top) return

    val w = right - left
    val h = bottom - top
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, left, top, w, h)

    for (y in 0 until h step blockSize) {
        for (x in 0 until w step blockSize) {
            val blockW = minOf(blockSize, w - x)
            val blockH = minOf(blockSize, h - y)

            var r = 0L; var g = 0L; var b = 0L; var count = 0
            for (by in 0 until blockH) {
                for (bx in 0 until blockW) {
                    val color = pixels[(y + by) * w + (x + bx)]
                    r += android.graphics.Color.red(color)
                    g += android.graphics.Color.green(color)
                    b += android.graphics.Color.blue(color)
                    count++
                }
            }
            if (count > 0) {
                val avgColor = android.graphics.Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
                for (by in 0 until blockH) {
                    for (bx in 0 until blockW) {
                        pixels[(y + by) * w + (x + bx)] = avgColor
                    }
                }
            }
        }
    }
    bitmap.setPixels(pixels, 0, w, left, top, w, h)
}

private fun applyDocumentFilter(bitmap: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint().apply {
        val cm = ColorMatrix(floatArrayOf(
            2.2f, 0f, 0f, 0f, -140f,
            0f, 2.2f, 0f, 0f, -140f,
            0f, 0f, 2.2f, 0f, -140f,
            0f, 0f, 0f, 1f, 0f
        ))
        val gray = ColorMatrix().apply { setSaturation(0f) }
        cm.preConcat(gray)
        colorFilter = ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return result
}

private fun applyGrayscaleFilter(bitmap: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint().apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return result
}

private fun applyEnhanceFilter(bitmap: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paint = Paint().apply {
        val cm = ColorMatrix(floatArrayOf(
            1.25f, 0f, 0f, 0f, -15f,
            0f, 1.25f, 0f, 0f, -15f,
            0f, 0f, 1.25f, 0f, -15f,
            0f, 0f, 0f, 1f, 0f
        ))
        cm.postConcat(ColorMatrix().apply { setSaturation(1.3f) })
        colorFilter = ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(bitmap, 0f, 0f, paint)
    return result
}

private fun Color.toArgb(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}
