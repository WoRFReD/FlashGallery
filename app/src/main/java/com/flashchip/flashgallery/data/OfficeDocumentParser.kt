// Version 1.30 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.data

import com.flashchip.flashgallery.model.DocItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipFile

sealed class OfficeContent {
    /**
     * Documento de texto / Word / Writer (.docx, .doc, .odt, .rtf)
     */
    data class Document(
        val paragraphs: List<DocParagraph>,
        val wordCount: Int,
        val tableCount: Int,
        val pages: List<DocPage> = emptyList(),
        val imageCount: Int = 0
    ) : OfficeContent()

    /**
     * Hoja de cálculo / Excel / Calc (.xlsx, .xls, .ods, .csv)
     */
    data class Spreadsheet(
        val sheets: List<SheetData>
    ) : OfficeContent()

    /**
     * Presentación de diapositivas / PowerPoint / Impress (.pptx, .ppt, .odp)
     */
    data class Presentation(
        val slides: List<SlideData>
    ) : OfficeContent()

    /**
     * Vista de texto extraído para formatos binarios heredados (.doc, .xls, .ppt)
     */
    data class FallbackText(
        val text: String,
        val message: String
    ) : OfficeContent()
}

data class DocTextRun(
    val text: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val colorHex: String? = null,
    val fontSizeSp: Float? = null
)

data class DocImageBlock(
    val filePath: String,
    val aspectRatio: Float? = null,
    val widthFraction: Float = 1f
)

data class DocTableCell(
    val text: String,
    val imagePaths: List<String> = emptyList(),
    val isBold: Boolean = false,
    val bgColorHex: String? = null
)

data class DocPage(
    val pageNumber: Int,
    val blocks: List<DocParagraph>
)

data class DocParagraph(
    val text: String,
    val isHeading: Boolean = false,
    val headingLevel: Int = 0,
    val isListItem: Boolean = false,
    val isTable: Boolean = false,
    val tableRows: List<List<String>> = emptyList(),
    val runs: List<DocTextRun> = emptyList(),
    val alignment: String = "left",
    val images: List<DocImageBlock> = emptyList(),
    val richTableRows: List<List<DocTableCell>> = emptyList(),
    val isPageBreak: Boolean = false
)

data class SheetData(
    val name: String,
    val rows: List<List<String>>,
    val totalRows: Int,
    val totalCols: Int
)

data class SlideData(
    val slideNumber: Int,
    val title: String,
    val bullets: List<String>,
    val fullText: String
)

object OfficeDocumentParser {

    fun parse(doc: DocItem, cacheDir: File? = null): OfficeContent {
        val file = doc.file
        if (!file.exists() || !file.canRead()) {
            return OfficeContent.FallbackText(
                text = "",
                message = "El archivo no existe o no tiene permisos de lectura."
            )
        }

        val ext = doc.extension.lowercase()
        return try {
            when (ext) {
                "docx" -> parseDocx(file, cacheDir)
                "xlsx" -> parseXlsx(file)
                "pptx" -> parsePptx(file)
                "odt" -> parseOdt(file)
                "ods" -> parseOds(file)
                "odp" -> parseOdp(file)
                "csv" -> parseCsv(file)
                "rtf" -> parseRtf(file)
                "doc", "xls", "ppt" -> parseLegacyBinary(file, ext)
                else -> parseGenericText(file)
            }
        } catch (e: Exception) {
            parseLegacyBinary(file, ext, e.localizedMessage)
        }
    }

