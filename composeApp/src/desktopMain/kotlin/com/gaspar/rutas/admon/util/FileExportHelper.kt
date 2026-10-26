package com.gaspar.rutas.admon.util

import java.io.File
import java.io.FileWriter

actual fun exportToCsv(fileName: String, content: String): Boolean {
    return try {
        val userHome = System.getProperty("user.home")
        val downloadsDir = File(userHome, "Downloads")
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
        val userHome = System.getProperty("user.home")
        val downloadsDir = File(userHome, "Downloads")
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val file = File(downloadsDir, fileName)
        
        val writer = com.itextpdf.kernel.pdf.PdfWriter(file)
        val pdf = com.itextpdf.kernel.pdf.PdfDocument(writer)
        val document = com.itextpdf.layout.Document(pdf)
        
        val title = com.itextpdf.layout.element.Paragraph(data.agrupacion)
            .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
            .setBold()
            .setFontSize(18f)
        document.add(title)
        
        val date = com.itextpdf.layout.element.Paragraph("Emisión: ${data.fechaEmision}")
            .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.RIGHT)
            .setFontSize(10f)
        document.add(date)
        
        document.add(com.itextpdf.layout.element.Paragraph("Ruta: ${data.rutaNombre}"))
        
        val salida = com.itextpdf.layout.element.Paragraph("Salida: ${data.fechaSalida}").setBold()
        document.add(salida)
        
        document.add(com.itextpdf.layout.element.Paragraph("\n"))
        
        val table = com.itextpdf.layout.element.Table(5).useAllAvailableWidth()
        
        fun createHeaderCell(text: String): com.itextpdf.layout.element.Cell {
            return com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph(text).setBold())
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
        }
        
        table.addHeaderCell(createHeaderCell("Nombre"))
        table.addHeaderCell(createHeaderCell("Email"))
        table.addHeaderCell(createHeaderCell("Telefono"))
        table.addHeaderCell(createHeaderCell("Aporte"))
        table.addHeaderCell(createHeaderCell("Resta"))
        
        fun createCell(text: String): com.itextpdf.layout.element.Cell {
            return com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph(text))
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
        }
        
        data.participantes.forEach {
            table.addCell(createCell(it.nombre))
            table.addCell(createCell(it.email))
            table.addCell(createCell(it.telefono))
            table.addCell(createCell(if (data.cooperacionMinima > 0) "$${it.pago}" else "N/A"))
            
            val restaText = if (data.cooperacionMinima > 0) {
                val resta = data.cooperacionMinima - it.pago
                if (resta > 0) "$${resta}" else "$0.0"
            } else ""
            table.addCell(createCell(restaText))
        }
        
        document.add(table)
        
        // Agregar footer de totales si hay cooperacion minima
        if (data.cooperacionMinima > 0.0) {
            val actualTotal = data.participantes.sumOf { it.pago }
            val totalResta = data.participantes.sumOf { 
                val diff = data.cooperacionMinima - it.pago
                if (diff > 0) diff else 0.0 
            }
            val porcentaje = if (data.costo > 0.0) ((actualTotal / data.costo) * 100).toInt() else 0
            
            document.add(com.itextpdf.layout.element.Paragraph("\n"))
            
            val footerTable = com.itextpdf.layout.element.Table(4).useAllAvailableWidth()
            
            val cellAvance = com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph("Avance").setFontSize(9f).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .add(com.itextpdf.layout.element.Paragraph("$porcentaje%").setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                
            val cellCosto = com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph("Costo").setFontSize(9f).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .add(com.itextpdf.layout.element.Paragraph("$${data.costo}").setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                
            val cellTotal = com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph("Recaudado").setFontSize(9f).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .add(com.itextpdf.layout.element.Paragraph("$$actualTotal").setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                
            val cellPorRecaudar = com.itextpdf.layout.element.Cell()
                .add(com.itextpdf.layout.element.Paragraph("Por Recaudar").setFontSize(9f).setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .add(com.itextpdf.layout.element.Paragraph("$$totalResta").setBold().setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                
            footerTable.addCell(cellAvance)
            footerTable.addCell(cellCosto)
            footerTable.addCell(cellTotal)
            footerTable.addCell(cellPorRecaudar)
            
            document.add(footerTable)
        } else {
            document.add(com.itextpdf.layout.element.Paragraph("\nConvocatoria gratuita. Asistentes: ${data.participantes.size}")
                .setBold()
                .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER))
        }
        
        document.close()
        
        true
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

actual fun saveAndOpenDocument(fileName: String, bytes: ByteArray): String? {
    return try {
        val userHome = System.getProperty("user.home")
        val downloadsDir = File(userHome, "Downloads")
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        val file = File(downloadsDir, fileName)
        file.writeBytes(bytes)
        
        // Attempt to open the file using the default system application (browser, PDF viewer, etc.)
        if (java.awt.Desktop.isDesktopSupported()) {
            java.awt.Desktop.getDesktop().open(file)
        }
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
        val inputStream = java.io.ByteArrayInputStream(backgroundBytes)
        val originalImage = javax.imageio.ImageIO.read(inputStream) ?: return null
        
        // Convert to a standard TYPE_INT_RGB image to avoid crashes on createGraphics
        // or when writing back to JPG.
        val image = java.awt.image.BufferedImage(
            originalImage.width,
            originalImage.height,
            java.awt.image.BufferedImage.TYPE_INT_RGB
        )
        val g2d = image.createGraphics()
        g2d.drawImage(originalImage, 0, 0, null)
        
        g2d.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
        g2d.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        
        val width = image.width
        val height = image.height
        
        val baseSize = kotlin.math.min(width, height).toFloat()
        val titleFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, (baseSize * 0.06).toInt())
        val subFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, (baseSize * 0.035).toInt())
        var bodyFontSize = (baseSize * 0.035).toInt()
        
        fun drawTextNoShadow(text: String, font: java.awt.Font, color: java.awt.Color, yPos: Int, alignCenter: Boolean = true, xPos: Int = 0) {
            g2d.font = font
            val metrics = g2d.fontMetrics
            val x = if (alignCenter) (width - metrics.stringWidth(text)) / 2 else xPos
            g2d.color = color
            g2d.drawString(text, x, yPos)
        }

        val plateMarginX = (width * 0.03).toInt()
        val plateMarginY = (height * 0.03).toInt()
                val alpha = (255 * (100f - transparency) / 100f).toInt().coerceIn(0, 255)
        g2d.color = java.awt.Color(255, 253, 227, alpha) // Matte pale yellow with dynamic opacity
        g2d.fillRoundRect(plateMarginX, plateMarginY, width - 2 * plateMarginX, height - 2 * plateMarginY, (width * 0.04).toInt(), (width * 0.04).toInt())

        var y = (height * 0.05 + titleFont.size).toInt()
        val tipo = if (convocatoria.tipoRuta == "E") "EVENTO" else "RUTA"
        drawTextNoShadow("$tipo: ${convocatoria.idRuta}", titleFont, java.awt.Color(13, 71, 161), y)
        y += (titleFont.size * 1.5).toInt()
        
        val finalGroupName = if (groupName.isNotBlank()) groupName else convocatoria.nombreAgrupacion.ifBlank { "Rutas Admon" }
        drawTextNoShadow(finalGroupName, subFont, java.awt.Color(183, 28, 28), y)
        y += (subFont.size * 1.5).toInt()
        
        val cleanMsg = fullTextMsg.replace("*", "").replace("_", "")
        val margin = (width * 0.05).toInt()
        val maxWidth = width - 2 * margin
        
        var linesCount = cleanMsg.split("\n").size
        while (y + (linesCount * bodyFontSize * 1.2) > height * 0.95 && bodyFontSize > 10) {
            bodyFontSize -= 2
        }
        
        val bodyFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, bodyFontSize)
        g2d.font = bodyFont
        val metrics = g2d.fontMetrics
        
        val lines = cleanMsg.split("\n")
        
        for (line in lines) {
            val words = line.split(" ")
            var currentLine = ""
            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (metrics.stringWidth(testLine) < maxWidth) {
                    currentLine = testLine
                } else {
                    drawTextNoShadow(currentLine, bodyFont, java.awt.Color.BLACK, y, false, margin)
                    y += metrics.height
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) {
                drawTextNoShadow(currentLine, bodyFont, java.awt.Color.BLACK, y, false, margin)
                y += metrics.height
            }
        }
        
        g2d.dispose()

        val userHome = System.getProperty("user.home")
        val downloadsDir = java.io.File(userHome, "Downloads")
        if (!downloadsDir.exists()) downloadsDir.mkdirs()
        
        val file = java.io.File(downloadsDir, fileName)
        javax.imageio.ImageIO.write(image, "jpg", file)
        
        if (java.awt.Desktop.isDesktopSupported()) {
            java.awt.Desktop.getDesktop().open(file)
        }
        
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}






