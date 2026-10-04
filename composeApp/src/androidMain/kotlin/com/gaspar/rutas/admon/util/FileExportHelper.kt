package com.gaspar.rutas.admon.util

import android.os.Environment
import java.io.File
import java.io.FileWriter

actual fun exportToCsv(fileName: String, content: String): Boolean {
    return try {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val file = File(downloadsDir, fileName)
        val writer = FileWriter(file)
        writer.append(content)
        writer.flush()
        writer.close()
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

actual fun getCurrentDateTimeString(): String {
    return java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.getDefault()).format(java.util.Date())
}

actual fun getFormattedDateTimeString(): String {
    return java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
}

actual fun formatTimestampMillis(millisStr: String): String {
    return try {
        val millis = millisStr.toLong()
        java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))
    } catch (e: Exception) {
        millisStr
    }
}

actual fun exportToPdf(fileName: String, data: PdfExportData): Boolean {
    return try {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        
        val titlePaint = android.graphics.Paint().apply {
            textSize = 18f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
        }
        
        val datePaint = android.graphics.Paint().apply {
            textSize = 10f
            textAlign = android.graphics.Paint.Align.RIGHT
        }
        
        val boldPaint = android.graphics.Paint().apply {
            textSize = 12f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        
        val normalPaint = android.graphics.Paint().apply {
            textSize = 10f
        }
        
        canvas.drawText(data.agrupacion, pageInfo.pageWidth / 2f, 50f, titlePaint)
        canvas.drawText("Emisión: ${data.fechaEmision}", pageInfo.pageWidth - 50f, 70f, datePaint)
        
        canvas.drawText("Ruta: ${data.rutaNombre}", 50f, 100f, normalPaint)
        canvas.drawText("Salida: ${data.fechaSalida}", 50f, 120f, boldPaint)
        
        var yPos = 160f
        val startX = 50f
        val colWidths = listOf(140f, 140f, 90f, 60f, 65f)
        val headers = listOf("Nombre", "Email", "Telefono", "Pago", "Estado")
        
        fun drawRow(row: List<String>, isHeader: Boolean = false) {
            val paint = if (isHeader) boldPaint else normalPaint
            var currentX = startX
            for (i in row.indices) {
                // simple truncate for long strings
                val text = if (row[i].length > 25 && i < 2) row[i].substring(0, 22) + "..." else row[i]
                canvas.drawText(text, currentX, yPos, paint)
                currentX += colWidths[i]
            }
            yPos += 20f
        }
        
        drawRow(headers, true)
        
        data.participantes.forEach {
            if (yPos > pageInfo.pageHeight - 50f) {
                pdfDocument.finishPage(page)
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                yPos = 50f
                drawRow(headers, true)
            }
            drawRow(listOf(it.nombre, it.email, it.telefono, "$${it.pago}", it.estado))
        }
        
        pdfDocument.finishPage(page)
        
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) downloadsDir.mkdirs()
        
        val file = File(downloadsDir, fileName)
        val outputStream = java.io.FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.close()
        
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

actual fun saveAndOpenDocument(fileName: String, bytes: ByteArray): String? {
    return try {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val file = File(downloadsDir, fileName)
        
        val outputStream = java.io.FileOutputStream(file)
        outputStream.write(bytes)
        outputStream.close()
        
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