    /**
     * Parser avanzado para Microsoft Word moderno (.docx)
     * Extrae relaciones de imágenes (word/_rels/document.xml.rels y word/media),
     * saltos de página reales (w:br page, w:lastRenderedPageBreak, w:pageBreakBefore, w:sectPr),
     * estilos de texto (negrita, cursiva, subrayado, color, tamaño, alineación) y tablas ricas con imágenes.
     */
    private fun parseDocx(file: File, cacheDir: File?): OfficeContent {
        ZipFile(file).use { zip ->
            val docEntry = zip.getEntry("word/document.xml")
                ?: return parseLegacyBinary(file, "docx", "No se encontró word/document.xml")

            // 1. Leer relaciones word/_rels/document.xml.rels para mapear rId -> word/media/imageX.png
            val relIdToZipPath = HashMap<String, String>()
            val relsEntry = zip.getEntry("word/_rels/document.xml.rels")
            if (relsEntry != null) {
                try {
                    zip.getInputStream(relsEntry).use { relsIn ->
                        val relFactory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                        val relParser = relFactory.newPullParser()
                        relParser.setInput(relsIn, "UTF-8")
                        var ev = relParser.eventType
                        while (ev != XmlPullParser.END_DOCUMENT) {
                            if (ev == XmlPullParser.START_TAG && relParser.name?.lowercase() == "relationship") {
                                val id = relParser.getAttributeValue(null, "Id")
                                val target = relParser.getAttributeValue(null, "Target")
                                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                                    val normalized = when {
                                        target.startsWith("/") -> target.trimStart('/')
                                        target.startsWith("word/") -> target
                                        else -> "word/$target"
                                    }
                                    relIdToZipPath[id] = normalized
                                }
                            }
                            ev = relParser.next()
                        }
                    }
                } catch (_: Exception) {}
            }

            // 2. Preparar carpeta de caché para extraer imágenes embebidas
            val imgCacheDir = if (cacheDir != null) {
                File(cacheDir, "docx_media_${file.name.hashCode()}_${file.lastModified()}").apply {
                    if (!exists()) mkdirs()
                }
            } else null

            val extractedImageCache = HashMap<String, String>()
            fun extractMediaForRelId(relId: String?): String? {
                if (relId.isNullOrBlank() || imgCacheDir == null) return null
                extractedImageCache[relId]?.let { return it }
                val zipPath = relIdToZipPath[relId] ?: return null
                val mediaEntry = zip.getEntry(zipPath) ?: return null
                val rawName = zipPath.substringAfterLast('/')
                val safeName = "${relId}_${rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                val outFile = File(imgCacheDir, safeName)
                if (!outFile.exists() || outFile.length() == 0L) {
                    try {
                        zip.getInputStream(mediaEntry).use { input ->
                            FileOutputStream(outFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    } catch (_: Exception) {
                        return null
                    }
                }
                val absPath = outFile.absolutePath
                extractedImageCache[relId] = absPath
                return absPath
            }

            fun getAttr(parser: XmlPullParser, localName: String): String? {
                for (i in 0 until parser.attributeCount) {
                    if (parser.getAttributeName(i).equals(localName, ignoreCase = true)) {
                        return parser.getAttributeValue(i)
                    }
                }
                return null
            }

            // 3. Parsear word/document.xml completo
            zip.getInputStream(docEntry).use { input ->
                val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                val parser = factory.newPullParser()
                parser.setInput(input, "UTF-8")

                val paragraphs = mutableListOf<DocParagraph>()
                var totalWords = 0
                var tableCount = 0
                var imageCount = 0

                var inParagraph = false
                var inRun = false
                var inRunProps = false
                var inParaProps = false
                var tableDepth = 0
                var inTableCell = false

                var currentHeadingLevel = 0
                var isListItem = false
                var currentAlignment = "left"
                var hasPageBreakBefore = false
                var hasSectBreakInPara = false

                val currentParaText = StringBuilder()
                val currentRuns = mutableListOf<DocTextRun>()
                val currentParaImages = mutableListOf<DocImageBlock>()

                // Estado del run actual
                var runBold = false
                var runItalic = false
                var runUnderline = false
                var runColorHex: String? = null
                var runFontSizeSp: Float? = null
                val runTextBuilder = StringBuilder()

                // Últimas dimensiones de dibujo (<wp:extent cx="..." cy="..."/>)
                var lastDrawingAspect: Float? = null
                var lastDrawingWidthFraction = 1f

                // Estado de tabla actual (nivel superior)
                val currentTableRows = mutableListOf<List<String>>()
                val currentRichTableRows = mutableListOf<List<DocTableCell>>()
                val currentRowCells = mutableListOf<String>()
                val currentRichRowCells = mutableListOf<DocTableCell>()
                val currentCellText = StringBuilder()
                val currentCellImages = mutableListOf<String>()
                var currentCellBgHex: String? = null
                var currentCellBold = false

                fun flushRun() {
                    if (runTextBuilder.isNotEmpty()) {
                        val txt = runTextBuilder.toString()
                        if (inTableCell) {
                            currentCellText.append(txt)
                            if (runBold) currentCellBold = true
                        } else if (inParagraph) {
                            currentParaText.append(txt)
                            currentRuns.add(
                                DocTextRun(
                                    text = txt,
                                    isBold = runBold,
                                    isItalic = runItalic,
                                    isUnderline = runUnderline,
                                    colorHex = runColorHex,
                                    fontSizeSp = runFontSizeSp
                                )
                            )
                        }
                        runTextBuilder.clear()
                    }
                }

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    val tag = parser.name?.lowercase() ?: ""

                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            when (tag) {
                                "p" -> {
                                    inParagraph = true
                                    currentHeadingLevel = 0
                                    isListItem = false
                                    currentAlignment = "left"
                                    hasPageBreakBefore = false
                                    hasSectBreakInPara = false
                                    currentParaText.clear()
                                    currentRuns.clear()
                                    currentParaImages.clear()
                                    if (inTableCell && currentCellText.isNotEmpty()) {
                                        currentCellText.append("\n")
                                    }
                                }
                                "ppr" -> inParaProps = true
                                "r" -> {
                                    inRun = true
                                    runBold = false
                                    runItalic = false
                                    runUnderline = false
                                    runColorHex = null
                                    runFontSizeSp = null
                                    runTextBuilder.clear()
                                }
                                "rpr" -> inRunProps = true
                                "pstyle" -> {
                                    val valAttr = (getAttr(parser, "val") ?: "").lowercase()
                                    if (valAttr.contains("heading1") || valAttr.contains("title") || valAttr.contains("título1") || valAttr == "1") {
                                        currentHeadingLevel = 1
                                    } else if (valAttr.contains("heading2") || valAttr.contains("título2") || valAttr == "2") {
                                        currentHeadingLevel = 2
                                    } else if (valAttr.contains("heading3") || valAttr.contains("título3") || valAttr == "3") {
                                        currentHeadingLevel = 3
                                    }
                                }
                                "jc" -> {
                                    if (inParaProps) {
                                        val jcVal = (getAttr(parser, "val") ?: "left").lowercase()
                                        currentAlignment = when (jcVal) {
                                            "center" -> "center"
                                            "right", "end" -> "right"
                                            "both", "distribute" -> "both"
                                            else -> "left"
                                        }
                                    }
                                }
                                "numpr" -> isListItem = true
                                "pagebreakbefore" -> {
                                    val v = (getAttr(parser, "val") ?: "true").lowercase()
                                    if (v != "0" && v != "false") {
                                        hasPageBreakBefore = true
                                    }
                                }
                                "sectpr" -> {
                                    if (inParaProps) {
                                        hasSectBreakInPara = true
                                    }
                                }
                                "b" -> {
                                    if (inRunProps) {
                                        val v = (getAttr(parser, "val") ?: "true").lowercase()
                                        runBold = (v != "0" && v != "false")
                                    }
                                }
                                "i" -> {
                                    if (inRunProps) {
                                        val v = (getAttr(parser, "val") ?: "true").lowercase()
                                        runItalic = (v != "0" && v != "false")
                                    }
                                }
                                "u" -> {
                                    if (inRunProps) {
                                        val v = (getAttr(parser, "val") ?: "single").lowercase()
                                        runUnderline = (v != "none" && v != "0" && v != "false")
                                    }
                                }
                                "color" -> {
                                    if (inRunProps) {
                                        val v = getAttr(parser, "val")
                                        if (!v.isNullOrBlank() && !v.equals("auto", ignoreCase = true) && v.length == 6) {
                                            runColorHex = v
                                        }
                                    }
                                }
                                "sz" -> {
                                    if (inRunProps) {
                                        val halfPts = getAttr(parser, "val")?.toFloatOrNull()
                                        if (halfPts != null && halfPts > 0f) {
                                            runFontSizeSp = (halfPts / 2f).coerceIn(8f, 32f)
                                        }
                                    }
                                }
                                "shd" -> {
                                    if (inTableCell) {
                                        val fill = getAttr(parser, "fill")
                                        if (!fill.isNullOrBlank() && !fill.equals("auto", ignoreCase = true) && fill.length == 6) {
                                            currentCellBgHex = fill
                                        }
                                    }
                                }
                                "br" -> {
                                    val brType = (getAttr(parser, "type") ?: "").lowercase()
                                    if (brType == "page" && tableDepth == 0) {
                                        flushRun()
                                        paragraphs.add(DocParagraph(text = "", isPageBreak = true))
                                    } else if (inRun) {
                                        runTextBuilder.append("\n")
                                    }
                                }
                                "lastrenderedpagebreak" -> {
                                    if (tableDepth == 0) {
                                        flushRun()
                                        if (currentParaText.isNotBlank() || currentParaImages.isNotEmpty()) {
                                            // Volcar lo acumulado antes del salto de página
                                            val textBefore = currentParaText.toString().trim()
                                            paragraphs.add(
                                                DocParagraph(
                                                    text = textBefore,
                                                    isHeading = currentHeadingLevel > 0,
                                                    headingLevel = currentHeadingLevel,
                                                    isListItem = isListItem,
                                                    runs = currentRuns.toList(),
                                                    alignment = currentAlignment,
                                                    images = currentParaImages.toList()
                                                )
                                            )
                                            if (textBefore.isNotEmpty()) {
                                                totalWords += textBefore.split(Regex("\\s+")).size
                                            }
                                            currentParaText.clear()
                                            currentRuns.clear()
                                            currentParaImages.clear()
                                        }
                                        paragraphs.add(DocParagraph(text = "", isPageBreak = true))
                                    }
                                }
                                "tab" -> {
                                    if (inRun) runTextBuilder.append("    ")
                                }
                                "extent" -> {
                                    val cx = getAttr(parser, "cx")?.toLongOrNull()
                                    val cy = getAttr(parser, "cy")?.toLongOrNull()
                                    if (cx != null && cy != null && cx > 0L && cy > 0L) {
                                        lastDrawingAspect = (cx.toFloat() / cy.toFloat()).coerceIn(0.2f, 5f)
                                        // 5943600 EMU ≈ 6.5 pulgadas (ancho útil de una hoja A4 con márgenes)
                                        lastDrawingWidthFraction = (cx.toFloat() / 5943600f).coerceIn(0.25f, 1f)
                                    }
                                }
                                "blip" -> {
                                    val embedId = getAttr(parser, "embed") ?: getAttr(parser, "link")
                                    val extractedPath = extractMediaForRelId(embedId)
                                    if (extractedPath != null) {
                                        imageCount++
                                        if (inTableCell) {
                                            currentCellImages.add(extractedPath)
                                        } else {
                                            currentParaImages.add(
                                                DocImageBlock(
                                                    filePath = extractedPath,
                                                    aspectRatio = lastDrawingAspect,
                                                    widthFraction = lastDrawingWidthFraction
                                                )
                                            )
                                        }
                                        lastDrawingAspect = null
                                        lastDrawingWidthFraction = 1f
                                    }
                                }
                                "imagedata" -> {
                                    val relId = getAttr(parser, "id") ?: getAttr(parser, "href")
                                    val extractedPath = extractMediaForRelId(relId)
                                    if (extractedPath != null) {
                                        imageCount++
                                        if (inTableCell) {
                                            currentCellImages.add(extractedPath)
                                        } else {
                                            currentParaImages.add(
                                                DocImageBlock(
                                                    filePath = extractedPath,
                                                    aspectRatio = null,
                                                    widthFraction = 1f
                                                )
                                            )
                                        }
                                    }
                                }
                                "tbl" -> {
                                    tableDepth++
                                    if (tableDepth == 1) {
                                        currentTableRows.clear()
                                        currentRichTableRows.clear()
                                    }
                                }
                                "tr" -> {
                                    if (tableDepth == 1) {
                                        currentRowCells.clear()
                                        currentRichRowCells.clear()
                                    }
                                }
                                "tc" -> {
                                    if (tableDepth == 1) {
                                        inTableCell = true
                                        currentCellText.clear()
                                        currentCellImages.clear()
                                        currentCellBgHex = null
                                        currentCellBold = false
                                    }
                                }
                                "t" -> {
                                    val text = parser.nextText()
                                    if (inRun) {
                                        runTextBuilder.append(text)
                                    } else if (inTableCell) {
                                        currentCellText.append(text)
                                    } else if (inParagraph) {
                                        currentParaText.append(text)
                                    }
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            when (tag) {
                                "ppr" -> inParaProps = false
                                "rpr" -> inRunProps = false
                                "r" -> {
                                    flushRun()
                                    inRun = false
                                }
                                "p" -> {
                                    flushRun()
                                    inParagraph = false
                                    if (tableDepth == 0) {
                                        if (hasPageBreakBefore) {
                                            paragraphs.add(DocParagraph(text = "", isPageBreak = true))
                                        }
                                        val text = currentParaText.toString().trim()
                                        if (text.isNotEmpty() || currentParaImages.isNotEmpty()) {
                                            paragraphs.add(
                                                DocParagraph(
                                                    text = text,
                                                    isHeading = currentHeadingLevel > 0,
                                                    headingLevel = currentHeadingLevel,
                                                    isListItem = isListItem,
                                                    runs = currentRuns.toList(),
                                                    alignment = currentAlignment,
                                                    images = currentParaImages.toList()
                                                )
                                            )
                                            if (text.isNotEmpty()) {
                                                totalWords += text.split(Regex("\\s+")).size
                                            }
                                        }
                                        if (hasSectBreakInPara) {
                                            paragraphs.add(DocParagraph(text = "", isPageBreak = true))
                                        }
                                    }
                                }
                                "tc" -> {
                                    if (tableDepth == 1) {
                                        inTableCell = false
                                        val cellTxt = currentCellText.toString().trim()
                                        currentRowCells.add(cellTxt)
                                        currentRichRowCells.add(
                                            DocTableCell(
                                                text = cellTxt,
                                                imagePaths = currentCellImages.toList(),
                                                isBold = currentCellBold,
                                                bgColorHex = currentCellBgHex
                                            )
                                        )
                                    }
                                }
                                "tr" -> {
                                    if (tableDepth == 1 && currentRowCells.isNotEmpty()) {
                                        currentTableRows.add(currentRowCells.toList())
                                        currentRichTableRows.add(currentRichRowCells.toList())
                                    }
                                }
                                "tbl" -> {
                                    if (tableDepth == 1 && currentTableRows.isNotEmpty()) {
                                        tableCount++
                                        paragraphs.add(
                                            DocParagraph(
                                                text = "Tabla (${currentTableRows.size} filas)",
                                                isTable = true,
                                                tableRows = currentTableRows.toList(),
                                                richTableRows = currentRichTableRows.toList()
                                            )
                                        )
                                    }
                                    if (tableDepth > 0) tableDepth--
                                }
                            }
                        }
                    }
                    eventType = parser.next()
                }

                if (paragraphs.isEmpty()) {
                    return parseGenericText(file)
                }

                // 4. Construir páginas reales a partir de saltos de página o auto-paginación A4 inteligente
                val pages = buildPaginatedDocument(paragraphs)

                return OfficeContent.Document(
                    paragraphs = paragraphs.filterNot { it.isPageBreak },
                    wordCount = totalWords,
                    tableCount = tableCount,
                    pages = pages,
                    imageCount = imageCount
                )
            }
        }
    }

