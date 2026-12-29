// Version 1.36 - FlashGallery
// Developed for FlashChip by WoRFReD

package com.flashchip.flashgallery.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Cuadrilátero normalizado (0.0..1.0) que representa las 4 esquinas de un documento o cartel.
 * Orden: topLeft, topRight, bottomRight, bottomLeft.
 */
data class DocumentQuad(
    val topLeft: Offset = Offset(0.08f, 0.08f),
    val topRight: Offset = Offset(0.92f, 0.08f),
    val bottomRight: Offset = Offset(0.92f, 0.92f),
    val bottomLeft: Offset = Offset(0.08f, 0.92f)
)

object DocumentScannerHelper {

    /**
     * Detección avanzada de documento/folio/ticket mediante:
     * 1. Análisis de luminancia + baja saturación cromática (papel blanco/crema/gris).
     * 2. Erosión morfológica para romper puentes finos con reflejos o suelo.
     * 3. Búsqueda del componente conexo principal (BFS Flood-Fill) más cercano al centro
     *    para ignorar reflejos de radio, rotuladores o baldosas del fondo.
     * 4. Relleno de huecos internos (texto/dibujos oscuros dentro del folio).
     * 5. Extracción de las 4 esquinas reales sobre el contorno del componente aislado.
     */
    fun detectDocumentCorners(source: Bitmap): DocumentQuad {
        val targetW = 180
        val scale = targetW.toFloat() / max(1, source.width)
        val targetH = (source.height * scale).toInt().coerceIn(80, 320)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)

