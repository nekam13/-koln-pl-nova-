package cz.skolnicek.app.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream

/** Vykreslí týdenní mřížku do jednostránkového PDF na šířku (A4 landscape). */
object SchedulePdfRenderer {

    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 28f
    private const val HEADER_HEIGHT = 64f
    private const val FOOTER_HEIGHT = 32f
    private const val DAY_HEADER_HEIGHT = 31f
    private const val TIME_COLUMN = 66f

    private const val INK = 0xFF201C25.toInt()
    private const val MUTED = 0xFF6C6673.toInt()
    private const val GRID = 0xFFDCD6E4.toInt()
    private const val HEADER_BG = 0xFFF2EFF7.toInt()
    private const val ROW_ALT = 0xFFFBFAFD.toInt()
    private const val HOLIDAY_BG = 0xFFF7F5FA.toInt()
    private const val ACCENT = 0xFF5B5BD6.toInt()

    fun render(document: SchedulePdfDocument): ByteArray {
        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            draw(page.canvas, document)
            pdf.finishPage(page)
            return ByteArrayOutputStream().use { output ->
                pdf.writeTo(output)
                output.toByteArray()
            }
        } finally {
            pdf.close()
        }
    }

    private fun draw(canvas: Canvas, document: SchedulePdfDocument) {
        canvas.drawColor(Color.WHITE)
        drawHeader(canvas, document)
        drawGrid(canvas, document)
        drawFooter(canvas, document)
    }

    private fun drawHeader(canvas: Canvas, document: SchedulePdfDocument) {
        val accent = paint(ACCENT)
        canvas.drawRoundRect(RectF(MARGIN, MARGIN + 2f, MARGIN + 7f, MARGIN + 48f), 3.5f, 3.5f, accent)
        canvas.drawText("Rozvrh", MARGIN + 17f, MARGIN + 28f, text(26f, INK, bold = true))
        val subtitle = listOf(document.schoolYear, document.weekLabel)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        canvas.drawText(subtitle, MARGIN + 18f, MARGIN + 47f, text(10.5f, MUTED))
        val brand = text(10f, MUTED, bold = true)
        brand.textAlign = Paint.Align.RIGHT
        canvas.drawText("Školníček", PAGE_WIDTH - MARGIN, MARGIN + 26f, brand)
        canvas.drawLine(MARGIN, MARGIN + HEADER_HEIGHT, PAGE_WIDTH - MARGIN, MARGIN + HEADER_HEIGHT, stroke(GRID, 0.8f))
    }

    private fun drawGrid(canvas: Canvas, document: SchedulePdfDocument) {
        val top = MARGIN + HEADER_HEIGHT + 8f
        val bottom = PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT
        val dayWidth = (PAGE_WIDTH - 2 * MARGIN - TIME_COLUMN) / 5f
        val rows = document.rows
        val bodyTop = top + DAY_HEADER_HEIGHT
        val rowHeight = if (rows.isEmpty()) 0f else (bottom - bodyTop) / rows.size

        canvas.drawRoundRect(RectF(MARGIN, top, PAGE_WIDTH - MARGIN, top + DAY_HEADER_HEIGHT), 7f, 7f, paint(HEADER_BG))
        canvas.drawText("Čas", MARGIN + 9f, top + 20f, text(9f, MUTED, bold = true))
        document.days.forEachIndexed { index, day ->
            val left = MARGIN + TIME_COLUMN + index * dayWidth
            canvas.drawText(day.name, left + 8f, top + 14f, text(9.5f, INK, bold = true))
            canvas.drawText(day.dateLabel, left + 8f, top + 25f, text(8f, MUTED))
        }

        if (rows.isEmpty()) {
            canvas.drawText(
                "Tento týden nemá žádné vyučovací hodiny.",
                PAGE_WIDTH / 2f,
                (bodyTop + bottom) / 2f,
                text(11f, MUTED).apply { textAlign = Paint.Align.CENTER },
            )
            return
        }

        rows.forEachIndexed { index, row ->
            val rowTop = bodyTop + index * rowHeight
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + rowHeight, paint(ROW_ALT))
            }
            canvas.drawText(row.label, MARGIN + 9f, rowTop + 15f, text(9f, INK, bold = true))
            canvas.drawText(row.time, MARGIN + 9f, rowTop + 25f, text(7f, MUTED))
        }

        document.days.forEachIndexed { dayIndex, day ->
            val left = MARGIN + TIME_COLUMN + dayIndex * dayWidth
            val right = left + dayWidth
            if (day.holiday != null) {
                canvas.drawRect(left + 1f, bodyTop, right - 1f, bottom, paint(HOLIDAY_BG))
                val holidayPaint = text(9.5f, MUTED, bold = true).apply { textAlign = Paint.Align.CENTER }
                canvas.drawText("Volno", (left + right) / 2f, bodyTop + 28f, holidayPaint)
                drawWrappedText(canvas, day.holiday, left + 9f, right - 9f, bodyTop + 43f, text(8f, MUTED))
                return@forEachIndexed
            }

            day.groups.forEach { group ->
                val startIndex = rows.indexOfFirst { it.slot == group.slot }
                if (startIndex < 0) return@forEach
                val endIndex = rows.indexOfFirst { it.slot == group.endSlot }.let { if (it < 0) startIndex else it }
                val cellTop = bodyTop + startIndex * rowHeight + 2.5f
                val cellBottom = bodyTop + (endIndex + 1) * rowHeight - 2.5f
                drawGroup(canvas, group, RectF(left + 2.5f, cellTop, right - 2.5f, cellBottom))
            }
        }

        rows.forEachIndexed { index, _ ->
            val y = bodyTop + index * rowHeight
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, stroke(GRID, 0.55f))
        }
        canvas.drawLine(MARGIN, bottom, PAGE_WIDTH - MARGIN, bottom, stroke(GRID, 0.9f))
        canvas.drawLine(MARGIN + TIME_COLUMN, top, MARGIN + TIME_COLUMN, bottom, stroke(GRID, 0.8f))
        for (index in 0 until document.days.size - 1) {
            val x = MARGIN + TIME_COLUMN + (index + 1) * dayWidth
            canvas.drawLine(x, top, x, bottom, stroke(GRID, 0.55f))
        }
    }

    private fun drawGroup(canvas: Canvas, group: SchedulePdfGroup, rect: RectF) {
        canvas.drawRoundRect(rect, 5f, 5f, paint(group.background))
        if (group.changed) {
            canvas.drawRoundRect(rect, 5f, 5f, stroke(group.foreground, 1.1f))
        }
        val innerLeft = rect.left + 5f
        val innerRight = rect.right - 5f
        val width = innerRight - innerLeft
        val abbr = text(8.4f, group.foreground, bold = true)
        canvas.drawText(group.abbr, innerLeft, rect.top + 9.5f, abbr)
        val time = text(6.8f, group.foreground).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("${group.start}–${group.end}", innerRight, rect.top + 9.5f, time)
        drawFittedText(canvas, group.subjectName, innerLeft, rect.top + 19.5f, width, text(8.2f, group.foreground, bold = true))
        val meta = listOf(group.teacher, group.room).filter { it.isNotBlank() }.joinToString(" · ")
        if (meta.isNotBlank()) {
            drawFittedText(canvas, meta, innerLeft, rect.top + 28.5f, width, text(6.9f, group.foreground))
        }
        val note = if (group.dropped) "Odpadlo" else group.note
        if (note.isNotBlank() && rect.height() >= 38f) {
            drawFittedText(canvas, note, innerLeft, rect.top + 37.5f, width, text(6.6f, group.foreground))
        }
    }

    private fun drawFooter(canvas: Canvas, document: SchedulePdfDocument) {
        val y = PAGE_HEIGHT - MARGIN - 8f
        canvas.drawLine(MARGIN, y - 13f, PAGE_WIDTH - MARGIN, y - 13f, stroke(GRID, 0.8f))
        val note = "Legenda: H0 = nultá hodina · barevný rámeček = suplování · šedá = odpadlá hodina"
        canvas.drawText(note, MARGIN, y, text(7.2f, MUTED))
        val count = document.legend.size
        if (count > 0) {
            val legend = "Předměty: " + document.legend.take(7).joinToString(", ") { it.name } +
                if (count > 7) " +${count - 7}" else ""
            val paint = text(7.2f, MUTED).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(legend, PAGE_WIDTH - MARGIN, y, paint)
        }
    }

    private fun drawWrappedText(canvas: Canvas, value: String, left: Float, right: Float, startY: Float, paint: Paint) {
        val words = value.split(' ')
        var line = ""
        var y = startY
        for (word in words) {
            val next = if (line.isBlank()) word else "$line $word"
            if (paint.measureText(next) <= right - left) {
                line = next
            } else {
                if (line.isNotBlank()) {
                    canvas.drawText(line, left, y, paint)
                    y += paint.textSize + 2f
                }
                line = word
            }
        }
        if (line.isNotBlank()) canvas.drawText(line, left, y, paint)
    }

    private fun drawFittedText(canvas: Canvas, value: String, x: Float, y: Float, maxWidth: Float, paint: Paint) {
        if (value.isBlank()) return
        if (paint.measureText(value) <= maxWidth) {
            canvas.drawText(value, x, y, paint)
            return
        }
        val ellipsis = "…"
        val available = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(0f)
        val count = paint.breakText(value, true, available, null).coerceAtLeast(0)
        canvas.drawText(value.take(count).trimEnd() + ellipsis, x, y, paint)
    }

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun text(size: Float, color: Int, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
}