    /**
     * Divide los bloques del documento en hojas paginadas (estilo PDF/Word).
     * Respeta los saltos de página reales del DOCX; si el archivo no trae saltos,
     * aplica auto-paginación equilibrada por altura visual estimada.
     */
    private fun buildPaginatedDocument(blocks: List<DocParagraph>): List<DocPage> {
        val rawPages = mutableListOf<MutableList<DocParagraph>>()
        var current = mutableListOf<DocParagraph>()

        for (block in blocks) {
            if (block.isPageBreak) {
                if (current.isNotEmpty()) {
                    rawPages.add(current)
                    current = mutableListOf()
                }
            } else {
                current.add(block)
            }
        }
        if (current.isNotEmpty()) {
            rawPages.add(current)
        }

        // Si el DOCX ya tenía saltos de página reales (más de 1 página), respetarlos
        if (rawPages.size > 1) {
            return rawPages.mapIndexed { idx, pageBlocks ->
                DocPage(pageNumber = idx + 1, blocks = pageBlocks)
            }
        }

        // Auto-paginación inteligente tipo A4 cuando el documento no trae saltos explícitos
        val allBlocks = rawPages.firstOrNull() ?: return emptyList()
        val autoPages = mutableListOf<DocPage>()
        var pageBlocks = mutableListOf<DocParagraph>()
        var weight = 0f
        val maxPageWeight = 32f

        for (block in allBlocks) {
            val blockWeight = when {
                block.isTable -> (block.richTableRows.size.coerceAtLeast(block.tableRows.size) * 2.2f).coerceAtMost(24f)
                block.images.isNotEmpty() -> (block.images.size * 10f) + (block.text.length / 80f)
                block.isHeading -> 2.5f
                else -> (1.2f + (block.text.length / 75f)).coerceAtMost(14f)
            }
            if (pageBlocks.isNotEmpty() && weight + blockWeight > maxPageWeight) {
                autoPages.add(DocPage(pageNumber = autoPages.size + 1, blocks = pageBlocks))
                pageBlocks = mutableListOf()
                weight = 0f
            }
            pageBlocks.add(block)
            weight += blockWeight
        }
        if (pageBlocks.isNotEmpty()) {
            autoPages.add(DocPage(pageNumber = autoPages.size + 1, blocks = pageBlocks))
        }
        return autoPages
    }

