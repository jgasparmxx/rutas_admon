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

actual suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray, fullTextMsg: String,
    transparency: Float,
    groupName: String
): String? {
    return try {
        val context = com.gaspar.rutas.admon.MainActivity.appContext
        val options = android.graphics.BitmapFactory.Options().apply { inMutable = true }
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(backgroundBytes, 0, backgroundBytes.size, options)
            ?: return null
            
        val canvas = android.graphics.Canvas(bitmap)
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        
        val baseSize = kotlin.math.min(width, height)
        val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0D47A1")
            textSize = baseSize * 0.06f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#B71C1C")
            textSize = baseSize * 0.035f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            textAlign = android.graphics.Paint.Align.CENTER
        }

                val alpha = (255 * (100f - transparency) / 100f).toInt().coerceIn(0, 255)
        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(alpha, 255, 253, 227) // Matte pale yellow with dynamic opacity
            style = android.graphics.Paint.Style.FILL
        }
        val marginX = width * 0.03f
        val marginY = height * 0.03f
        canvas.drawRoundRect(
            android.graphics.RectF(marginX, marginY, width - marginX, height - marginY),
            width * 0.02f, width * 0.02f, bgPaint
        )

        var y = height * 0.05f + titlePaint.textSize
        val tipo = if (convocatoria.tipoRuta == "E") "EVENTO" else "RUTA"
        canvas.drawText("$tipo: ${convocatoria.idRuta}", width/2f, y, titlePaint)
        y += titlePaint.textSize * 1.5f
        
        val finalGroupName = if (groupName.isNotBlank()) groupName else convocatoria.nombreAgrupacion.ifBlank { "Rutas Admon" }
        canvas.drawText(finalGroupName, width/2f, y, subPaint)
        y += subPaint.textSize * 1.5f
        
        val cleanMsg = fullTextMsg.replace("*", "").replace("_", "")
        
        var textSizeToUse = baseSize * 0.035f
        var textPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = textSizeToUse
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        
        var staticLayout = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.text.StaticLayout.Builder.obtain(cleanMsg, 0, cleanMsg.length, textPaint, (width * 0.9f).toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()
        } else {
            @Suppress("DEPRECATION")
            android.text.StaticLayout(cleanMsg, textPaint, (width * 0.9f).toInt(), android.text.Layout.Alignment.ALIGN_NORMAL, 1.1f, 0f, false)
        }
        
        // Auto-scale font size if it exceeds the image height
        while (y + staticLayout.height > height * 0.95f && textSizeToUse > 10f) {
            textSizeToUse -= 2f
            textPaint.textSize = textSizeToUse
            staticLayout = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                android.text.StaticLayout.Builder.obtain(cleanMsg, 0, cleanMsg.length, textPaint, (width * 0.9f).toInt())
                    .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.1f)
                    .setIncludePad(false)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                android.text.StaticLayout(cleanMsg, textPaint, (width * 0.9f).toInt(), android.text.Layout.Alignment.ALIGN_NORMAL, 1.1f, 0f, false)
            }
        }
            
        canvas.save()
        canvas.translate(width * 0.05f, y)
        staticLayout.draw(canvas)
        canvas.restore()

        val picturesDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES)
        if (!picturesDir.exists()) {
            picturesDir.mkdirs()
        }
        val file = java.io.File(picturesDir, fileName)
        val out = java.io.FileOutputStream(file)
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
        out.flush()
        out.close()
        
        android.media.MediaScannerConnection.scanFile(
            context,
            arrayOf(file.absolutePath),
            arrayOf("image/jpeg")
        ) { _, _ -> }

        android.os.Handler(android.os.Looper.getMainLooper()).post {
            android.widget.Toast.makeText(context, "Flyer guardado en Imágenes: $fileName", android.widget.Toast.LENGTH_LONG).show()
        }
        
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}






