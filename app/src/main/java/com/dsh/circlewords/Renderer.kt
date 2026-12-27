package com.dsh.circlewords

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Renderer {
    private val RED = Color.rgb(206, 28, 46)
    private val INK = Color.rgb(28, 28, 28)
    private val BLUE = Color.rgb(25, 76, 156)

    private data class LegendItem(val pick: Pick, val glossLines: List<String>)

    fun render(original: Bitmap, picks: List<Pick>, allBoxes: List<Rect>): Bitmap {
        if (picks.isEmpty()) return original
        val w = original.width
        val h = original.height
        val page = original.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(page)

        val labelFs = (w / 74f).roundToInt().coerceIn(22, 34)
        val legendFs = (w / 56f).roundToInt().coerceIn(26, 42)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = labelFs.toFloat()
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            color = Color.rgb(150, 0, 20)
        }
        val labelOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = RED
        }
        val labelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(242, 255, 255, 255)
        }
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(4f, w / 350f)
            color = RED
        }

        data class Entry(
            val pick: Pick,
            val circle: RectF,
            val labelRect: RectF,
            val label: String
        )

        val padX = max(4, (labelFs * 0.25f).roundToInt())
        val padY = max(3, (labelFs * 0.18f).roundToInt())
        val orderedPicks = picks.sortedWith(
            compareBy<Pick> { it.box.top }.thenBy { it.box.left }
        )
        val entries = orderedPicks.map { p ->
            Entry(
                pick = p,
                circle = RectF(
                    p.box.left - padX.toFloat(),
                    p.box.top - padY.toFloat(),
                    p.box.right + padX.toFloat(),
                    p.box.bottom + padY.toFloat()
                ),
                labelRect = RectF(),
                label = p.label
            )
        }
        val circles = entries.map { it.circle }
        val obstacles = allBoxes.map { RectF(it) }
        val placed = ArrayList<RectF>()
        val gap0 = max(4, (labelFs * 0.25f).roundToInt())
        val step = max(8, (labelFs * 0.5f).roundToInt())
        for (entry in entries) {
            val labelW = ceil(labelPaint.measureText(entry.label)).toInt() + 20
            val labelH = labelFs + 14
            entry.labelRect.set(
                chooseLabelRect(
                    entry.circle, labelW, labelH, w, h,
                    placed, circles, obstacles, gap0, step
                )
            )
            placed.add(RectF(entry.labelRect))
        }
        for (entry in entries) canvas.drawOval(entry.circle, circlePaint)
        for (entry in entries) {
            canvas.drawRoundRect(entry.labelRect, 9f, 9f, labelFill)
            canvas.drawRoundRect(entry.labelRect, 9f, 9f, labelOutline)
            val fm = labelPaint.fontMetrics
            val baseline = entry.labelRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(entry.label, entry.labelRect.left + 10f, baseline, labelPaint)
        }

        val margin = max(24, (w * 0.03f).roundToInt())
        val titleFs = legendFs + 4
        val titleH = (legendFs * 1.8f).roundToInt()
        val wordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = legendFs.toFloat()
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = INK
        }
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (legendFs - 2).toFloat()
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            color = BLUE
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = titleFs.toFloat()
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            color = RED
        }
        val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = RED
        }

        val lineHeight = max(legendFs, (legendFs * 1.15f).roundToInt())
        val rowMin = max(60, (legendFs * 2.0f).roundToInt())
        val col0 = margin
        val col1 = (w * 0.52f).roundToInt()
        val colGap = 24
        val colRight0 = col1 - colGap
        val colRight1 = w - margin

        data class RowLayout(
            val left: LegendItem,
            val right: LegendItem?,
            val height: Int
        )

        val rows = ArrayList<RowLayout>()
        var i = 0
        while (i < entries.size) {
            fun layoutFor(entry: Entry, colX: Int, colRight: Int): LegendItem {
                val wordW = wordPaint.measureText(entry.pick.word)
                val glossX = colX + 28f + wordW + 22f
                val avail = max(40f, colRight - glossX)
                return LegendItem(entry.pick, wrapText(entry.pick.gloss, glossPaint, avail))
            }
            val leftEntry = entries[i]
            val rightEntry = if (i + 1 < entries.size) entries[i + 1] else null
            val left = layoutFor(leftEntry, col0, colRight0)
            val right = rightEntry?.let { layoutFor(it, col1, colRight1) }
            val lineCount = max(left.glossLines.size, right?.glossLines?.size ?: 1)
            val height = max(rowMin, lineCount * lineHeight + 8)
            rows.add(RowLayout(left, right, height))
            i += 2
        }

        val panelH = 24 + titleH + rows.sumOf { it.height } + 24
        val output = Bitmap.createBitmap(w, h + panelH, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(output)
        outCanvas.drawBitmap(page, 0f, 0f, null)
        outCanvas.drawRect(
            0f, h.toFloat(), w.toFloat(), (h + panelH).toFloat(),
            Paint().apply { color = Color.WHITE }
        )
        outCanvas.drawRect(
            0f, h.toFloat(), w.toFloat(), h + 5f,
            Paint().apply { color = RED }
        )
        outCanvas.drawText("重点词与翻译", margin.toFloat(), h + 22f + titleFs, titlePaint)
        var y = h + 22f + titleH
        for (row in rows) {
            drawLegendItem(outCanvas, row.left, col0.toFloat(), y, wordPaint, glossPaint, bulletPaint, lineHeight)
            row.right?.let {
                drawLegendItem(outCanvas, it, col1.toFloat(), y, wordPaint, glossPaint, bulletPaint, lineHeight)
            }
            y += row.height
        }
        page.recycle()
        return output
    }

    private fun drawLegendItem(
        canvas: Canvas,
        item: LegendItem,
        x: Float,
        top: Float,
        wordPaint: Paint,
        glossPaint: Paint,
        bulletPaint: Paint,
        lineHeight: Int
    ) {
        val cy = top + lineHeight / 2f
        canvas.drawCircle(x + 11f, cy, 7f, bulletPaint)
        val wordFm = wordPaint.fontMetrics
        val wordBaseline = top + (lineHeight - (wordFm.descent - wordFm.ascent)) / 2f - wordFm.ascent
        canvas.drawText(item.pick.word, x + 28f, wordBaseline, wordPaint)

        val wordW = wordPaint.measureText(item.pick.word)
        val glossX = x + 28f + wordW + 22f
        val glossFm = glossPaint.fontMetrics
        for (index in item.glossLines.indices) {
            val lineTop = top + index * lineHeight
            val baseline = lineTop + (lineHeight - (glossFm.descent - glossFm.ascent)) / 2f - glossFm.ascent
            canvas.drawText(item.glossLines[index], glossX, baseline, glossPaint)
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = ArrayList<String>()
        if (text.isBlank()) {
            result.add("")
            return result
        }
        var line = StringBuilder()
        for (word in text.split(' ')) {
            if (word.isEmpty()) continue
            val candidate = if (line.isEmpty()) word else line.toString() + " " + word
            if (paint.measureText(candidate) <= maxWidth) {
                line.clear()
                line.append(candidate)
            } else {
                if (line.isNotEmpty()) {
                    result.add(line.toString())
                    line.clear()
                }
                if (paint.measureText(word) <= maxWidth) {
                    line.append(word)
                } else {
                    var index = 0
                    while (index < word.length) {
                        val count = paint.breakText(word.substring(index), true, maxWidth, null)
                        if (count <= 0) break
                        result.add(word.substring(index, index + count))
                        index += count
                    }
                }
            }
        }
        if (line.isNotEmpty()) result.add(line.toString())
        if (result.isEmpty()) result.add("")
        return result
    }

    private fun chooseLabelRect(
        circle: RectF,
        lw: Int,
        lh: Int,
        canvasW: Int,
        canvasH: Int,
        placed: List<RectF>,
        circles: List<RectF>,
        obstacles: List<RectF>,
        gap0: Int,
        step: Int
    ): RectF {
        val lwF = lw.toFloat()
        val lhF = lh.toFloat()
        val cx = circle.centerX()
        val cy = circle.centerY()
        var bestRect: RectF? = null
        var bestScore = Double.MAX_VALUE

        fun add(left: Float, top: Float) {
            val rect = RectF(left, top, left + lwF, top + lhF)
            if (rect.left < 2f || rect.top < 2f ||
                rect.right > canvasW - 2f || rect.bottom > canvasH - 2f
            ) return
            if (overlaps(rect, circle)) return
            for (other in circles) {
                if (other === circle) continue
                if (overlaps(rect, RectF(other.left - 2f, other.top - 2f, other.right + 2f, other.bottom + 2f))) {
                    return
                }
            }
            for (label in placed) {
                if (overlaps(rect, RectF(label.left - 4f, label.top - 4f, label.right + 4f, label.bottom + 4f))) {
                    return
                }
            }

            var overlap = 0.0
            for (box in obstacles) {
                if (box.right <= rect.left || box.left >= rect.right ||
                    box.bottom <= rect.top || box.top >= rect.bottom
                ) continue
                val iw = min(rect.right, box.right) - max(rect.left, box.left)
                val ih = min(rect.bottom, box.bottom) - max(rect.top, box.top)
                if (iw > 0f && ih > 0f) overlap += (iw * ih).toDouble()
            }
            val distance = hypot(
                (rect.centerX() - cx).toDouble(),
                (rect.centerY() - cy).toDouble()
            )
            val score = overlap * 0.035 + distance
            if (score < bestScore) {
                bestScore = score
                bestRect = rect
            }
        }

        for (ring in 0..5) {
            val gap = (gap0 + ring * step).toFloat()
            val xbases = floatArrayOf(
                cx - lwF / 2f,
                circle.left - lwF * 0.25f,
                circle.right - lwF * 0.75f,
                cx - lwF / 2f - step * 2f,
                cx - lwF / 2f + step * 2f,
                cx - lwF / 2f - step * 4f,
                cx - lwF / 2f + step * 4f
            )
            val ybases = floatArrayOf(
                cy - lhF / 2f,
                circle.top - lhF * 0.25f,
                circle.bottom - lhF * 0.75f,
                cy - lhF / 2f - step * 2f,
                cy - lhF / 2f + step * 2f,
                cy - lhF / 2f - step * 4f,
                cy - lhF / 2f + step * 4f
            )
            for (x in xbases) {
                add(x, circle.top - gap - lhF)
                add(x, circle.bottom + gap)
            }
            for (y in ybases) {
                add(circle.left - gap - lwF, y)
                add(circle.right + gap, y)
            }
            add(circle.left - gap - lwF, circle.top - gap - lhF)
            add(circle.right + gap, circle.top - gap - lhF)
            add(circle.left - gap - lwF, circle.bottom + gap)
            add(circle.right + gap, circle.bottom + gap)
        }
        return bestRect ?: RectF(
            circle.left,
            circle.bottom + 6f,
            circle.left + lwF,
            circle.bottom + 6f + lhF
        )
    }

    private fun overlaps(a: RectF, b: RectF): Boolean =
        a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom
}
