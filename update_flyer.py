import os

def update_android():
    path = r"c:\GASPAR\baches\rutas_admon\composeApp\src\androidMain\kotlin\com\gaspar\rutas\admon\util\FileExportHelper.kt"
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        content = f.read()

    target = '''actual suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray'''
    
    replacement = '''actual suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray,
    fullTextMsg: String'''
    
    if target in content:
        content = content.replace(target, replacement)
    
    body_start = content.find("val width = canvas.width.toFloat()")
    body_end = content.find("val cacheDir = context.cacheDir")
    
    if body_start != -1 and body_end != -1:
        new_body = '''val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        
        val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0D47A1") // Dark Blue
            textSize = width * 0.08f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            setShadowLayer(4f, 2f, 2f, android.graphics.Color.WHITE)
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#B71C1C") // Dark Red
            textSize = width * 0.05f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            setShadowLayer(4f, 2f, 2f, android.graphics.Color.WHITE)
            textAlign = android.graphics.Paint.Align.CENTER
        }

        var y = height * 0.05f
        val tipo = if (convocatoria.tipoRuta == "E") "EVENTO" else "RUTA"
        canvas.drawText("$tipo: ${convocatoria.idRuta}", width/2f, y, titlePaint)
        y += titlePaint.textSize * 1.2f
        
        canvas.drawText(convocatoria.nombreAgrupacion.ifBlank { "Rutas Admon" }, width/2f, y, subPaint)
        y += subPaint.textSize * 1.5f
        
        val textPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = width * 0.035f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            setShadowLayer(3f, 1f, 1f, android.graphics.Color.WHITE)
        }
        
        val staticLayout = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.text.StaticLayout.Builder.obtain(fullTextMsg, 0, fullTextMsg.length, textPaint, (width * 0.9f).toInt())
                .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.1f)
                .setIncludePad(false)
                .build()
        } else {
            @Suppress("DEPRECATION")
            android.text.StaticLayout(fullTextMsg, textPaint, (width * 0.9f).toInt(), android.text.Layout.Alignment.ALIGN_NORMAL, 1.1f, 0f, false)
        }
            
        canvas.save()
        canvas.translate(width * 0.05f, y)
        staticLayout.draw(canvas)
        canvas.restore()

        '''
        content = content[:body_start] + new_body + content[body_end:]

    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

def update_desktop():
    path = r"c:\GASPAR\baches\rutas_admon\composeApp\src\desktopMain\kotlin\com\gaspar\rutas\admon\util\FileExportHelper.kt"
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        content = f.read()

    target = '''actual suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray'''
    
    replacement = '''actual suspend fun exportFlyerToJpg(
    fileName: String,
    convocatoria: com.gaspar.rutas.admon.data.InvitacionRutaEntity,
    backgroundBytes: ByteArray,
    fullTextMsg: String'''
    
    if target in content:
        content = content.replace(target, replacement)
        
    body_start = content.find("val width = image.width")
    body_end = content.find("g2d.dispose()")
    
    if body_start != -1 and body_end != -1:
        new_body = '''val width = image.width
        val height = image.height
        
        val titleFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, (width * 0.08).toInt())
        val subFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, (width * 0.05).toInt())
        val bodyFont = java.awt.Font("SansSerif", java.awt.Font.BOLD, (width * 0.035).toInt())
        
        fun drawShadowText(text: String, font: java.awt.Font, color: java.awt.Color, shadowColor: java.awt.Color, yPos: Int, alignCenter: Boolean = true, xPos: Int = 0) {
            g2d.font = font
            val metrics = g2d.fontMetrics
            val x = if (alignCenter) (width - metrics.stringWidth(text)) / 2 else xPos
            
            g2d.color = shadowColor
            g2d.drawString(text, x + 2, yPos + 2)
            
            g2d.color = color
            g2d.drawString(text, x, yPos)
        }

        var y = (height * 0.08).toInt()
        val tipo = if (convocatoria.tipoRuta == "E") "EVENTO" else "RUTA"
        drawShadowText("$tipo: ${convocatoria.idRuta}", titleFont, java.awt.Color(13, 71, 161), java.awt.Color.WHITE, y)
        y += (titleFont.size * 1.2).toInt()
        
        drawShadowText(convocatoria.nombreAgrupacion.ifBlank { "Rutas Admon" }, subFont, java.awt.Color(183, 28, 28), java.awt.Color.WHITE, y)
        y += (subFont.size * 1.5).toInt()
        
        g2d.font = bodyFont
        val metrics = g2d.fontMetrics
        val lines = fullTextMsg.split("\\n")
        val margin = (width * 0.05).toInt()
        val maxWidth = width - 2 * margin
        
        for (line in lines) {
            val words = line.split(" ")
            var currentLine = ""
            for (word in words) {
                val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (metrics.stringWidth(testLine) < maxWidth) {
                    currentLine = testLine
                } else {
                    drawShadowText(currentLine, bodyFont, java.awt.Color.BLACK, java.awt.Color.WHITE, y, false, margin)
                    y += metrics.height
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) {
                drawShadowText(currentLine, bodyFont, java.awt.Color.BLACK, java.awt.Color.WHITE, y, false, margin)
                y += metrics.height
            }
        }
        
        '''
        content = content[:body_start] + new_body + content[body_end:]

    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

def update_ui():
    path = r"c:\GASPAR\baches\rutas_admon\composeApp\src\commonMain\kotlin\com\gaspar\rutas\admon\ui\screens\ConvocationsScreen.kt"
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        content = f.read()

    if "var flyerMsg by remember { mutableStateOf(\"\") }" not in content:
        content = content.replace(
            "var showFlyerThemeDialog by remember { mutableStateOf(false) }",
            "var showFlyerThemeDialog by remember { mutableStateOf(false) }\n    var flyerMsg by remember { mutableStateOf(\"\") }"
        )

    target_btn = '''Button(
                        onClick = { 
                            showFlyerThemeDialog = true
                            showShareDialog = false
                        },'''
    rep_btn = '''Button(
                        onClick = { 
                            flyerMsg = msg
                            showFlyerThemeDialog = true
                            showShareDialog = false
                        },'''
    content = content.replace(target_btn, rep_btn)

    target_export = "val path = com.gaspar.rutas.admon.util.exportFlyerToJpg(\"flyer_${System.currentTimeMillis()}.jpg\", conv, bytes)"
    rep_export = "val path = com.gaspar.rutas.admon.util.exportFlyerToJpg(\"flyer_${System.currentTimeMillis()}.jpg\", conv, bytes, flyerMsg)"
    content = content.replace(target_export, rep_export)

    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

update_android()
update_desktop()
update_ui()
print("DONE")
