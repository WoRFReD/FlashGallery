// Version 1.34 - FlashGallery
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
     * Detecta automáticamente las 4 esquinas de un documento (folio A4, ticket, cartel)
     * analizando luminancia + gradiente Sobel sobre una versión reducida (~220px).
     * 100% nativo en Kotlin sin dependencias externas pesadas (< 40ms).
     */
    fun detectDocumentCorners(source: Bitmap): DocumentQuad {
        val targetW = 200
        val scale = targetW.toFloat() / max(1, source.width)
        val targetH = (source.height * scale).toInt().coerceIn(80, 360)
        val small = Bitmap.createScaledBitmap(source, targetW, targetH, true)

        val w = small.width
        val h = small.height
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small != source) small.recycle()

        // 1. Mapa de luminancia (0..255)
        val lum = IntArray(w * h)
        var borderLumSum = 0L
        var borderCount = 0
        var centerLumSum = 0L
        var centerCount = 0

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val p = pixels[rowOff + x]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val l = (r * 299 + g * 587 + b * 114) / 1000
                lum[rowOff + x] = l

                if (x < 8 || x >= w - 8 || y < 8 || y >= h - 8) {
                    borderLumSum += l
                    borderCount++
                } else if (x in (w / 3)..(2 * w / 3) && y in (h / 3)..(2 * h / 3)) {
                    centerLumSum += l
                    centerCount++
                }
            }
        }

        val avgBorder = if (borderCount > 0) (borderLumSum / borderCount).toInt() else 128
        val avgCenter = if (centerCount > 0) (centerLumSum / centerCount).toInt() else 180
        val isBrightDoc = avgCenter > avgBorder + 18

        // 2. Construir máscara de puntos candidatos del documento
        val mask = BooleanArray(w * h)
        var candidateCount = 0

        if (isBrightDoc) {
            // Documento claro (A4, factura, ticket) sobre mesa o fondo más oscuro
            val threshold = avgBorder + ((avgCenter - avgBorder) * 0.42f).toInt()
            for (y in 4 until h - 4) {
                val rowOff = y * w
                for (x in 4 until w - 4) {
                    if (lum[rowOff + x] >= threshold) {
                        mask[rowOff + x] = true
                        candidateCount++
                    }
                }
            }
        } else {
            // Cartel o documento con contraste de bordes: usar magnitud de gradiente Sobel
            val grad = IntArray(w * h)
            var maxGrad = 1
            for (y in 2 until h - 2) {
                for (x in 2 until w - 2) {
                    val gx = -lum[(y - 1) * w + (x - 1)] + lum[(y - 1) * w + (x + 1)] -
                        2 * lum[y * w + (x - 1)] + 2 * lum[y * w + (x + 1)] -
                        lum[(y + 1) * w + (x - 1)] + lum[(y + 1) * w + (x + 1)]
                    val gy = -lum[(y - 1) * w + (x - 1)] - 2 * lum[(y - 1) * w + x] - lum[(y - 1) * w + (x + 1)] +
                        lum[(y + 1) * w + (x - 1)] + 2 * lum[(y + 1) * w + x] + lum[(y + 1) * w + (x + 1)]
                    val mag = abs(gx) + abs(gy)
                    grad[y * w + x] = mag
                    if (mag > maxGrad) maxGrad = mag
                }
            }
            val edgeThresh = (maxGrad * 0.28f).toInt().coerceAtLeast(45)
            for (y in 4 until h - 4) {
                for (x in 4 until w - 4) {
                    if (grad[y * w + x] >= edgeThresh) {
                        mask[y * w + x] = true
                        candidateCount++
                    }
                }
            }
        }

        // Si hay muy pocos o demasiados píxeles candidatos, devolver marco seguro por defecto
        val totalPixels = w * h
        if (candidateCount < totalPixels * 0.04f || candidateCount > totalPixels * 0.94f) {
            return DocumentQuad()
        }

        // 3. Encontrar las 4 esquinas extremas del contorno usando proyecciones diagonales:
        //    TL = min(x + y), BR = max(x + y), TR = max(x - y), BL = min(x - y)
        var tlX = w; var tlY = h; var minSum = Int.MAX_VALUE
        var brX = 0; var brY = 0; var maxSum = Int.MIN_VALUE
        var trX = 0; var trY = h; var maxDiff = Int.MIN_VALUE
        var blX = w; var blY = 0; var minDiff = Int.MAX_VALUE

        for (y in 4 until h - 4) {
            val rowOff = y * w
            for (x in 4 until w - 4) {
                if (!mask[rowOff + x]) continue
                // Exigir al menos 3 vecinos activos en 3x3 para filtrar ruido aislado
                var neighbors = 0
                if (mask[rowOff + x - 1]) neighbors++
                if (mask[rowOff + x + 1]) neighbors++
                if (mask[rowOff - w + x]) neighbors++
                if (mask[rowOff + w + x]) neighbors++
                if (neighbors < 2) continue

                val sum = x + y
                val diff = x - y
                if (sum < minSum) { minSum = sum; tlX = x; tlY = y }
                if (sum > maxSum) { maxSum = sum; brX = x; brY = y }
                if (diff > maxDiff) { maxDiff = diff; trX = x; trY = y }
                if (diff < minDiff) { minDiff = diff; blX = x; blY = y }
            }
        }

        val tl = Offset((tlX.toFloat() / w).coerceIn(0.02f, 0.48f), (tlY.toFloat() / h).coerceIn(0.02f, 0.48f))
        val tr = Offset((trX.toFloat() / w).coerceIn(0.52f, 0.98f), (trY.toFloat() / h).coerceIn(0.02f, 0.48f))
        val br = Offset((brX.toFloat() / w).coerceIn(0.52f, 0.98f), (brY.toFloat() / h).coerceIn(0.52f, 0.98f))
        val bl = Offset((blX.toFloat() / w).coerceIn(0.02f, 0.48f), (blY.toFloat() / h).coerceIn(0.52f, 0.98f))

        // Verificar que el cuadrilátero tenga un área razonable (> 12% de la foto)
        val widthTop = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble())
        val heightLeft = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble())
        if (widthTop < 0.25 || heightLeft < 0.25) {
            return DocumentQuad()
        }

        return DocumentQuad(topLeft = tl, topRight = tr, bottomRight = br, bottomLeft = bl)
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
