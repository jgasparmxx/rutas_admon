package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.gaspar.rutas.admon.data.InvitacionRutaEntity
import com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.SenderistaEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.gaspar.rutas.admon.sync.SyncManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceTabContent(db: RutasAdmonDatabase, selectedConvocation: InvitacionRutaEntity?) {
    val scope = rememberCoroutineScope()
    val dao = db.rutasAdmonDao()

    var showExportMessage by remember { mutableStateOf<String?>(null) }
    
    // Hikers and participants list
    val allHikers by dao.getAllSenderistasFlow().collectAsState(initial = emptyList())
    
    val participants = remember(selectedConvocation) {
        selectedConvocation?.let { dao.getParticipantesForInvitacionFlow(it.idInvitacion) }
    }?.collectAsState(initial = emptyList())

    var showAddParticipantDialog by remember { mutableStateOf(false) }
    var generatedEmailContent by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var participantToDelete by remember { mutableStateOf<ParticipanteInvitacionEntity?>(null) }
    var participantNameToDelete by remember { mutableStateOf("") }
    
    var showDocumentDialog by remember { mutableStateOf(false) }
    var documentToView by remember { mutableStateOf<ParticipanteInvitacionEntity?>(null) }

    // Dialog inputs
    var selectedHikerInput by remember { mutableStateOf<SenderistaEntity?>(null) }
    var cooperationPaidInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {

        Spacer(modifier = Modifier.height(20.dp))

        selectedConvocation?.let { conv ->
            val participantsList = (participants?.value ?: emptyList()).sortedByDescending { part ->
                val fc = part.fechaComprobante
                if (!fc.isNullOrBlank()) fc else {
                    val fr = part.fechaRegistro
                    if (fr.isNotBlank()) fr else part.fupdate.toString()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Asistentes Confirmados",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${participantsList.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val ruta = dao.getRutaById(conv.idRuta)
                                val rutaNombre = ruta?.nombre ?: conv.idRuta
                                val fechaSalida = com.gaspar.rutas.admon.util.formatTimestampMillis(conv.fechaHoraSalida)
                                val fechaEmision = com.gaspar.rutas.admon.util.getFormattedDateTimeString()
                                
                                val csvBuilder = StringBuilder()
                                csvBuilder.append("Ruta,Fecha de Salida,Fecha de Emision\n")
                                csvBuilder.append("\"$rutaNombre\",\"$fechaSalida\",\"$fechaEmision\"\n\n")
                                
                                csvBuilder.append("Nombre,Email,Telefono,Pago,Estado\n")
                                
                                participantsList.forEach { part ->
                                    val senderista = dao.getSenderistaByEmail(part.emailSenderista)
                                    val nombre = senderista?.nombre ?: part.emailSenderista
                                    val email = part.emailSenderista
                                    val telefono = part.telefonoSenderista
                                    val isPaid = part.cooperacion >= conv.cooperacionMinima
                                    val estado = if (isPaid) "Pagado" else "Pendiente"
                                    val pago = part.cooperacion
                                    
                                    csvBuilder.append("\"$nombre\",\"$email\",\"$telefono\",$pago,\"$estado\"\n")
                                }
                                
                                val fileName = "Asistencia_${conv.idRuta}_${com.gaspar.rutas.admon.util.getCurrentDateTimeString()}.csv"
                                val success = com.gaspar.rutas.admon.util.exportToCsv(fileName, csvBuilder.toString())
                                if (success) {
                                    showExportMessage = "Exportado con éxito (CSV):\n$fileName"
                                } else {
                                    showExportMessage = "Error al exportar CSV."
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Exportar a Excel (CSV)",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    IconButton(
                        onClick = {
                            scope.launch {
                                val ruta = dao.getRutaById(conv.idRuta)
                                val rutaNombre = ruta?.nombre ?: conv.idRuta
                                val fechaSalida = com.gaspar.rutas.admon.util.formatTimestampMillis(conv.fechaHoraSalida)
                                val fechaEmision = com.gaspar.rutas.admon.util.getFormattedDateTimeString()
                                
                                val pdfParticipants = participantsList.map { part ->
                                    val senderista = dao.getSenderistaByEmail(part.emailSenderista)
                                    val nombre = senderista?.nombre ?: part.emailSenderista
                                    val email = part.emailSenderista
                                    val telefono = part.telefonoSenderista
                                    val isPaid = part.cooperacion >= conv.cooperacionMinima
                                    val estado = if (isPaid) "Pagado" else "Pendiente"
                                    
                                    com.gaspar.rutas.admon.util.PdfParticipantData(
                                        nombre = nombre,
                                        email = email,
                                        telefono = telefono,
                                        pago = part.cooperacion,
                                        estado = estado
                                    )
                                }
                                
                                val exportData = com.gaspar.rutas.admon.util.PdfExportData(
                                    agrupacion = "MIGUEL HIDALGO", // Configurado
                                    fechaEmision = fechaEmision,
                                    rutaNombre = rutaNombre,
                                    fechaSalida = fechaSalida,
                                    costo = conv.costo,
                                    cooperacionMinima = conv.cooperacionMinima,
                                    participantes = pdfParticipants
                                )
                                
                                val fileName = "Asistencia_${conv.idRuta}_${com.gaspar.rutas.admon.util.getCurrentDateTimeString()}.pdf"
                                val success = com.gaspar.rutas.admon.util.exportToPdf(fileName, exportData)
                                if (success) {
                                    showExportMessage = "Exportado con éxito (PDF):\n$fileName"
                                } else {
                                    showExportMessage = "Error al exportar PDF."
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.PictureAsPdf,
                            contentDescription = "Exportar a PDF",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    
                    if (conv.tipoRuta == "E" && conv.cooperacionMinima > 0.0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = { showAddParticipantDialog = true },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = Color(0xFFFFC107), // Amarillo
                                contentColor = Color.Black // Negro
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add, 
                                contentDescription = "Agregar asistente"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Body List
            if (participantsList.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(participantsList) { index, part ->
                        var hikerName by remember(part.emailSenderista) { mutableStateOf(part.emailSenderista) }
                        LaunchedEffect(part.emailSenderista) {
                            hikerName = dao.getSenderistaByEmail(part.emailSenderista)?.nombre ?: part.emailSenderista
                        }

                        val isPaid = part.cooperacion >= conv.cooperacionMinima

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Datos del Senderista (Nombre, Email, Teléfono)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hikerName,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = part.emailSenderista,
                                            fontSize = 12.sp,
                                            color = Color(0xFF809080)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(3.dp)
                                                .clip(RoundedCornerShape(1.5.dp))
                                                .background(Color(0xFF809080))
                                        )
                                        Text(
                                            text = part.telefonoSenderista,
                                            fontSize = 12.sp,
                                            color = Color(0xFF809080)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                // Estado de Pago (Badge/Pill)
                                var isDownloading by remember { mutableStateOf(false) }
                                val badgeBgColor = if (isPaid) Color(0xFF162F1E) else Color(0xFF3B2E16)
                                val badgeTextColor = if (isPaid) Color(0xFF9ECB9E) else Color(0xFFFFA000)
                                
                                val dateStr = part.fechaComprobante?.toLongOrNull()?.let { 
                                    com.gaspar.rutas.admon.util.formatTimestampMillis(it.toString()) 
                                } ?: part.fechaRegistro.toLongOrNull()?.let { 
                                    com.gaspar.rutas.admon.util.formatTimestampMillis(it.toString()) 
                                } ?: ""
                                
                                val statusText = if (isPaid) {
                                    if (dateStr.isNotEmpty()) "Pagado $dateStr" else "Pagado"
                                } else "Pendiente"

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (conv.cooperacionMinima > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(badgeBgColor)
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "$${part.cooperacion} MXN • $statusText",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeTextColor
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))
                                        
                                        if (isPaid || part.fechaComprobante != null) {
                                            IconButton(
                                                onClick = {
                                                    if (isDownloading) return@IconButton
                                                    scope.launch {
                                                        isDownloading = true
                                                        var currentPart = part
                                                        if (currentPart.comprobantePago == null) {
                                                            val res = com.gaspar.rutas.admon.sync.SyncManager().downloadComprobante(currentPart.idInvitacion, currentPart.emailSenderista)
                                                            if (res.isSuccess) {
                                                                val downloadedBlob = res.getOrNull()
                                                                if (downloadedBlob != null) {
                                                                    currentPart = currentPart.copy(comprobantePago = downloadedBlob)
                                                                    dao.insertParticipante(currentPart)
                                                                }
                                                            }
                                                        }
                                                        documentToView = currentPart
                                                        showDocumentDialog = true
                                                        isDownloading = false
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                if (isDownloading) {
                                                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Description,
                                                        contentDescription = "Ver Comprobante",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Botón de eliminar
                                    IconButton(
                                        onClick = {
                                            participantToDelete = part
                                            participantNameToDelete = hikerName
                                            showDeleteConfirm = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar",
                                            tint = Color(0xFF9E9E9E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val actualTotal = participantsList.sumOf { it.cooperacion }
                        val presupuesto = conv.costo
                        val percentage = if (presupuesto > 0.0) ((actualTotal / presupuesto) * 100).toInt() else 0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (conv.cooperacionMinima > 0.0) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Avance", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                    Text("$percentage%", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Costo", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                    Text("$presupuesto", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                    Text("$$actualTotal", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                Text("Convocatoria gratuita", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${participantsList.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay participantes confirmados para esta convocatoria.", color = Color(0xFF809080), fontSize = 14.sp)
                }
            }
        } ?: Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text("Cree una convocatoria primero en la pestaña de Convocatorias", color = Color(0xFF809080))
        }
    }

    if (showDeleteConfirm && participantToDelete != null) {
        val part = participantToDelete!!
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirm = false
                participantToDelete = null
                participantNameToDelete = ""
            },
            title = { Text("Eliminar Participante") },
            text = {
                Text("¿Está seguro de que desea eliminar a '$participantNameToDelete' de esta convocatoria?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            dao.deleteParticipante(part)
                            SyncManager().deleteParticipanteOnServer(part.idInvitacion, part.emailSenderista)
                            showDeleteConfirm = false
                            participantToDelete = null
                            participantNameToDelete = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252), contentColor = Color.White)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        participantToDelete = null
                        participantNameToDelete = ""
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showExportMessage != null) {
        AlertDialog(
            onDismissRequest = { showExportMessage = null },
            title = { Text("Exportación") },
            text = { Text(showExportMessage!!) },
            confirmButton = {
                TextButton(onClick = { showExportMessage = null }) {
                    Text("OK")
                }
            }
        )
    }

    if (showDocumentDialog && documentToView != null) {
        AlertDialog(
            onDismissRequest = {
                showDocumentDialog = false
                documentToView = null
            },
            title = { Text("Comprobante de Pago") },
            text = {
                val bytes = documentToView?.comprobantePago
                if (bytes != null) {
                    val bitmap = com.gaspar.rutas.admon.ui.ImageLoader.decodeImage(bytes)
                    if (bitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = bitmap,
                            contentDescription = "Comprobante de Pago",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                    } else {
                        val isPdf = bytes.size > 4 && bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte()
                        val typeStr = if (isPdf) "Archivo PDF" else "Documento desconocido"
                        val sizeStr = "${bytes.size / 1024} KB"
                        Column {
                            Text("Documento adjunto almacenado en la base de datos.\nFormato: $typeStr\nTamaño: $sizeStr\n\n(No se pudo mostrar la imagen en pantalla. Puede ser un PDF u otro formato que deba abrirse externamente).")
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = {
                                val ext = if (isPdf) "pdf" else "bin"
                                val fileName = "comprobante_${documentToView?.emailSenderista}_${documentToView?.idInvitacion}.$ext"
                                val path = com.gaspar.rutas.admon.util.saveAndOpenDocument(fileName, bytes)
                                if (path != null) {
                                    showExportMessage = "Documento guardado en:\n$path"
                                } else {
                                    showExportMessage = "Error al guardar el documento."
                                }
                            }) {
                                Text("Guardar y Abrir (Descargas)")
                            }
                        }
                    }
                } else {
                    Text("No hay documento adjunto.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDocumentDialog = false
                    documentToView = null
                }) {
                    Text("Cerrar")
                }
            }
        )
    }
    if (showAddParticipantDialog && selectedConvocation != null) {
        val conv = selectedConvocation
        var nameInput by remember { mutableStateOf("") }
        var emailInput by remember { mutableStateOf("") }
        var phoneInput by remember { mutableStateOf("") }
        var coopInput by remember { mutableStateOf(conv.cooperacionMinima.toString()) }
        var comprobanteBytes by remember { mutableStateOf<ByteArray?>(null) }
        var errorMsg by remember { mutableStateOf("") }
        
        val nameFocusRequester = remember { FocusRequester() }
        val emailFocusRequester = remember { FocusRequester() }
        val phoneFocusRequester = remember { FocusRequester() }
        val coopFocusRequester = remember { FocusRequester() }

        AlertDialog(
            onDismissRequest = { showAddParticipantDialog = false },
            title = { Text("Agregar Asistente") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nombre") },
                        modifier = Modifier.fillMaxWidth().focusRequester(nameFocusRequester)
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth().focusRequester(emailFocusRequester),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { newValue -> 
                            phoneInput = newValue.filter { it.isDigit() }
                        },
                        label = { Text("Teléfono") },
                        modifier = Modifier.fillMaxWidth().focusRequester(phoneFocusRequester),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    OutlinedTextField(
                        value = coopInput,
                        onValueChange = { coopInput = it },
                        label = { Text("Cooperación") },
                        modifier = Modifier.fillMaxWidth().focusRequester(coopFocusRequester),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    com.gaspar.rutas.admon.ui.components.ImagePicker(
                        onImagePicked = { bytes -> comprobanteBytes = bytes }
                    ) { onClick ->
                        Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                            Text(if (comprobanteBytes == null) "Buscar Comprobante" else "Comprobante Seleccionado (${comprobanteBytes!!.size / 1024} KB)")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val emailClean = emailInput.trim().lowercase()
                    if (nameInput.isBlank()) {
                        errorMsg = "Por favor ingrese el nombre"
                        nameFocusRequester.requestFocus()
                        return@Button
                    }
                    if (emailClean.isBlank() || !"^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex().matches(emailClean)) {
                        errorMsg = "El formato de email no es válido"
                        emailFocusRequester.requestFocus()
                        return@Button
                    }
                    if (phoneInput.isBlank()) {
                        errorMsg = "Por favor ingrese el teléfono"
                        phoneFocusRequester.requestFocus()
                        return@Button
                    }
                    val coopVal = coopInput.toDoubleOrNull() ?: 0.0
                    if (coopVal < conv.cooperacionMinima) {
                        errorMsg = "La cooperación no puede ser menor a $${conv.cooperacionMinima}"
                        coopFocusRequester.requestFocus()
                        return@Button
                    }
                    if (coopVal <= 0.0) {
                        errorMsg = "La cooperación debe ser mayor a cero"
                        coopFocusRequester.requestFocus()
                        return@Button
                    }
                    
                    scope.launch {
                        try {
                            val existingSenderista = dao.getSenderistaByEmail(emailClean)
                            // Utilizar el email tal cual existe en la base de datos (por si varían mayúsculas/minúsculas) para no romper el Foreign Key
                            val finalEmail = existingSenderista?.email ?: emailClean
                            
                            if (existingSenderista == null) {
                                val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                                val loginIdAgrupacion = com.gaspar.rutas.admon.sync.SessionManager.getLoggedInGroupId() ?: com.gaspar.rutas.admon.sync.SessionManager.getAppGroupId()
                                val newSenderista = SenderistaEntity(
                                    email = finalEmail,
                                    nombre = nameInput,
                                    telefono = phoneInput,
                                    sexo = "X",
                                    idAgrupacion = loginIdAgrupacion,
                                    fechaNacimiento = currentDate,
                                    aQuienesAvisar = "NA",
                                    aQuienAvisarTelefono1 = "NA",
                                    tieneEnfermedadCronica = "N",
                                    fupdate = 0L // 0L para denotar registro local temporal (sexo 'X') y no alterar el delta sync
                                )
                                dao.insertSenderista(newSenderista)
                            }
                            
                            val newParticipante = ParticipanteInvitacionEntity(
                                idInvitacion = conv.idInvitacion,
                                emailSenderista = finalEmail,
                                tipoRuta = conv.tipoRuta,
                                telefonoSenderista = phoneInput,
                                cooperacion = coopVal,
                                fechaRegistro = com.gaspar.rutas.admon.util.getCurrentDateTimeString(),
                                comprobantePago = comprobanteBytes,
                                fechaComprobante = if (comprobanteBytes != null) com.gaspar.rutas.admon.util.getCurrentDateTimeString() else null,
                                fupdate = 0L // 0L para ser subido a la nube una vez que el senderista se registre formalmente
                            )
                            dao.insertParticipante(newParticipante)
                            
                            val subject = "¡Únete a nuestra App de Senderismo!"
                            val body = "" +
                                "Hola $nameInput,\n\n" +
                                "¡Gracias por tu registro en nuestra actividad!\n" +
                                "Te invitamos a descargar nuestra aplicación móvil para que puedas enterarte de todas nuestras salidas a senderar, próximos eventos y novedades de la agrupación.\n\n" +
                                "👉 Descarga para Android: [Link a Play Store]\n" +
                                "👉 Descarga para iOS: [Link a App Store]\n\n" +
                                "¡Nos vemos en la ruta!"
                            
                            generatedEmailContent = "Para: $finalEmail\nAsunto: $subject\n\n$body"
                            
                            showAddParticipantDialog = false
                        } catch (e: Exception) {
                            errorMsg = "Error FK (Participante): ${e.message}"
                        }
                    }
                }) {
                    Text("Guardar Localmente")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddParticipantDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (generatedEmailContent != null) {
        AlertDialog(
            onDismissRequest = { generatedEmailContent = null },
            title = { Text("Correo Generado (Prueba)") },
            text = { 
                Text(generatedEmailContent!!) 
            },
            confirmButton = {
                Button(onClick = { generatedEmailContent = null }) {
                    Text("Entendido")
                }
            }
        )
    }
}
