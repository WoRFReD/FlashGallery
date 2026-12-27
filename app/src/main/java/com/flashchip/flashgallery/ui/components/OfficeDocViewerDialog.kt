// Version 1.30 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CoPresent
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.flashchip.flashgallery.data.DocPage
import com.flashchip.flashgallery.data.DocParagraph
import com.flashchip.flashgallery.data.DocTableCell
import com.flashchip.flashgallery.data.DocTextRun
import com.flashchip.flashgallery.data.OfficeContent
import com.flashchip.flashgallery.data.OfficeDocumentParser
import com.flashchip.flashgallery.data.SheetData
import com.flashchip.flashgallery.data.SlideData
import java.io.File
import com.flashchip.flashgallery.model.DocItem
import com.flashchip.flashgallery.ui.theme.BgDark
import com.flashchip.flashgallery.ui.theme.BorderDark
import com.flashchip.flashgallery.ui.theme.FlashAmber
import com.flashchip.flashgallery.ui.theme.FlashCyan
import com.flashchip.flashgallery.ui.theme.FlashGreen
import com.flashchip.flashgallery.ui.theme.FlashPurple
import com.flashchip.flashgallery.ui.theme.FlashRed
import com.flashchip.flashgallery.ui.theme.SurfaceDark
import com.flashchip.flashgallery.ui.theme.SurfaceDarkVariant
import com.flashchip.flashgallery.ui.theme.TextPrimary
import com.flashchip.flashgallery.ui.theme.TextSecondary
import com.flashchip.flashgallery.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val WordBlue = Color(0xFF2B579A)
private val ExcelGreen = Color(0xFF217346)
private val PptOrange = Color(0xFFD24726)

