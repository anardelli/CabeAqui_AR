package com.cabeaqui.ar.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.cabeaqui.ar.domain.Project
import com.cabeaqui.ar.domain.Room
import com.cabeaqui.ar.domain.Wall
import java.io.File
import java.io.FileOutputStream

class PdfExporter(private val context: Context) {
    fun export(project: Project) {
        val document = PdfDocument()
        try {
            if (project.rooms.isEmpty()) {
                drawPage(document, project, null, 1)
            } else {
                var pageNumber = 1
                project.rooms.forEach { room ->
                    drawPage(document, project, room, pageNumber++)
                    var firstWall = 7
                    while (firstWall < room.walls.size) {
                        drawMeasurementsPage(
                            document,
                            project.name,
                            room,
                            firstWall,
                            pageNumber++
                        )
                        firstWall += 30
                    }
                }
            }

            val safeName = project.name
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .trim('_')
                .ifBlank { "planta" }
            val file = File(context.cacheDir, "$safeName.pdf")
            FileOutputStream(file).use(document::writeTo)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar planta"))
        } finally {
            document.close()
        }
    }

    private fun drawPage(document: PdfDocument, project: Project, room: Room?, pageNumber: Int) {
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        val canvas = page.canvas
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = 0xFF202124.toInt()
        }
        val roomPaint = Paint(titlePaint).apply { textSize = 19f }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14f
            color = 0xFF303030.toInt()
        }

        canvas.drawText(project.name.take(55), 40f, 50f, titlePaint)
        if (room == null) {
            canvas.drawText("Nenhum cômodo cadastrado.", 40f, 100f, textPaint)
        } else {
            canvas.drawText(room.name.take(55), 40f, 92f, roomPaint)
            canvas.drawText("Planta esquemática • medidas em centímetros", 40f, 118f, textPaint)
            drawPlan(canvas, room.walls, textPaint)
            var y = 635f
            room.walls.take(7).forEachIndexed { index, wall ->
                canvas.drawText(
                    "Parede ${index + 1}: ${formatMeters(wall.lengthCm)} m",
                    55f,
                    y,
                    textPaint
                )
                y += 22f
            }
            if (room.walls.isEmpty()) {
                canvas.drawText("Nenhuma parede desenhada.", 55f, 660f, textPaint)
            }
            textPaint.textSize = 10f
            canvas.drawText(
                "Desenho sem escala real; medidas AR podem ser corrigidas manualmente.",
                40f,
                818f,
                textPaint
            )
        }
        document.finishPage(page)
    }

    private fun drawMeasurementsPage(
        document: PdfDocument,
        projectName: String,
        room: Room,
        firstWall: Int,
        pageNumber: Int
    ) {
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = 0xFF202124.toInt()
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14f
            color = 0xFF303030.toInt()
        }
        page.canvas.drawText(projectName.take(55), 40f, 50f, titlePaint)
        page.canvas.drawText("${room.name} • medidas (continuação)", 40f, 90f, titlePaint)
        room.walls
            .drop(firstWall)
            .take(30)
            .forEachIndexed { index, wall ->
                val wallNumber = firstWall + index + 1
                page.canvas.drawText(
                    "Parede $wallNumber: ${formatMeters(wall.lengthCm)} m",
                    55f,
                    135f + index * 22f,
                    textPaint
                )
            }
        document.finishPage(page)
    }

    private fun drawPlan(canvas: Canvas, walls: List<Wall>, textPaint: Paint) {
        val left = 55f
        val top = 155f
        val width = 485f
        val height = 440f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE0E0E0.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(left, top, left + width, top + height, borderPaint)
        if (walls.isEmpty()) return

        val points = walls.flatMap { listOf(it.startX to it.startY, it.endX to it.endY) }
        val minX = points.minOf { it.first }
        val maxX = points.maxOf { it.first }
        val minY = points.minOf { it.second }
        val maxY = points.maxOf { it.second }
        val sourceWidth = (maxX - minX).coerceAtLeast(0.05f)
        val sourceHeight = (maxY - minY).coerceAtLeast(0.05f)
        val scale = minOf((width - 100f) / sourceWidth, (height - 100f) / sourceHeight)
        val contentWidth = sourceWidth * scale
        val contentHeight = sourceHeight * scale
        val offsetX = left + (width - contentWidth) / 2f
        val offsetY = top + (height - contentHeight) / 2f
        fun position(x: Float, y: Float) =
            offsetX + (x - minX) * scale to offsetY + (y - minY) * scale

        val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1565C0.toInt()
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1565C0.toInt() }
        val labelPaint = Paint(textPaint).apply {
            textSize = 12f
            color = 0xFF202124.toInt()
            textAlign = Paint.Align.CENTER
        }
        walls.forEachIndexed { index, wall ->
            val start = position(wall.startX, wall.startY)
            val end = position(wall.endX, wall.endY)
            canvas.drawLine(start.first, start.second, end.first, end.second, wallPaint)
            canvas.drawCircle(start.first, start.second, 5f, pointPaint)
            canvas.drawCircle(end.first, end.second, 5f, pointPaint)
            val labelX = (start.first + end.first) / 2f
            val labelY = (start.second + end.second) / 2f - 9f
            canvas.drawText(
                "${index + 1} • ${formatMeters(wall.lengthCm)} m",
                labelX,
                labelY,
                labelPaint
            )
        }
    }

    private fun formatMeters(centimeters: Int): String =
        "%.2f".format(java.util.Locale.getDefault(), centimeters / 100f)
}