    /**
     * Parser para Microsoft Excel moderno (.xlsx)
     * Extrae strings compartidas de xl/sharedStrings.xml y celdas de las hojas.
     */
    private fun parseXlsx(file: File): OfficeContent {
        ZipFile(file).use { zip ->
            // 1. Extraer tabla de cadenas compartidas
            val sharedStrings = mutableListOf<String>()
            val sharedEntry = zip.getEntry("xl/sharedStrings.xml")
            if (sharedEntry != null) {
                zip.getInputStream(sharedEntry).use { input ->
                    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                    val parser = factory.newPullParser()
                    parser.setInput(input, "UTF-8")

                    var inT = false
                    val curStr = StringBuilder()
                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.lowercase() ?: ""
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                if (name == "t") inT = true
                                else if (name == "si") curStr.clear()
                            }
                            XmlPullParser.TEXT -> {
                                if (inT) curStr.append(parser.text)
                            }
                            XmlPullParser.END_TAG -> {
                                if (name == "t") inT = false
                                else if (name == "si") sharedStrings.add(curStr.toString())
                            }
                        }
                        eventType = parser.next()
                    }
                }
            }

            // 2. Extraer hojas de cálculo
            val sheets = mutableListOf<SheetData>()
            var sheetIndex = 1

            while (true) {
                val sheetEntry = zip.getEntry("xl/worksheets/sheet$sheetIndex.xml") ?: break
                zip.getInputStream(sheetEntry).use { input ->
                    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                    val parser = factory.newPullParser()
                    parser.setInput(input, "UTF-8")

                    val rows = mutableListOf<List<String>>()
                    val currentRow = mutableListOf<String>()
                    var isSharedString = false
                    var inValue = false
                    var curCellVal = StringBuilder()

                    var eventType = parser.eventType
                    val maxRowsToParse = 500 // Límite seguro para visualización instantánea

                    while (eventType != XmlPullParser.END_DOCUMENT && rows.size < maxRowsToParse) {
                        val name = parser.name?.lowercase() ?: ""
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                when (name) {
                                    "row" -> currentRow.clear()
                                    "c" -> {
                                        val type = parser.getAttributeValue(null, "t") ?: ""
                                        isSharedString = (type == "s")
                                        curCellVal.clear()
                                    }
                                    "v" -> inValue = true
                                    "t" -> inValue = true
                                }
                            }
                            XmlPullParser.TEXT -> {
                                if (inValue) curCellVal.append(parser.text)
                            }
                            XmlPullParser.END_TAG -> {
                                when (name) {
                                    "v", "t" -> inValue = false
                                    "c" -> {
                                        val rawVal = curCellVal.toString().trim()
                                        val cellDisplay = if (isSharedString) {
                                            val idx = rawVal.toIntOrNull()
                                            if (idx != null && idx >= 0 && idx < sharedStrings.size) {
                                                sharedStrings[idx]
                                            } else rawVal
                                        } else {
                                            rawVal
                                        }
                                        currentRow.add(cellDisplay)
                                    }
                                    "row" -> {
                                        if (currentRow.isNotEmpty() && currentRow.any { it.isNotBlank() }) {
                                            rows.add(currentRow.toList())
                                        }
                                    }
                                }
                            }
                        }
                        eventType = parser.next()
                    }

                    val maxCols = rows.maxOfOrNull { it.size } ?: 0
                    sheets.add(
                        SheetData(
                            name = "Hoja $sheetIndex",
                            rows = rows,
                            totalRows = rows.size,
                            totalCols = maxCols
                        )
                    )
                }
                sheetIndex++
            }

            if (sheets.isEmpty()) {
                return parseGenericText(file)
            }

            return OfficeContent.Spreadsheet(sheets = sheets)
        }
    }

    /**
     * Parser para Microsoft PowerPoint moderno (.pptx)
     * Extrae texto de ppt/slides/slide*.xml.
     */
    private fun parsePptx(file: File): OfficeContent {
        ZipFile(file).use { zip ->
            val slides = mutableListOf<SlideData>()
            var slideNum = 1

            while (true) {
                val slideEntry = zip.getEntry("ppt/slides/slide$slideNum.xml") ?: break
                zip.getInputStream(slideEntry).use { input ->
                    val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                    val parser = factory.newPullParser()
                    parser.setInput(input, "UTF-8")

                    val paragraphs = mutableListOf<String>()
                    val curPara = StringBuilder()
                    var inText = false

                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        val name = parser.name?.lowercase() ?: ""
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                if (name == "p") curPara.clear()
                                else if (name == "t") inText = true
                            }
                            XmlPullParser.TEXT -> {
                                if (inText) curPara.append(parser.text)
                            }
                            XmlPullParser.END_TAG -> {
                                if (name == "t") inText = false
                                else if (name == "p") {
                                    val text = curPara.toString().trim()
                                    if (text.isNotBlank()) paragraphs.add(text)
                                }
                            }
                        }
                        eventType = parser.next()
                    }

                    val title = paragraphs.firstOrNull() ?: "Diapositiva $slideNum"
                    val bullets = if (paragraphs.size > 1) paragraphs.subList(1, paragraphs.size) else emptyList()

                    slides.add(
                        SlideData(
                            slideNumber = slideNum,
                            title = title,
                            bullets = bullets,
                            fullText = paragraphs.joinToString("\n")
                        )
                    )
                }
                slideNum++
            }

            if (slides.isEmpty()) {
                return parseGenericText(file)
            }

            return OfficeContent.Presentation(slides = slides)
        }
    }

    /**
     * Parser para OpenDocument Text (.odt)
     */
    private fun parseOdt(file: File): OfficeContent {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("content.xml")
                ?: return parseLegacyBinary(file, "odt", "No se encontró content.xml")

            zip.getInputStream(entry).use { input ->
                val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                val parser = factory.newPullParser()
                parser.setInput(input, "UTF-8")

                val paragraphs = mutableListOf<DocParagraph>()
                var totalWords = 0
                val curText = StringBuilder()
                var isHeading = false
                var inPara = false

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    val name = parser.name?.lowercase() ?: ""
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            if (name == "h") {
                                isHeading = true
                                inPara = true
                                curText.clear()
                            } else if (name == "p") {
                                isHeading = false
                                inPara = true
                                curText.clear()
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inPara) curText.append(parser.text)
                        }
                        XmlPullParser.END_TAG -> {
                            if (name == "h" || name == "p") {
                                val text = curText.toString().trim()
                                if (text.isNotBlank()) {
                                    paragraphs.add(
                                        DocParagraph(
                                            text = text,
                                            isHeading = isHeading,
                                            headingLevel = if (isHeading) 1 else 0
                                        )
                                    )
                                    totalWords += text.split(Regex("\\s+")).size
                                }
                                inPara = false
                            }
                        }
                    }
                    eventType = parser.next()
                }

                return OfficeContent.Document(
                    paragraphs = paragraphs,
                    wordCount = totalWords,
                    tableCount = 0
                )
            }
        }
    }

    /**
     * Parser para OpenDocument Spreadsheet (.ods)
     */
    private fun parseOds(file: File): OfficeContent {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("content.xml")
                ?: return parseLegacyBinary(file, "ods", "No se encontró content.xml")

            zip.getInputStream(entry).use { input ->
                val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                val parser = factory.newPullParser()
                parser.setInput(input, "UTF-8")

                val sheets = mutableListOf<SheetData>()
                var currentSheetName = "Hoja 1"
                val currentRows = mutableListOf<List<String>>()
                val currentRow = mutableListOf<String>()
                val curCell = StringBuilder()
                var inCell = false

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    val name = parser.name?.lowercase() ?: ""
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            when (name) {
                                "table" -> {
                                    currentSheetName = parser.getAttributeValue(null, "name") ?: "Hoja ${sheets.size + 1}"
                                    currentRows.clear()
                                }
                                "table-row" -> currentRow.clear()
                                "table-cell" -> {
                                    inCell = true
                                    curCell.clear()
                                }
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inCell) curCell.append(parser.text)
                        }
                        XmlPullParser.END_TAG -> {
                            when (name) {
                                "table-cell" -> {
                                    inCell = false
                                    currentRow.add(curCell.toString().trim())
                                }
                                "table-row" -> {
                                    if (currentRow.isNotEmpty() && currentRow.any { it.isNotBlank() }) {
                                        currentRows.add(currentRow.toList())
                                    }
                                }
                                "table" -> {
                                    if (currentRows.isNotEmpty()) {
                                        sheets.add(
                                            SheetData(
                                                name = currentSheetName,
                                                rows = currentRows.toList(),
                                                totalRows = currentRows.size,
                                                totalCols = currentRows.maxOfOrNull { it.size } ?: 0
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    eventType = parser.next()
                }

                return OfficeContent.Spreadsheet(sheets = sheets)
            }
        }
    }

    /**
     * Parser para OpenDocument Presentation (.odp)
     */
    private fun parseOdp(file: File): OfficeContent {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("content.xml")
                ?: return parseLegacyBinary(file, "odp", "No se encontró content.xml")

            zip.getInputStream(entry).use { input ->
                val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
                val parser = factory.newPullParser()
                parser.setInput(input, "UTF-8")

                val slides = mutableListOf<SlideData>()
                var slideNum = 1
                val curSlideParas = mutableListOf<String>()
                val curText = StringBuilder()
                var inPara = false

                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    val name = parser.name?.lowercase() ?: ""
                    when (eventType) {
                        XmlPullParser.START_TAG -> {
                            if (name == "page") {
                                curSlideParas.clear()
                            } else if (name == "p") {
                                inPara = true
                                curText.clear()
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inPara) curText.append(parser.text)
                        }
                        XmlPullParser.END_TAG -> {
                            if (name == "p") {
                                inPara = false
                                val t = curText.toString().trim()
                                if (t.isNotBlank()) curSlideParas.add(t)
                            } else if (name == "page") {
                                val title = curSlideParas.firstOrNull() ?: "Diapositiva $slideNum"
                                val bullets = if (curSlideParas.size > 1) curSlideParas.subList(1, curSlideParas.size) else emptyList()
                                slides.add(
                                    SlideData(
                                        slideNumber = slideNum,
                                        title = title,
                                        bullets = bullets,
                                        fullText = curSlideParas.joinToString("\n")
                                    )
                                )
                                slideNum++
                            }
                        }
                    }
                    eventType = parser.next()
                }

                return OfficeContent.Presentation(slides = slides)
            }
        }
    }

    /**
     * Parser para archivos CSV (separados por coma, punto y coma o tabulación)
     */
    private fun parseCsv(file: File): OfficeContent {
        val lines = file.bufferedReader().readLines()
        if (lines.isEmpty()) {
            return OfficeContent.Spreadsheet(listOf(SheetData("CSV", emptyList(), 0, 0)))
        }

        // Detección automática del delimitador
        val sample = lines.firstOrNull() ?: ""
        val delimiter = when {
            sample.count { it == ';' } > sample.count { it == ',' } -> ";"
            sample.count { it == '\t' } > sample.count { it == ',' } -> "\t"
            else -> ","
        }

        val rows = lines.take(600).map { line ->
            line.split(delimiter).map { it.trim().removeSurrounding("\"") }
        }

        val maxCols = rows.maxOfOrNull { it.size } ?: 0
        return OfficeContent.Spreadsheet(
            sheets = listOf(
                SheetData(
                    name = file.nameWithoutExtension,
                    rows = rows,
                    totalRows = rows.size,
                    totalCols = maxCols
                )
            )
        )
    }

    /**
     * Parser ligero para RTF (Rich Text Format)
     */
    private fun parseRtf(file: File): OfficeContent {
        val raw = file.readText(Charsets.ISO_8859_1)
        val clean = raw
            .replace(Regex("\\\\[a-zA-Z]+-?\\d* ?"), " ") // Eliminar comandos RTF (\b, \par, etc.)
            .replace(Regex("[{}\\\\]"), "")               // Eliminar llaves y barras
            .trim()

        val paragraphs = clean.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { DocParagraph(text = it) }

        return OfficeContent.Document(
            paragraphs = paragraphs,
            wordCount = clean.split(Regex("\\s+")).size,
            tableCount = 0
        )
    }

    /**
     * Para formatos binarios (.doc, .xls, .ppt) donde se extraen secuencias legibles
     * y se ofrece botón directo de apertura externa.
     */
    private fun parseLegacyBinary(file: File, ext: String, errorReason: String? = null): OfficeContent {
        val extracted = extractAsciiStrings(file, minLength = 4, maxStrings = 300)
        val explanation = when (ext) {
            "doc" -> "Documento de Microsoft Word heredado (.doc). Puedes leer el texto extraído o usar 'Abrir con...' para verlo con formato completo en Word o WPS Office."
            "xls" -> "Libro de Excel heredado (.xls). Usa 'Abrir con...' para interactuar con tablas y fórmulas en Excel o WPS Office."
            "ppt" -> "Presentación de PowerPoint heredada (.ppt). Usa 'Abrir con...' para reproducir las diapositivas en PowerPoint o WPS Office."
            else -> "Documento ${ext.uppercase()}. Pulsa 'Abrir con...' para abrirlo en la suite de Office instalada."
        }

        return OfficeContent.FallbackText(
            text = extracted.joinToString("\n\n"),
            message = errorReason?.let { "$explanation\n(Detalle: $it)" } ?: explanation
        )
    }

    private fun parseGenericText(file: File): OfficeContent {
        val lines = file.bufferedReader().useLines { it.take(300).toList() }
        val paragraphs = lines.map { DocParagraph(text = it) }
        return OfficeContent.Document(
            paragraphs = paragraphs,
            wordCount = lines.sumOf { it.split(Regex("\\s+")).size },
            tableCount = 0
        )
    }

    /**
     * Extrae texto ASCII/UTF-8 imprimible de archivos binarios para previsualización inmediata.
     */
    private fun extractAsciiStrings(file: File, minLength: Int = 4, maxStrings: Int = 300): List<String> {
        val result = mutableListOf<String>()
        val bytes = try {
            file.inputStream().use { stream ->
                val buffer = ByteArray(256 * 1024) // Primeros 256KB
                val read = stream.read(buffer)
                if (read > 0) buffer.copyOf(read) else ByteArray(0)
            }
        } catch (_: Exception) {
            return emptyList()
        }

        val current = StringBuilder()
        for (b in bytes) {
            val c = b.toInt().toChar()
            if (c in ' '..'~' || c in 'á'..'ú' || c in 'Á'..'Ú' || c == 'ñ' || c == 'Ñ' || c == '\n') {
                current.append(c)
            } else {
                if (current.length >= minLength) {
                    val s = current.toString().trim()
                    if (s.length >= minLength && !s.all { it.isDigit() || it.isWhitespace() }) {
                        result.add(s)
                        if (result.size >= maxStrings) break
                    }
                }
                current.clear()
            }
        }

        return result
    }
}
