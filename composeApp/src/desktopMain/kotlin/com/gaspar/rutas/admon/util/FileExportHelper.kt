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