@Composable
fun OfficeDocViewerDialog(
    doc: DocItem,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var officeContent by remember { mutableStateOf<OfficeContent?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSheetIndex by remember { mutableIntStateOf(0) }

    val lazyListState = rememberLazyListState()

    // Carga y análisis asíncrono del archivo Office (extrayendo imágenes DOCX en caché)
    LaunchedEffect(doc.file) {
        isLoading = true
        withContext(Dispatchers.IO) {
            officeContent = OfficeDocumentParser.parse(doc, context.cacheDir)
        }
        isLoading = false
    }

    val ext = doc.extension.lowercase()
    val (themeColor, typeIcon, typeLabel) = when (ext) {
        "docx", "doc", "odt", "rtf" -> Triple(WordBlue, Icons.Default.Article, "Documento de texto")
        "xlsx", "xls", "ods", "csv" -> Triple(ExcelGreen, Icons.Default.TableChart, "Hoja de cálculo")
        "pptx", "ppt", "odp" -> Triple(PptOrange, Icons.Default.CoPresent, "Presentación")
        else -> Triple(FlashCyan, Icons.Default.Article, "Documento Office")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = BgDark
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // TopBar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SurfaceDarkVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(themeColor.copy(alpha = 0.2f))
                                .border(1.dp, themeColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = null,
                                tint = themeColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = doc.name,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.extension.uppercase()} • ${doc.sizeFormatted} • $typeLabel",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Botones de acción TopBar
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Buscar
                        IconButton(
                            onClick = { isSearchOpen = !isSearchOpen },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = if (isSearchOpen) FlashCyan else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Copiar texto
                        IconButton(
                            onClick = {
                                val allText = extractAllText(officeContent)
                                if (allText.isNotBlank()) {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText(doc.name, allText))
                                    Toast.makeText(context, "Texto copiado al portapapeles", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No hay texto para copiar", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copiar texto",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Compartir archivo
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Compartir",
                                tint = TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Abrir con aplicación externa (Word, Excel, WPS Office)
                        IconButton(
                            onClick = onOpenExternal,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Abrir con...",
                                tint = FlashCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Barra de búsqueda desplegable
                AnimatedVisibility(
                    visible = isSearchOpen,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceDarkVariant)
                            .border(1.dp, BorderDark)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = FlashCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(FlashCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text("Buscar texto en el documento...", color = TextTertiary, fontSize = 13.sp)
                                }
                                innerTextField()
                            }
                        )
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Contenido del documento
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BgDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = themeColor)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Procesando $typeLabel...",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    when (val content = officeContent) {
                        is OfficeContent.Document -> {
                            WordDocumentView(
                                content = content,
                                searchQuery = searchQuery,
                                themeColor = themeColor,
                                onOpenExternal = onOpenExternal
                            )
                        }
                        is OfficeContent.Spreadsheet -> {
                            SpreadsheetView(
                                content = content,
                                selectedSheetIndex = selectedSheetIndex,
                                onSheetSelect = { selectedSheetIndex = it },
                                searchQuery = searchQuery,
                                themeColor = themeColor,
                                onOpenExternal = onOpenExternal
                            )
                        }
                        is OfficeContent.Presentation -> {
                            PresentationView(
                                content = content,
                                searchQuery = searchQuery,
                                themeColor = themeColor,
                                onOpenExternal = onOpenExternal
                            )
                        }
                        is OfficeContent.FallbackText -> {
                            FallbackView(
                                content = content,
                                ext = ext,
                                themeColor = themeColor,
                                onOpenExternal = onOpenExternal
                            )
                        }
                        null -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No se pudo cargar el documento.", color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vista paginada estilo PDF para documentos de Word (.docx, .odt, .rtf)
 * Renderiza hojas blancas A4 con paginación real, fotos/diagramas embebidos,
 * tablas ricas con bordes y zoom interactivo.
 */
@Composable
private fun WordDocumentView(
    content: OfficeContent.Document,
    searchQuery: String,
    themeColor: Color,
    onOpenExternal: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val pages: List<DocPage> = remember(content) {
        if (content.pages.isNotEmpty()) {
            content.pages
        } else if (content.paragraphs.isNotEmpty()) {
            listOf(DocPage(pageNumber = 1, blocks = content.paragraphs))
        } else {
            emptyList()
        }
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var showJumpSlider by remember { mutableStateOf(false) }
    var lightboxImagePath by remember { mutableStateOf<String?>(null) }

    val currentPageIndex by remember(pages.size) {
        derivedStateOf {
            // Índice 0 es la ficha de estadísticas superior; las páginas empiezan en índice 1
            (listState.firstVisibleItemIndex - 1).coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        }
    }

    // Si el usuario busca un término, saltar automáticamente a la primera página que lo contiene
    LaunchedEffect(searchQuery) {
        if (searchQuery.length >= 2 && pages.isNotEmpty()) {
            val matchPageIdx = pages.indexOfFirst { page ->
                page.blocks.any { b ->
                    b.text.contains(searchQuery, ignoreCase = true) ||
                        b.tableRows.any { r -> r.any { c -> c.contains(searchQuery, ignoreCase = true) } }
                }
            }
            if (matchPageIdx >= 0) {
                listState.animateScrollToItem(matchPageIdx + 1)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141820))
    ) {
        SelectionContainer {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    top = 10.dp,
                    bottom = 86.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Ficha resumen compacta
                item(key = "stats_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceDark)
                            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📄 ${pages.size} pág. • ~${content.wordCount} palabras",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (content.imageCount > 0) {
                                Text(
                                    text = "🖼️ ${content.imageCount}",
                                    color = FlashAmber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (content.tableCount > 0) {
                                Text(
                                    text = "📊 ${content.tableCount} tablas",
                                    color = FlashCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Hojas blancas paginadas estilo PDF
                itemsIndexed(pages, key = { _, page -> "page_${page.pageNumber}" }) { _, page ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 420.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.5.dp, Color(0xFFD0D7DE))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            page.blocks.forEach { block ->
                                if (block.isTable && (block.richTableRows.isNotEmpty() || block.tableRows.isNotEmpty())) {
                                    PaperTableView(
                                        richRows = block.richTableRows,
                                        plainRows = block.tableRows,
                                        searchQuery = searchQuery,
                                        themeColor = themeColor,
                                        zoomScale = zoomScale,
                                        onImageClick = { path -> lightboxImagePath = path }
                                    )
                                } else {
                                    // Imágenes embebidas en el párrafo
                                    if (block.images.isNotEmpty()) {
                                        block.images.forEach { img ->
                                            val imgFile = File(img.filePath)
                                            if (imgFile.exists()) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    contentAlignment = when (block.alignment) {
                                                        "right" -> Alignment.CenterEnd
                                                        "left" -> Alignment.CenterStart
                                                        else -> Alignment.Center
                                                    }
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(img.widthFraction.coerceIn(0.35f, 1f))
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color(0xFFF8F9FA))
                                                            .border(0.5.dp, Color(0xFFE0E0E0), RoundedCornerShape(4.dp))
                                                            .clickable { lightboxImagePath = img.filePath }
                                                    ) {
                                                        val imgMod = if (img.aspectRatio != null) {
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(img.aspectRatio)
                                                        } else {
                                                            Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 120.dp, max = 380.dp)
                                                        }
                                                        AsyncImage(
                                                            model = ImageRequest.Builder(context)
                                                                .data(imgFile)
                                                                .crossfade(true)
                                                                .build(),
                                                            contentDescription = "Imagen del documento",
                                                            contentScale = ContentScale.Fit,
                                                            modifier = imgMod
                                                        )
                                                        // Icono sutil de lupa para indicar que se puede ampliar
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(6.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.Black.copy(alpha = 0.45f))
                                                                .padding(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ZoomIn,
                                                                contentDescription = "Ampliar imagen",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Texto con estilos originales (negrita, cursiva, subrayado, color, tamaño, alineación)
                                    if (block.text.isNotBlank()) {
                                        val textAlign = when (block.alignment) {
                                            "center" -> TextAlign.Center
                                            "right" -> TextAlign.End
                                            "both" -> TextAlign.Justify
                                            else -> TextAlign.Start
                                        }
                                        val baseFontSize = when {
                                            block.isHeading && block.headingLevel == 1 -> 18f * zoomScale
                                            block.isHeading && block.headingLevel == 2 -> 15.5f * zoomScale
                                            block.isHeading -> 14f * zoomScale
                                            else -> 13f * zoomScale
                                        }
                                        val styledText = buildPaperAnnotatedText(
                                            para = block,
                                            searchQuery = searchQuery,
                                            zoomScale = zoomScale
                                        )

                                        if (block.isHeading) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)) {
                                                Text(
                                                    text = styledText,
                                                    color = Color(0xFF111827),
                                                    fontSize = baseFontSize.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = (baseFontSize * 1.35f).sp,
                                                    textAlign = textAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                if (block.headingLevel == 1) {
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    HorizontalDivider(color = themeColor.copy(alpha = 0.5f), thickness = 1.5.dp)
                                                }
                                            }
                                        } else if (block.isListItem) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, top = 1.dp, bottom = 1.dp)
                                            ) {
                                                Text(
                                                    text = "• ",
                                                    color = themeColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = baseFontSize.sp
                                                )
                                                Text(
                                                    text = styledText,
                                                    color = Color(0xFF1F2937),
                                                    fontSize = baseFontSize.sp,
                                                    lineHeight = (baseFontSize * 1.45f).sp,
                                                    textAlign = textAlign,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = styledText,
                                                color = Color(0xFF1F2937),
                                                fontSize = baseFontSize.sp,
                                                lineHeight = (baseFontSize * 1.45f).sp,
                                                textAlign = textAlign,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Pie de hoja con número de página (estilo PDF)
                            HorizontalDivider(color = Color(0xFFE5E7EB), thickness = 0.5.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Página ${page.pageNumber} de ${pages.size}",
                                    color = Color(0xFF6B7280),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Pie con acceso rápido a editor externo
                item(key = "external_footer") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onOpenExternal,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceDarkVariant)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = FlashCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Abrir en Word / Office externo", color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        // Pastilla flotante inferior estilo PDF con salto rápido de página y zoom
        if (pages.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = showJumpSlider && pages.size > 1,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceDark.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, FlashCyan.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pág. ${currentPageIndex + 1}",
                                color = FlashCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = currentPageIndex.toFloat(),
                                onValueChange = { target ->
                                    val idx = target.toInt().coerceIn(0, pages.size - 1)
                                    coroutineScope.launch {
                                        listState.scrollToItem(idx + 1)
                                    }
                                },
                                valueRange = 0f..(pages.size - 1).coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = FlashCyan,
                                    activeTrackColor = FlashCyan,
                                    inactiveTrackColor = BorderDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = "${pages.size}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceDark.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, FlashCyan.copy(alpha = 0.6f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.75f) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = FlashCyan, modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = "${currentPageIndex + 1} / ${pages.size}" + if (pages.size > 1) " • Salto" else "",
                            color = FlashCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { if (pages.size > 1) showJumpSlider = !showJumpSlider }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )

                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.9f) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Acercar", tint = FlashCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Visor a pantalla completa con pinch-to-zoom para cualquier foto o diagrama del DOCX
        if (lightboxImagePath != null) {
            DocxImageZoomDialog(
                imagePath = lightboxImagePath!!,
                onDismiss = { lightboxImagePath = null }
            )
        }
    }
}

/**
 * Construye el texto enriquecido (negrita, cursiva, subrayado, color, tamaño) sobre papel blanco
 * aplicando resaltado de búsqueda si hay consulta activa.
 */
private fun buildPaperAnnotatedText(
    para: DocParagraph,
    searchQuery: String,
    zoomScale: Float
): AnnotatedString = buildAnnotatedString {
    if (para.runs.isNotEmpty()) {
        for (run in para.runs) {
            val startIdx = length
            append(run.text)
            val endIdx = length
            val runColor = parseHexColorOrNull(run.colorHex)
            val style = SpanStyle(
                fontWeight = if (run.isBold) FontWeight.Bold else null,
                fontStyle = if (run.isItalic) FontStyle.Italic else null,
                textDecoration = if (run.isUnderline) TextDecoration.Underline else null,
                color = runColor ?: Color.Unspecified,
                fontSize = if (run.fontSizeSp != null) (run.fontSizeSp * zoomScale).sp else androidx.compose.ui.unit.TextUnit.Unspecified
            )
            addStyle(style, startIdx, endIdx)
        }
    } else {
        append(para.text)
    }

    if (searchQuery.isNotBlank()) {
        val full = toString()
        var start = 0
        while (true) {
            val idx = full.indexOf(searchQuery, start, ignoreCase = true)
            if (idx == -1) break
            addStyle(
                SpanStyle(background = Color(0xFFFFD54F), color = Color.Black, fontWeight = FontWeight.Bold),
                idx,
                idx + searchQuery.length
            )
            start = idx + searchQuery.length
        }
    }
}

private fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank() || hex.length != 6) return null
    return try {
        val parsed = android.graphics.Color.parseColor("#$hex")
        // Si el color es casi blanco puro, evitar texto invisible sobre papel blanco
        val r = android.graphics.Color.red(parsed)
        val g = android.graphics.Color.green(parsed)
        val b = android.graphics.Color.blue(parsed)
        if (r > 235 && g > 235 && b > 235) null else Color(parsed)
    } catch (_: Exception) {
        null
    }
}

/**
 * Tabla estilo Word sobre hoja blanca con soporte para imágenes dentro de celdas y scroll horizontal.
 */
@Composable
private fun PaperTableView(
    richRows: List<List<DocTableCell>>,
    plainRows: List<List<String>>,
    searchQuery: String,
    themeColor: Color,
    zoomScale: Float,
    onImageClick: (String) -> Unit
) {
    val context = LocalContext.current
    val hScroll = rememberScrollState()
    val rowsToRender: List<List<DocTableCell>> = remember(richRows, plainRows) {
        if (richRows.isNotEmpty()) {
            richRows
        } else {
            plainRows.map { row -> row.map { cellText -> DocTableCell(text = cellText) } }
        }
    }
    val maxCols = remember(rowsToRender) { rowsToRender.maxOfOrNull { it.size } ?: 1 }
    val cellWidth = when {
        maxCols <= 2 -> 150.dp
        maxCols == 3 -> 118.dp
        else -> 105.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
            .horizontalScroll(hScroll)
    ) {
        Column {
            rowsToRender.forEachIndexed { rowIdx, row ->
                val isHeader = rowIdx == 0 && rowsToRender.size > 1
                Row(
                    modifier = Modifier.background(
                        when {
                            isHeader -> themeColor.copy(alpha = 0.12f)
                            rowIdx % 2 == 1 -> Color(0xFFF8FAFC)
                            else -> Color.White
                        }
                    )
                ) {
                    row.forEach { cell ->
                        val cellBg = parseHexColorOrNull(cell.bgColorHex)
                        Column(
                            modifier = Modifier
                                .width(cellWidth)
                                .background(cellBg ?: Color.Transparent)
                                .border(0.5.dp, Color(0xFFCBD5E1))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            cell.imagePaths.forEach { imgPath ->
                                val f = File(imgPath)
                                if (f.exists()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(f)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Imagen en tabla",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 60.dp, max = 160.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .clickable { onImageClick(imgPath) }
                                    )
                                }
                            }
                            if (cell.text.isNotBlank()) {
                                Text(
                                    text = highlightSearch(cell.text, searchQuery),
                                    color = if (isHeader) Color(0xFF0F172A) else Color(0xFF1F2937),
                                    fontSize = (11.5f * zoomScale).sp,
                                    lineHeight = (15.5f * zoomScale).sp,
                                    fontWeight = if (isHeader || cell.isBold) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightbox a pantalla completa con pinch-to-zoom para ampliar cualquier foto o esquema de un DOCX.
 */
@Composable
private fun DocxImageZoomDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = nextScale
                        offset = if (nextScale > 1f) offset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(imagePath))
                    .build(),
                contentDescription = "Imagen ampliada",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceDark.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar imagen",
                    tint = TextPrimary
                )
            }
        }
    }
}

/**
 * Vista para hojas de cálculo (Excel .xlsx, .ods, .csv)
 */
@Composable
private fun SpreadsheetView(
    content: OfficeContent.Spreadsheet,
    selectedSheetIndex: Int,
    onSheetSelect: (Int) -> Unit,
    searchQuery: String,
    themeColor: Color,
    onOpenExternal: () -> Unit
) {
    val currentSheet = content.sheets.getOrNull(selectedSheetIndex) ?: content.sheets.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        // Selector de hojas si hay más de 1
        if (content.sheets.size > 1) {
            ScrollableTabRow(
                selectedTabIndex = selectedSheetIndex,
                containerColor = SurfaceDark,
                contentColor = themeColor,
                edgePadding = 12.dp,
                indicator = { tabPositions ->
                    if (selectedSheetIndex < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSheetIndex]),
                            color = themeColor
                        )
                    }
                }
            ) {
                content.sheets.forEachIndexed { index, sheet ->
                    Tab(
                        selected = selectedSheetIndex == index,
                        onClick = { onSheetSelect(index) },
                        text = {
                            Text(
                                text = sheet.name,
                                fontSize = 12.5.sp,
                                fontWeight = if (selectedSheetIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedSheetIndex == index) themeColor else TextSecondary
                            )
                        }
                    )
                }
            }
        }

        // Estadísticas de la hoja
        currentSheet?.let { sheet ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDarkVariant)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📊 ${sheet.name}: ${sheet.totalRows} filas, ${sheet.totalCols} columnas",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
                Text(
                    text = "Desliza en 2D para ver celdas",
                    color = TextTertiary,
                    fontSize = 11.sp
                )
            }

            // Cuadrícula interactiva 2D
            val horizontalScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScrollState)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(sheet.rows) { rowIndex, row ->
                        val isHeaderRow = rowIndex == 0
                        Row(
                            modifier = Modifier
                                .background(
                                    if (isHeaderRow) SurfaceDarkVariant
                                    else if (rowIndex % 2 == 0) BgDark
                                    else SurfaceDark.copy(alpha = 0.5f)
                                )
                                .border(0.5.dp, BorderDark.copy(alpha = 0.4f))
                        ) {
                            // Cabecera de fila (número de fila 1, 2, 3...)
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .background(SurfaceDarkVariant.copy(alpha = 0.8f))
                                    .border(0.5.dp, BorderDark.copy(alpha = 0.4f))
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (rowIndex + 1).toString(),
                                    color = TextTertiary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            // Celdas de la fila
                            row.forEach { cellVal ->
                                Box(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .border(0.5.dp, BorderDark.copy(alpha = 0.3f))
                                        .padding(vertical = 6.dp, horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = highlightSearch(cellVal, searchQuery),
                                        color = if (isHeaderRow) FlashGreen else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isHeaderRow) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vista para presentaciones (PowerPoint .pptx, .odp)
 */
@Composable
private fun PresentationView(
    content: OfficeContent.Presentation,
    searchQuery: String,
    themeColor: Color,
    onOpenExternal: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "🎞️ ${content.slides.size} Diapositivas encontradas",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        itemsIndexed(content.slides) { _, slide ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Diapositiva ${slide.slideNumber}",
                            color = themeColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = highlightSearch(slide.title, searchQuery),
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (slide.bullets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        slide.bullets.forEach { bullet ->
                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("• ", color = themeColor, fontWeight = FontWeight.Bold)
                                Text(
                                    text = highlightSearch(bullet, searchQuery),
                                    color = TextSecondary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onOpenExternal,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDarkVariant)
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = FlashCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir presentación en PowerPoint / Office", color = TextPrimary, fontSize = 13.sp)
            }
        }
    }
}

/**
 * Tabla renderizada para documentos Word
 */
@Composable
private fun OfficeTableView(
    rows: List<List<String>>,
    searchQuery: String,
    themeColor: Color
) {
    val horizontalScrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, BorderDark, RoundedCornerShape(8.dp))
            .horizontalScroll(horizontalScrollState)
    ) {
        Column {
            rows.forEachIndexed { rowIndex, row ->
                val isHeader = rowIndex == 0
                Row(
                    modifier = Modifier
                        .background(if (isHeader) SurfaceDarkVariant else if (rowIndex % 2 == 0) BgDark else SurfaceDark)
                ) {
                    row.forEach { cell ->
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .border(0.5.dp, BorderDark.copy(alpha = 0.4f))
                                .padding(6.dp)
                        ) {
                            Text(
                                text = highlightSearch(cell, searchQuery),
                                color = if (isHeader) themeColor else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vista alternativa para formatos binarios heredados (.doc, .xls, .ppt)
 */
@Composable
private fun FallbackView(
    content: OfficeContent.FallbackText,
    ext: String,
    themeColor: Color,
    onOpenExternal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceDark)
                .border(1.dp, themeColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "Aviso de formato (${ext.uppercase()})",
                    color = themeColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = content.message,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onOpenExternal,
                    colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Abrir en Microsoft Office / WPS", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (content.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text("Texto extraído del archivo:", color = TextTertiary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))

            SelectionContainer {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    item {
                        Text(
                            text = content.text,
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

private fun highlightSearch(text: String, query: String) = buildAnnotatedString {
    append(text)
    if (query.isNotBlank()) {
        var start = 0
        while (true) {
            val idx = text.indexOf(query, start, ignoreCase = true)
            if (idx == -1) break
            addStyle(
                SpanStyle(background = Color(0xFFFFB300), color = Color.Black, fontWeight = FontWeight.Bold),
                idx,
                idx + query.length
            )
            start = idx + query.length
        }
    }
}

private fun extractAllText(content: OfficeContent?): String {
    return when (content) {
        is OfficeContent.Document -> content.paragraphs.joinToString("\n") { it.text }
        is OfficeContent.Spreadsheet -> content.sheets.joinToString("\n\n") { sheet ->
            "${sheet.name}:\n" + sheet.rows.joinToString("\n") { it.joinToString("\t") }
        }
        is OfficeContent.Presentation -> content.slides.joinToString("\n\n") { slide ->
            "--- Diapositiva ${slide.slideNumber}: ${slide.title} ---\n${slide.fullText}"
        }
        is OfficeContent.FallbackText -> content.text
        null -> ""
    }
}