        val w = small.width
        val h = small.height
        val n = w * h
        val pixels = IntArray(n)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small != source) small.recycle()

        val lum = IntArray(n)
        val sat = IntArray(n)
        val hist = IntArray(256)

        var borderLumSum = 0L
        var borderCount = 0

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val p = pixels[rowOff + x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val l = (r * 299 + g * 587 + b * 114) / 1000
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                lum[rowOff + x] = l
                sat[rowOff + x] = maxC - minC
                hist[l]++

                if (x < 6 || x >= w - 6 || y < 6 || y >= h - 6) {
                    borderLumSum += l
                    borderCount++
                }
            }
        }

        // Calcular umbral óptimo de Otsu para separar fondo oscuro de papel claro
        val otsuThresh = computeOtsuThreshold(hist, n)
        val avgBorder = if (borderCount > 0) (borderLumSum / borderCount).toInt() else 100
        val paperLumThresh = max(otsuThresh, avgBorder + 18).coerceIn(85, 215)

        // 1. Máscara inicial de papel (claro y baja saturación cromática)
        val rawMask = BooleanArray(n)
        for (i in 0 until n) {
            if (lum[i] >= paperLumThresh && sat[i] <= 75) {
                rawMask[i] = true
            }
        }

        // 2. Rellenar huecos internos oscuros dentro de la hoja (texto, tablas, dibujos):
        //    Hacemos BFS de "fondo" desde los 4 bordes exteriores; todo lo que no sea alcanzable
        //    desde los bordes forma parte del interior del documento.
        val isExteriorBg = BooleanArray(n)
        val queue = IntArray(n)
        var qHead = 0
        var qTail = 0

        fun enqueueIfBg(idx: Int) {
            if (!rawMask[idx] && !isExteriorBg[idx]) {
                isExteriorBg[idx] = true
                queue[qTail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x)
            enqueueIfBg((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueIfBg(y * w)
            enqueueIfBg(y * w + (w - 1))
        }

        while (qHead < qTail) {
            val idx = queue[qHead++]
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueueIfBg(idx - 1)
            if (x < w - 1) enqueueIfBg(idx + 1)
            if (y > 0) enqueueIfBg(idx - w)
            if (y < h - 1) enqueueIfBg(idx + w)
        }

        val filledMask = BooleanArray(n) { i -> rawMask[i] || !isExteriorBg[i] }

        // 3. Erosión morfológica de radio 2 para desconectar el folio de objetos/baldosas que lo rocen
        val eroded = erode(filledMask, w, h, radius = 2)

        // 4. Encontrar el mejor componente conexo (el más grande con peso extra por cercanía al centro)
        val labels = IntArray(n) { -1 }
        var bestLabel = -1
        var bestScore = 0.0
        val centerX = w / 2.0
        val centerY = h / 2.0
        val maxDist = hypot(centerX, centerY).coerceAtLeast(1.0)
        var currentLabel = 0

        for (i in 0 until n) {
            if (!eroded[i] || labels[i] != -1) continue
            qHead = 0
            qTail = 0
            labels[i] = currentLabel
            queue[qTail++] = i
            var count = 0
            var sumX = 0.0
            var sumY = 0.0

            while (qHead < qTail) {
                val idx = queue[qHead++]
                val x = idx % w
                val y = idx / w
                count++
                sumX += x
                sumY += y

                if (x > 0 && eroded[idx - 1] && labels[idx - 1] == -1) {
                    labels[idx - 1] = currentLabel; queue[qTail++] = idx - 1
                }
                if (x < w - 1 && eroded[idx + 1] && labels[idx + 1] == -1) {
                    labels[idx + 1] = currentLabel; queue[qTail++] = idx + 1
                }
                if (y > 0 && eroded[idx - w] && labels[idx - w] == -1) {
                    labels[idx - w] = currentLabel; queue[qTail++] = idx - w
                }
                if (y < h - 1 && eroded[idx + w] && labels[idx + w] == -1) {
                    labels[idx + w] = currentLabel; queue[qTail++] = idx + w
                }
            }

            val areaFraction = count.toDouble() / n.toDouble()
            if (areaFraction in 0.04..0.95) {
                val cx = sumX / count
                val cy = sumY / count
                val distNorm = hypot(cx - centerX, cy - centerY) / maxDist
                // Preferir componentes grandes centrados (un folio/ticket suele estar en la zona central)
                val centerBonus = (1.35 - distNorm).coerceAtLeast(0.25)
                val score = count * centerBonus
                if (score > bestScore) {
                    bestScore = score
                    bestLabel = currentLabel
                }
            }
            currentLabel++
        }

        if (bestLabel == -1) {
            return DocumentQuad()
        }

        // 5. Aislar únicamente el componente ganador y dilatarlo (radio 2) para recuperar los bordes exactos
        val winnerOnly = BooleanArray(n) { labels[it] == bestLabel }
        val finalDocMask = dilate(winnerOnly, w, h, radius = 2)

        // 6. Extraer las 4 esquinas extremas exclusivamente del componente del documento
        var tlX = w; var tlY = h; var minSum = Int.MAX_VALUE
        var brX = 0; var brY = 0; var maxSum = Int.MIN_VALUE
        var trX = 0; var trY = h; var maxDiff = Int.MIN_VALUE
        var blX = w; var blY = 0; var minDiff = Int.MAX_VALUE

        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val idx = rowOff + x
                if (!finalDocMask[idx]) continue
                // Solo evaluar píxeles de borde del componente
                if (finalDocMask[idx - 1] && finalDocMask[idx + 1] && finalDocMask[idx - w] && finalDocMask[idx + w]) {
                    continue
                }
                val sum = x + y
                val diff = x - y
                if (sum < minSum) { minSum = sum; tlX = x; tlY = y }
                if (sum > maxSum) { maxSum = sum; brX = x; brY = y }
                if (diff > maxDiff) { maxDiff = diff; trX = x; trY = y }
                if (diff < minDiff) { minDiff = diff; blX = x; blY = y }
            }
        }

        if (minSum == Int.MAX_VALUE) return DocumentQuad()

        val tl = Offset((tlX.toFloat() / w).coerceIn(0.01f, 0.90f), (tlY.toFloat() / h).coerceIn(0.01f, 0.90f))
        val tr = Offset((trX.toFloat() / w).coerceIn(0.10f, 0.99f), (trY.toFloat() / h).coerceIn(0.01f, 0.90f))
        val br = Offset((brX.toFloat() / w).coerceIn(0.10f, 0.99f), (brY.toFloat() / h).coerceIn(0.10f, 0.99f))
        val bl = Offset((blX.toFloat() / w).coerceIn(0.01f, 0.90f), (blY.toFloat() / h).coerceIn(0.10f, 0.99f))

        // Validar coherencia geométrica mínima
        val widthTop = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble())
        val heightLeft = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble())
        if (widthTop < 0.15 || heightLeft < 0.15 || tr.x <= tl.x + 0.08f || br.y <= tr.y + 0.08f) {
            return DocumentQuad()
        }

        return DocumentQuad(topLeft = tl, topRight = tr, bottomRight = br, bottomLeft = bl)
    }

    private fun computeOtsuThreshold(hist: IntArray, total: Int): Int {
        var sum = 0L
        for (i in 0..255) sum += i.toLong() * hist[i]
        var sumB = 0L
        var wB = 0
        var maxVar = 0.0
        var threshold = 140
        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += t.toLong() * hist[t]
            val mB = sumB.toDouble() / wB
            val mF = (sum - sumB).toDouble() / wF
            val diff = mB - mF
            val betweenVar = wB.toDouble() * wF.toDouble() * diff * diff
            if (betweenVar > maxVar) {
                maxVar = betweenVar
                threshold = t
            }
        }
        return threshold
    }

    private fun erode(src: BooleanArray, w: Int, h: Int, radius: Int): BooleanArray {
        val dst = BooleanArray(w * h)
        for (y in radius until h - radius) {
            for (x in radius until w - radius) {
                var allSet = true
                loop@ for (dy in -radius..radius) {
                    val row = (y + dy) * w
                    for (dx in -radius..radius) {
                        if (!src[row + x + dx]) {
                            allSet = false
                            break@loop
                        }
                    }
                }
                dst[y * w + x] = allSet
            }
        }
        return dst
    }

    private fun dilate(src: BooleanArray, w: Int, h: Int, radius: Int): BooleanArray {
        val dst = BooleanArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!src[y * w + x]) continue
                val yMin = max(0, y - radius)
                val yMax = min(h - 1, y + radius)
                val xMin = max(0, x - radius)
                val xMax = min(w - 1, x + radius)
                for (ny in yMin..yMax) {
                    val row = ny * w
                    for (nx in xMin..xMax) {
                        dst[row + nx] = true
                    }
                }
            }
        }
        return dst
    }

    /**
     * Aplica una transformación proyectiva exacta (Matrix.setPolyToPoly) que endereza
     * cualquier documento/cartel fotografiado en perspectiva a un rectángulo plano perfecto.
     */
    fun warpPerspectiveDocument(source: Bitmap, quad: DocumentQuad): Bitmap {
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()

        val tlX = quad.topLeft.x * sw; val tlY = quad.topLeft.y * sh
        val trX = quad.topRight.x * sw; val trY = quad.topRight.y * sh
        val brX = quad.bottomRight.x * sw; val brY = quad.bottomRight.y * sh
        val blX = quad.bottomLeft.x * sw; val blY = quad.bottomLeft.y * sh

        // Calcular dimensiones reales del documento enderezado preservando máxima nitidez
        val widthTop = hypot((trX - tlX).toDouble(), (trY - tlY).toDouble())
        val widthBottom = hypot((brX - blX).toDouble(), (brY - blY).toDouble())
        val heightLeft = hypot((blX - tlX).toDouble(), (blY - tlY).toDouble())
        val heightRight = hypot((brX - trX).toDouble(), (brY - trY).toDouble())

        var outW = max(widthTop, widthBottom).toInt().coerceAtLeast(100)
        var outH = max(heightLeft, heightRight).toInt().coerceAtLeast(100)

        // Límite seguro de RAM (máx 2600px en lado mayor)
        val maxLimit = 2600
        if (outW > maxLimit || outH > maxLimit) {
            val scale = min(maxLimit.toFloat() / outW, maxLimit.toFloat() / outH)
            outW = (outW * scale).toInt().coerceAtLeast(100)
            outH = (outH * scale).toInt().coerceAtLeast(100)
        }

        val srcPoints = floatArrayOf(
            tlX, tlY,
            trX, trY,
            brX, brY,
            blX, blY
        )
        val dstPoints = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat()
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = true
            isDither = true
        }
        canvas.drawBitmap(source, matrix, paint)
        return output
    }

    /**
     * Recorta el bitmap usando coordenadas normalizadas (0.0..1.0).
     */
    fun cropBitmapNormalized(
        source: Bitmap,
        leftNorm: Float,
        topNorm: Float,
        rightNorm: Float,
        bottomNorm: Float
    ): Bitmap {
        val x = (leftNorm.coerceIn(0f, 0.98f) * source.width).toInt()
        val y = (topNorm.coerceIn(0f, 0.98f) * source.height).toInt()
        val r = (rightNorm.coerceIn(0.02f, 1f) * source.width).toInt()
        val b = (bottomNorm.coerceIn(0.02f, 1f) * source.height).toInt()
        val w = (r - x).coerceAtLeast(16).coerceAtMost(source.width - x)
        val h = (b - y).coerceAtLeast(16).coerceAtMost(source.height - y)
        return Bitmap.createBitmap(source, x, y, w, h)
    }
}
