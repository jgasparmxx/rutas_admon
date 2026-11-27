package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.gaspar.rutas.admon.data.RutaEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.SenderistaEntity
import com.gaspar.rutas.admon.sync.CryptoUtils
import com.gaspar.rutas.admon.sync.MapUrlHelper
import com.gaspar.rutas.admon.sync.SyncManager
import com.gaspar.rutas.admon.ui.ImageLoader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.launch

data class RoutePoint(
    val latitud: Double,
    val longitud: Double,
    val descripcion: String,
    val fotoPath: String?,
    val tieneConectividad: Boolean = false
)

data class TrailPoint(
    val latitud: Double,
    val longitud: Double,
    val orden: Int
)

data class RouteDetails(
    val points: List<RoutePoint>,
    val trail: List<TrailPoint>
)

fun parseRouteDetails(jsonStr: String): RouteDetails {
    val points = mutableListOf<RoutePoint>()
    val trail = mutableListOf<TrailPoint>()

    try {
        val cleanedJson = jsonStr.replace("\\/", "/")

        val puntosBlock = cleanedJson.substringAfter("\"puntos\"", "").substringBefore("\"traza\"", "")
        val puntoRegex = Regex("""\{[^{}]*\}""")
        puntoRegex.findAll(puntosBlock).forEach { match ->
            val text = match.value
            val lat = text.substringAfter("\"latitud\":", "0.0").substringBefore(",").substringBefore("}").toDoubleOrNull() ?: 0.0
            val lon = text.substringAfter("\"longitud\":", "0.0").substringBefore(",").substringBefore("}").toDoubleOrNull() ?: 0.0
            
            val desc = if (text.contains("\"descripcion\":\"")) {
                text.substringAfter("\"descripcion\":\"", "").substringBefore("\"")
            } else ""
            
            val foto = if (text.contains("\"foto_path\":\"")) {
                text.substringAfter("\"foto_path\":\"", "").substringBefore("\"")
            } else ""

            val tieneConect = if (text.contains("\"tiene_conectividad\":")) {
                val rawVal = text.substringAfter("\"tiene_conectividad\":").substringBefore(",").substringBefore("}").trim()
                rawVal.equals("true", ignoreCase = true) || rawVal.equals("1")
            } else false

            points.add(RoutePoint(lat, lon, desc, foto.takeIf { it.isNotBlank() && it != "null" }, tieneConect))
        }

        val trazaBlock = cleanedJson.substringAfter("\"traza\"", "")
        puntoRegex.findAll(trazaBlock).forEach { match ->
            val text = match.value
            val lat = text.substringAfter("\"latitud\":", "0.0").substringBefore(",").substringBefore("}").toDoubleOrNull() ?: 0.0
            val lon = text.substringAfter("\"longitud\":", "0.0").substringBefore(",").substringBefore("}").toDoubleOrNull() ?: 0.0
            val orden = text.substringAfter("\"orden\":", "0").substringBefore(",").substringBefore("}").toIntOrNull() ?: 0
            trail.add(TrailPoint(lat, lon, orden))
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    return RouteDetails(points, trail.sortedBy { it.orden })
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun RoutesScreen(db: RutasAdmonDatabase) {
    val dao = db.rutasAdmonDao()
    val routes by dao.getAllRutasFlow().collectAsState(initial = emptyList())
    val senderistas by dao.getAllSenderistasFlow().collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        try {
            SyncManager().verifyAndCleanupRoutes(db)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


    val senderistasByPhone = remember(senderistas) {
        senderistas.associateBy { it.telefono }
    }

    val groupState = produceState<com.gaspar.rutas.admon.data.AgrupacionEntity?>(initialValue = null) {
        val groupId = com.gaspar.rutas.admon.sync.SessionManager.getLoggedInGroupId()
        if (groupId != null) {
            value = dao.getAgrupacionById(groupId)
        }
    }
    val groupName = groupState.value?.nombre ?: "Mi Agrupación"

    // Dialog state variables
    var activeRouteForDialog by remember { mutableStateOf<RutaEntity?>(null) }
    var routeForNewInvitation by remember { mutableStateOf<RutaEntity?>(null) }
    var showAddInvitationDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 820.dp
        val horizontalPad = if (isCompact) 10.dp else 16.dp
        val cellFontSize = if (isCompact) 11.sp else 13.sp
        val headerFontSize = if (isCompact) 11.sp else 12.sp

        Column(modifier = Modifier.fillMaxSize().padding(horizontalPad)) {
            // Header Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F140F))
                    .border(1.dp, Color(0xFF2A362A), RoundedCornerShape(8.dp))
                    .padding(horizontal = horizontalPad, vertical = if (isCompact) 8.dp else 12.dp)
            ) {
                Text(
                    text = if (isCompact) {
                        "CATÁLOGO DE RUTAS (${routes.size} rutas) - Doble clic para ver detalles"
                    } else {
                        "CATÁLOGO DE RUTAS (${routes.size} rutas registradas) - Doble clic para ver o clic derecho para opciones"
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 12.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 10.dp else 16.dp))

            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1B221B))
                    .border(1.dp, Color(0xFF2A362A))
                    .padding(horizontal = horizontalPad, vertical = if (isCompact) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NOMBRE", modifier = Modifier.weight(0.20f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isCompact) "DIST." else "DISTANCIA", modifier = Modifier.weight(0.12f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("DESNIVEL", modifier = Modifier.weight(0.14f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isCompact) "DUR." else "DURACIÓN", modifier = Modifier.weight(0.12f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("CONECT.", modifier = Modifier.weight(0.10f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (isCompact) "NIVEL" else "DIFICULTAD", modifier = Modifier.weight(0.12f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("CREADOR", modifier = Modifier.weight(0.20f), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = headerFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // Table Body
            if (routes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, Color(0xFF2A362A))
                        .background(Color(0xFF0F140F)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay rutas registradas en la base de datos.", color = Color.Gray, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, Color(0xFF2A362A))
                ) {
                    itemsIndexed(routes) { index, route ->
                        val creator = senderistasByPhone[route.telefonoCreador]
                        val creatorName = creator?.nombre ?: route.emailCreador ?: route.telefonoCreador
                        
                        val isEven = index % 2 == 0
                        val baseGuia = if (isEven) Color(0xFF1E2F1E) else Color(0xFF172417)
                        val baseSenderista = if (isEven) Color(0xFF1E262F) else Color(0xFF171D24)
                        val backgroundColor = if (creator?.rol == "G") baseGuia else baseSenderista
                        
                        var showContextMenu by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(backgroundColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(route) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                activeRouteForDialog = route
                                            },
                                            onLongPress = {
                                                showContextMenu = true
                                            }
                                        )
                                    }
                                    .onDesktopRightClick {
                                        showContextMenu = true
                                    }
                                    .padding(horizontal = horizontalPad, vertical = if (isCompact) 10.dp else 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                 val distanceKm = route.distanciaGps / 1000.0
                                 val calculatedLevel = when {
                                     distanceKm < 5.0 && route.desnivelPositivo < 150.0 -> "PRINCIPIANTE"
                                     distanceKm < 12.0 && route.desnivelPositivo < 500.0 -> "INTERMEDIO"
                                     distanceKm < 25.0 && route.desnivelPositivo < 1200.0 -> "EXPERTO"
                                     else -> "NIVEL_DIOS"
                                 }
                                 val levelColor = when (calculatedLevel) {
                                     "PRINCIPIANTE" -> Color(0xFF15803D)
                                     "INTERMEDIO" -> Color(0xFFD97706)
                                     "EXPERTO" -> Color(0xFFBE123C)
                                     "NIVEL_DIOS" -> Color(0xFF6D28D9)
                                     else -> Color(0xFF15803D)
                                 }
                                 
                                 val formattedDistance = String.format(java.util.Locale.US, "%.3f", route.distanciaGps / 1000.0)
                                 
                                 Text(route.nombre, modifier = Modifier.weight(0.20f), color = MaterialTheme.colorScheme.onBackground, fontSize = cellFontSize, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 Text("$formattedDistance km", modifier = Modifier.weight(0.12f), color = Color(0xFFB0C0B0), fontSize = cellFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 Text("+${route.desnivelPositivo.toInt()}m / -${route.desnivelNegativo.toInt()}m", modifier = Modifier.weight(0.14f), color = Color(0xFFB0C0B0), fontSize = cellFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 Text(formatDuration(route.duracionSegundos), modifier = Modifier.weight(0.12f), color = Color(0xFFB0C0B0), fontSize = cellFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 
                                 val formattedConectividad = String.format(java.util.Locale.US, "%.0f%%", route.conectividad)
                                 Text(formattedConectividad, modifier = Modifier.weight(0.10f), color = Color(0xFFB0C0B0), fontSize = cellFontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 
                                 Text(calculatedLevel.replace('_', ' '), modifier = Modifier.weight(0.12f), color = levelColor, fontSize = if (isCompact) 10.sp else 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                 Text(creatorName, modifier = Modifier.weight(0.20f), color = Color(0xFF809080), fontSize = if (isCompact) 10.sp else 12.sp, overflow = TextOverflow.Ellipsis, maxLines = 1)
                            }

                        // Menu Contextual
                        DropdownMenu(
                            expanded = showContextMenu,
                            onDismissRequest = { showContextMenu = false },
                            modifier = Modifier
                                .background(Color(0xFFD67D3E)) // Matte orange
                                .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(4.dp)) // Contrasting border
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ver la ruta", color = Color(0xFF001F3F)) }, // Navy blue
                                onClick = {
                                    showContextMenu = false
                                    activeRouteForDialog = route
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Registrar fecha de senderismo", color = Color(0xFF001F3F)) },
                                onClick = {
                                    showContextMenu = false
                                    routeForNewInvitation = route
                                    showAddInvitationDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Agregar a catálogo $groupName", color = Color(0xFF001F3F)) },
                                onClick = {
                                    showContextMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

    // Popup window to view route details, OSM map, and checkpoint photos
    activeRouteForDialog?.let { route ->
        val creatorEmail = remember(route.telefonoCreador, senderistasByPhone, route.emailCreador) {
            senderistasByPhone[route.telefonoCreador]?.email ?: route.emailCreador
        }
        val coroutineScope = rememberCoroutineScope()
        FullScreenRouteDialog(
            route = route,
            creatorEmail = creatorEmail,
            senderistas = senderistas,
            onDismiss = { activeRouteForDialog = null },
            onUpdateRouteCreator = { newSenderista ->
                coroutineScope.launch {
                    dao.updateRutaCreador(route.id, newSenderista.telefono, newSenderista.email)
                    val result = SyncManager().updateRouteCreator(route.id, newSenderista.telefono, newSenderista.email)
                    if (result.isSuccess) {
                        activeRouteForDialog = route.copy(telefonoCreador = newSenderista.telefono, emailCreador = newSenderista.email)
                    } else {
                        println("Error updating route creator in PostgreSQL: ${result.exceptionOrNull()?.message}")
                    }
                }
            }
        )
    }

    // Form Dialog to register new invitation event dates
    if (showAddInvitationDialog && routeForNewInvitation != null) {
        val route = routeForNewInvitation!!
        
        var esPublico by remember { mutableStateOf(true) }
        var departureMillis by remember { mutableStateOf<Long?>(null) }
        var deadlineMillis by remember { mutableStateOf<Long?>(null) }
        var dateErrorMessage by remember { mutableStateOf<String?>(null) }

        // Si cambia la fecha de salida, sugerir una fecha límite un día antes
        LaunchedEffect(departureMillis) {
            val dep = departureMillis
            if (dep != null && deadlineMillis == null) {
                // restamos 24 horas (86400000 ms) a la fecha de salida como default
                deadlineMillis = dep - 86400000L
            }
            if (dep != null && deadlineMillis != null && deadlineMillis!! >= dep) {
                dateErrorMessage = "La fecha límite no puede ser igual o mayor a la fecha de salida"
            } else {
                dateErrorMessage = null
            }
        }
        LaunchedEffect(deadlineMillis) {
            val dep = departureMillis
            if (dep != null && deadlineMillis != null && deadlineMillis!! >= dep) {
                dateErrorMessage = "La fecha límite no puede ser igual o mayor a la fecha de salida"
            } else {
                dateErrorMessage = null
            }
        }

        var phoneInput by remember { mutableStateOf("") }
        var meetingPointInput by remember { mutableStateOf("") }
        var mapsLinkInput by remember { mutableStateOf("") }
        var cooperationInput by remember { mutableStateOf("0") }
        var costoInput by remember { mutableStateOf("0") }
        var comentarioInput by remember { mutableStateOf("") }
        
        var errorMessage by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        
        val clipboardManager = LocalClipboardManager.current
        val uriHandler = LocalUriHandler.current

        var costConcepts by remember { mutableStateOf(emptyList<com.gaspar.rutas.admon.util.CostConcept>()) }
        var showCostBreakdown by remember { mutableStateOf(false) }

        if (showCostBreakdown) {
            com.gaspar.rutas.admon.ui.components.CostBreakdownDialog(
                initialConcepts = costConcepts,
                onDismiss = { showCostBreakdown = false },
                onSave = { updatedList, total ->
                    costConcepts = updatedList
                    costoInput = total.toString()
                    val df = java.text.DecimalFormat("#,##0.00")
                    val conceptText = updatedList.joinToString(", ") { "${it.desc}: $${df.format(it.costo)}" }
                    if (conceptText.isNotBlank()) {
                        val fullText = "$conceptText, total es $${df.format(total)}"
                        val cleanComentario = comentarioInput.lines().filter { !it.trim().startsWith("Desglose:") }.joinToString("\n").trim()
                        if (cleanComentario.isNotBlank()) {
                            comentarioInput = "$cleanComentario\nDesglose: $fullText"
                        } else {
                            comentarioInput = "Desglose: $fullText"
                        }
                    }
                    showCostBreakdown = false
                }
            )
        }

        AlertDialog(
            onDismissRequest = { 
                showAddInvitationDialog = false
                routeForNewInvitation = null
            },
            title = {
                Text(
                    text = "Registrar Fecha de Senderismo\npara: ${route.nombre}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (errorMessage != null) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    // Selector de Invitación Pública / Restringida
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "¿Invitación pública?",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (esPublico) "Pública (Acceso para miembros de otras comunidades)" else "Privada (Restringida sólo a miembros de la comunidad)",
                                fontSize = 11.sp,
                                color = if (esPublico) Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = esPublico,
                            onCheckedChange = { esPublico = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF2E7D32)
                            )
                        )
                    }
                    
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Teléfono de Contacto (Obligatorio)") },
                        placeholder = { Text("Ej: 5512345678") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    // Fechas en el mismo renglón
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            // Custom Graphical Date/Time for Departure
                            com.gaspar.rutas.admon.ui.components.GraphicalDateTimePicker(
                                label = "Fecha/Hora Salida (Obligatorio)",
                                currentDateMillis = departureMillis,
                                onDateSelected = { departureMillis = it }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            // Custom Graphical Date/Time for Deadline
                            com.gaspar.rutas.admon.ui.components.GraphicalDateTimePicker(
                                label = "Fecha Límite (Obligatorio)",
                                currentDateMillis = deadlineMillis,
                                onDateSelected = { deadlineMillis = it },
                                errorMessage = dateErrorMessage
                            )
                        }
                    }

                    // Comentario debajo de las fechas
                    OutlinedTextField(
                        value = comentarioInput,
                        onValueChange = { comentarioInput = it },
                        label = { Text("Comentario (Opcional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    // Fila para Botón Conceptos, Costo, Calculadora y Cooperación
                    var showCalculator by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showCostBreakdown = true },
                            modifier = Modifier.weight(0.8f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Text("+ Cptos", fontSize = 12.sp)
                        }

                        OutlinedTextField(
                            value = costoInput,
                            onValueChange = { 
                                if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    costoInput = it 
                                }
                            },
                            label = { Text("Costo", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                        )

                        IconButton(
                            onClick = { showCalculator = !showCalculator },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Text("÷", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        OutlinedTextField(
                            value = cooperationInput,
                            onValueChange = { 
                                if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    cooperationInput = it 
                                }
                            },
                            label = { Text("Coop.", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                        )
                    }

                    if (showCalculator) {
                        var personasInput by remember { mutableStateOf("1") }
                        val focusRequester = remember { FocusRequester() }
                        LaunchedEffect(Unit) {
                            try { focusRequester.requestFocus() } catch (e: Exception) {}
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFD47035), RoundedCornerShape(8.dp)).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Entre:", fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = personasInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.all { char -> char.isDigit() }) {
                                        personasInput = it 
                                    }
                                },
                                modifier = Modifier.width(60.dp).height(50.dp).background(Color.White, RoundedCornerShape(4.dp)).focusRequester(focusRequester),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            Text("pers. =", fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            val costoDouble = costoInput.toDoubleOrNull() ?: 0.0
                            val personasInt = personasInput.toIntOrNull() ?: 1
                            val result = if (personasInt > 0) costoDouble / personasInt else 0.0
                            val roundedResult = String.format(java.util.Locale.US, "%.2f", result)
                            
                            Text("$$roundedResult", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Yellow)
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = { 
                                    cooperationInput = roundedResult
                                    showCalculator = false 
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.Yellow),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Usar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = meetingPointInput,
                            onValueChange = { meetingPointInput = it },
                            label = { Text("Punto de Reunión (Obligatorio)") },
                            placeholder = { Text("Ej: Oxxo del centro, Monterrey") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (meetingPointInput.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val query = meetingPointInput.trim()
                                            // Copy to clipboard
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(query))
                                            // Open Google Maps
                                            val url = "https://www.google.com/maps/search/?api=1&query=${query.replace(" ", "+")}"
                                            uriHandler.openUri(url)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Copiar y buscar en Google Maps",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "💡 Clic al icono de lupa para buscar esta dirección en Google Maps y copiarla al portapapeles.",
                            fontSize = 11.sp,
                            color = Color(0xFF809080)
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = mapsLinkInput,
                            onValueChange = { mapsLinkInput = it },
                            label = { Text("Enlace de Google Maps (Obligatorio)") },
                            placeholder = { Text("Pegue el enlace aquí...") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val clipText = clipboardManager.getText()?.text
                                        if (!clipText.isNullOrBlank()) {
                                            val lines = clipText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                            var extractedName = ""
                                            var extractedLink = ""
                                            for (line in lines) {
                                                if (line.startsWith("http")) {
                                                    extractedLink = line
                                                } else if (extractedName.isBlank() && !line.startsWith("http")) {
                                                    extractedName = line
                                                }
                                            }
                                            if (extractedName.isBlank() && extractedLink.isNotBlank() && extractedLink.contains("/place/")) {
                                                val afterPlace = extractedLink.substringAfter("/place/")
                                                val rawName = afterPlace.substringBefore("/").substringBefore("@")
                                                try {
                                                    extractedName = java.net.URLDecoder.decode(rawName, "UTF-8")
                                                } catch (e: Exception) {
                                                    extractedName = rawName.replace("+", " ").replace("%20", " ")
                                                }
                                            }
                                            
                                            if (extractedLink.isNotBlank()) {
                                                mapsLinkInput = extractedLink
                                            } else {
                                                mapsLinkInput = clipText // Fallback
                                            }
                                            
                                            if (extractedName.isNotBlank() && extractedName.length < 50) {
                                                meetingPointInput = extractedName
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Pegar desde portapapeles",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "💡 Después de buscar en Maps, copie el lugar (Botón Compartir). Al pulsar este botón se llenará el nombre y el link.",
                            fontSize = 11.sp,
                            color = Color(0xFF809080)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val phoneStr = phoneInput.trim()
                        val meetingStr = meetingPointInput.trim()
                        val mapsLinkStr = mapsLinkInput.trim()
                        val coopStr = cooperationInput.trim()
                        
                        if (phoneStr.isBlank() || meetingStr.isBlank() || mapsLinkStr.isBlank() || coopStr.isBlank()) {
                            errorMessage = "Todos los campos son obligatorios."
                            return@Button
                        }
                        
                        val cooperationVal = coopStr.toDoubleOrNull()
                        if (cooperationVal == null || cooperationVal < 0.0) {
                            errorMessage = "La cooperación mínima debe ser un número válido."
                            return@Button
                        }

                        if (departureMillis == null) {
                            errorMessage = "Debe seleccionar la fecha y hora de salida."
                            return@Button
                        }
                        if (deadlineMillis == null) {
                            errorMessage = "Debe seleccionar la fecha límite."
                            return@Button
                        }
                        if (deadlineMillis!! >= departureMillis!!) {
                            errorMessage = "La fecha límite no puede ser mayor o igual a la salida."
                            return@Button
                        }

                        val depTime = departureMillis.toString()
                        val deadTime = deadlineMillis.toString()
                        
                        scope.launch {
                            try {
                                val distanceKm = route.distanciaGps / 1000.0
                                val elevation = route.desnivelPositivo
                                val calculatedLevel = when {
                                    distanceKm < 5.0 && elevation < 150.0 -> "PRINCIPIANTE"
                                    distanceKm < 12.0 && elevation < 500.0 -> "INTERMEDIO"
                                    distanceKm < 25.0 && elevation < 1200.0 -> "EXPERTO"
                                    else -> "NIVEL_DIOS"
                                }
                                val equipmentInstructions = dao.getEquipoRequeridoPorNivel(calculatedLevel) ?: ""

                                val coords = MapUrlHelper.extractCoordinatesFromUrl(mapsLinkStr)
                                val newConv = com.gaspar.rutas.admon.data.InvitacionRutaEntity(
                                    idRuta = route.id,
                                    telefono = phoneStr,
                                    fechaHoraSalida = depTime,
                                    puntoReunion = meetingStr,
                                    linkGoogleMaps = mapsLinkStr,
                                    cooperacionMinima = cooperationVal,
                                    fechaLimiteRegistro = deadTime,
                                    fechaCreacion = System.currentTimeMillis().toString(),
                                    nivel = calculatedLevel,
                                    instrucciones = equipmentInstructions,
                                    latitud = coords?.first,
                                    longitud = coords?.second,
                                    nombreAgrupacion = groupName,
                                    costo = costoInput.toDoubleOrNull() ?: 0.0,
                                    comentario = comentarioInput.ifBlank { null },
                                    desgloseCostos = com.gaspar.rutas.admon.util.CostBreakdownHelper.buildJson(costConcepts).ifBlank { null },
                                    esPublico = esPublico
                                )
                                dao.insertInvitacion(newConv)
                                
                                if (route.publico != esPublico) {
                                    val updatedRoute = route.copy(publico = esPublico, fupdate = System.currentTimeMillis())
                                    dao.insertRuta(updatedRoute)
                                }
                                
                                // Lanzar sincronización en background de inmediato
                                kotlinx.coroutines.GlobalScope.launch {
                                    try {
                                        com.gaspar.rutas.admon.sync.SyncManager().syncAll(db) {}
                                    } catch(e: Exception) {
                                        println("Error en auto-sincronización: ${e.message}")
                                    }
                                }
                                
                                showAddInvitationDialog = false
                                routeForNewInvitation = null
                            } catch (e: Exception) {
                                errorMessage = "Error al guardar: ${e.message}"
                            }
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddInvitationDialog = false
                    routeForNewInvitation = null
                }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun DateTimeSelector(
    label: String,
    yearState: MutableState<String>,
    monthState: MutableState<String>,
    dayState: MutableState<String>,
    hourState: MutableState<String>,
    minuteState: MutableState<String>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Day selector
            Box(modifier = Modifier.weight(1f)) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A362A))
                ) {
                    Text("Día: ${dayState.value}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    (1..31).forEach { day ->
                        val dayStr = day.toString().padStart(2, '0')
                        DropdownMenuItem(
                            text = { Text(dayStr) },
                            onClick = {
                                dayState.value = dayStr
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Month selector
            Box(modifier = Modifier.weight(1.2f)) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A362A))
                ) {
                    val monthName = when (monthState.value) {
                        "01" -> "Ene"
                        "02" -> "Feb"
                        "03" -> "Mar"
                        "04" -> "Abr"
                        "05" -> "May"
                        "06" -> "Jun"
                        "07" -> "Jul"
                        "08" -> "Ago"
                        "09" -> "Sep"
                        "10" -> "Oct"
                        "11" -> "Nov"
                        "12" -> "Dic"
                        else -> monthState.value
                    }
                    Text("Mes: $monthName", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    (1..12).forEach { month ->
                        val monthStr = month.toString().padStart(2, '0')
                        val monthName = when (monthStr) {
                            "01" -> "Enero"
                            "02" -> "Febrero"
                            "03" -> "Marzo"
                            "04" -> "Abril"
                            "05" -> "Mayo"
                            "06" -> "Junio"
                            "07" -> "Julio"
                            "08" -> "Agosto"
                            "09" -> "Septiembre"
                            "10" -> "Octubre"
                            "11" -> "Noviembre"
                            "12" -> "Diciembre"
                            else -> monthStr
                        }
                        DropdownMenuItem(
                            text = { Text(monthName) },
                            onClick = {
                                monthState.value = monthStr
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Year selector
            Box(modifier = Modifier.weight(1.1f)) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A362A))
                ) {
                    Text("Año: ${yearState.value}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("2026", "2027", "2028", "2029", "2030").forEach { year ->
                        DropdownMenuItem(
                            text = { Text(year) },
                            onClick = {
                                yearState.value = year
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Hour selector
            Box(modifier = Modifier.weight(0.9f)) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A362A))
                ) {
                    Text("${hourState.value}h", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    (0..23).forEach { hour ->
                        val hourStr = hour.toString().padStart(2, '0')
                        DropdownMenuItem(
                            text = { Text("$hourStr:00") },
                            onClick = {
                                hourState.value = hourStr
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Minute selector
            Box(modifier = Modifier.weight(0.9f)) {
                var expanded by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFF2A362A))
                ) {
                    Text("${minuteState.value}m", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55").forEach { min ->
                        DropdownMenuItem(
                            text = { Text(min) },
                            onClick = {
                                minuteState.value = min
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRowItem(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = label.uppercase(), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

fun formatDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        "${hrs}h ${mins}m ${secs}s"
    } else {
        "${mins}m ${secs}s"
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun RouteCanvasMap(
    trail: List<TrailPoint>,
    points: List<RoutePoint>,
    modifier: Modifier = Modifier,
    onPointClick: ((RoutePoint) -> Unit)? = null
) {
    if (trail.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No hay traza disponible para graficar", color = Color.Gray, fontSize = 14.sp)
        }
        return
    }

    val minLat = remember(trail) { trail.minOf { it.latitud } }
    val maxLat = remember(trail) { trail.maxOf { it.latitud } }
    val minLon = remember(trail) { trail.minOf { it.longitud } }
    val maxLon = remember(trail) { trail.maxOf { it.longitud } }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF070B07))
            .border(1.dp, Color(0xFF1E281E), RoundedCornerShape(12.dp))
    ) {
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight

        if (widthPx <= 0 || heightPx <= 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@BoxWithConstraints
        }

        val zoom = remember(minLat, maxLat, minLon, maxLon, widthPx, heightPx) {
            var calculatedZoom = 15
            val padding = 20 // Reducido de 40 a 20 para que el recorrido ocupe más pantalla
            val targetW = widthPx - padding * 2
            val targetH = heightPx - padding * 2
            
            for (z in 19 downTo 1) { // Limitar zoom máximo a 19 para permitir nombres de calles
                val minX_px = (minLon + 180.0) / 360.0 * (1 shl z) * 256.0
                val maxX_px = (maxLon + 180.0) / 360.0 * (1 shl z) * 256.0
                
                val latRadMax = maxLat * PI / 180.0
                val sinLatMax = sin(latRadMax).coerceIn(-0.9999, 0.9999)
                val minY_px = (0.5 - ln((1.0 + sinLatMax) / (1.0 - sinLatMax)) / (4.0 * PI)) * (1 shl z) * 256.0
                
                val latRadMin = minLat * PI / 180.0
                val sinLatMin = sin(latRadMin).coerceIn(-0.9999, 0.9999)
                val maxY_px = (0.5 - ln((1.0 + sinLatMin) / (1.0 - sinLatMin)) / (4.0 * PI)) * (1 shl z) * 256.0
                
                val w_px = maxX_px - minX_px
                val h_px = maxY_px - minY_px
                
                if (w_px <= targetW && h_px <= targetH) {
                    calculatedZoom = z
                    break
                }
            }
            calculatedZoom
        }

        var currentZoom by remember(trail, zoom) { mutableStateOf(zoom) }
        var panOffset by remember(trail) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

        println("DEBUG: RouteCanvasMap recomposing. zoom=$zoom, currentZoom=$currentZoom, widthPx=$widthPx, heightPx=$heightPx")

        val centerLat = remember(minLat, maxLat) { (minLat + maxLat) / 2.0 }
        val centerLon = remember(minLon, maxLon) { (minLon + maxLon) / 2.0 }

        val centerPx = remember(centerLon, currentZoom) {
            (centerLon + 180.0) / 360.0 * (1 shl currentZoom) * 256.0
        }
        val centerPy = remember(centerLat, currentZoom) {
            val latRad = centerLat * PI / 180.0
            val sinLat = sin(latRad).coerceIn(-0.9999, 0.9999)
            (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * (1 shl currentZoom) * 256.0
        }

        val mapCenterPx = centerPx - panOffset.x
        val mapCenterPy = centerPy - panOffset.y

        // Calcular rango de baldosas que cubren todo el panel visible
        val minTileX = remember(mapCenterPx, widthPx, currentZoom) {
            floor((mapCenterPx - widthPx / 2.0) / 256.0).toInt()
        }
        val maxTileX = remember(mapCenterPx, widthPx, currentZoom) {
            floor((mapCenterPx + widthPx / 2.0) / 256.0).toInt()
        }
        val minTileY = remember(mapCenterPy, heightPx, currentZoom) {
            floor((mapCenterPy - heightPx / 2.0) / 256.0).toInt()
        }
        val maxTileY = remember(mapCenterPy, heightPx, currentZoom) {
            floor((mapCenterPy + heightPx / 2.0) / 256.0).toInt()
        }

        val tiles = remember {
            mutableStateMapOf<String, ImageBitmap>()
        }

        LaunchedEffect(currentZoom, minTileX, maxTileX, minTileY, maxTileY) {
            val fetchZoom = currentZoom.coerceAtMost(19)
            val factor = if (currentZoom > 19) (1 shl (currentZoom - 19)) else 1
            val minX19 = minTileX / factor
            val maxX19 = maxTileX / factor
            val minY19 = minTileY / factor
            val maxY19 = maxTileY / factor

            for (x in minX19..maxX19) {
                for (y in minY19..maxY19) {
                    val key = "$fetchZoom/$x/$y"
                    if (!tiles.containsKey(key)) {
                        launch {
                            val tileUrl = "https://tile.openstreetmap.org/$fetchZoom/$x/$y.png"
                            val bmp = ImageLoader.loadImage(tileUrl)
                            if (bmp != null) {
                                tiles[key] = bmp
                            }
                        }
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onDesktopScroll { delta ->
                    if (delta < 0f) {
                        if (currentZoom < 21) {
                            currentZoom++
                            panOffset = androidx.compose.ui.geometry.Offset.Zero
                        }
                    } else if (delta > 0f) {
                        if (currentZoom > 1) {
                            currentZoom--
                            panOffset = androidx.compose.ui.geometry.Offset.Zero
                        }
                    }
                }
                .pointerInput(trail, points, currentZoom, mapCenterPx, mapCenterPy) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            if (currentZoom < 21) {
                                currentZoom++
                                panOffset = androidx.compose.ui.geometry.Offset.Zero
                            }
                        },
                        onTap = { tapOffset ->
                            val canvasWidth = widthPx
                            val canvasHeight = heightPx

                            fun getCoords(lat: Double, lon: Double): androidx.compose.ui.geometry.Offset {
                                val px = (lon + 180.0) / 360.0 * (1 shl currentZoom) * 256.0
                                val latRad = lat * PI / 180.0
                                val sinLat = sin(latRad).coerceIn(-0.9999, 0.9999)
                                val py = (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * (1 shl currentZoom) * 256.0

                                val cx = canvasWidth / 2.0 + (px - mapCenterPx)
                                val cy = canvasHeight / 2.0 + (py - mapCenterPy)
                                return androidx.compose.ui.geometry.Offset(cx.toFloat(), cy.toFloat())
                            }

                            // Buscar si el tap se encuentra cerca de algún punto
                            val clickedPoint = points.find { pt ->
                                val ptOffset = getCoords(pt.latitud, pt.longitud)
                                val distance = (ptOffset - tapOffset).getDistance()
                                val tapArea = if (pt.fotoPath != null) 36f else 24f
                                distance <= tapArea
                            }

                            if (clickedPoint != null) {
                                onPointClick?.invoke(clickedPoint)
                            }
                        }
                    )
                }
                .pointerInput(trail) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panOffset = androidx.compose.ui.geometry.Offset(
                            panOffset.x + dragAmount.x,
                            panOffset.y + dragAmount.y
                        )
                    }
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            fun getCanvasCoords(lat: Double, lon: Double): androidx.compose.ui.geometry.Offset {
                val px = (lon + 180.0) / 360.0 * (1 shl currentZoom) * 256.0
                val latRad = lat * PI / 180.0
                val sinLat = sin(latRad).coerceIn(-0.9999, 0.9999)
                val py = (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * (1 shl currentZoom) * 256.0

                val cx = canvasWidth / 2.0 + (px - mapCenterPx)
                val cy = canvasHeight / 2.0 + (py - mapCenterPy)
                return androidx.compose.ui.geometry.Offset(cx.toFloat(), cy.toFloat())
            }

            // 1. Dibujar baldosas (tiles) para llenar todo el canvas
            val fetchZoom = currentZoom.coerceAtMost(19)
            val factor = if (currentZoom > 19) (1 shl (currentZoom - 19)) else 1

            for (x in minTileX..maxTileX) {
                for (y in minTileY..maxTileY) {
                    val x19 = x / factor
                    val y19 = y / factor
                    val key = "$fetchZoom/$x19/$y19"
                    val tileBmp = tiles[key]
                    val tileLeft = (canvasWidth / 2.0 + (x * 256.0 - mapCenterPx)).toFloat()
                    val tileTop = (canvasHeight / 2.0 + (y * 256.0 - mapCenterPy)).toFloat()
                    val tileSize = 256f

                    if (tileBmp != null) {
                        val srcSize = 256 / factor
                        val srcX = (x % factor) * srcSize
                        val srcY = (y % factor) * srcSize

                        drawImage(
                            image = tileBmp,
                            srcOffset = androidx.compose.ui.unit.IntOffset(srcX, srcY),
                            srcSize = androidx.compose.ui.unit.IntSize(srcSize, srcSize),
                            dstOffset = androidx.compose.ui.unit.IntOffset(tileLeft.toInt(), tileTop.toInt()),
                            dstSize = androidx.compose.ui.unit.IntSize(tileSize.toInt(), tileSize.toInt())
                        )
                    } else {
                        drawRect(
                            color = Color(0xFF1E281E),
                            topLeft = androidx.compose.ui.geometry.Offset(tileLeft, tileTop),
                            size = androidx.compose.ui.geometry.Size(tileSize, tileSize),
                            style = Stroke(width = 1f)
                        )
                    }
                }
            }

            // 2. Dibujar la trayectoria de la ruta
            if (trail.isNotEmpty()) {
                val path = androidx.compose.ui.graphics.Path()
                trail.forEachIndexed { index, pt ->
                    val offset = getCanvasCoords(pt.latitud, pt.longitud)
                    if (index == 0) {
                        path.moveTo(offset.x, offset.y)
                    } else {
                        path.lineTo(offset.x, offset.y)
                    }
                }

                drawPath(
                    path = path,
                    color = Color(0xFF00C853),
                    style = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // 3. Dibujar Puntos de Interés / Control
            points.forEach { pt ->
                val offset = getCanvasCoords(pt.latitud, pt.longitud)
                val hasPhoto = pt.fotoPath != null
                val color = if (hasPhoto) Color(0xFFD32F2F) else Color(0xFFFFA000)
                val radius = if (hasPhoto) 14f else 8f
                val strokeWidth = if (hasPhoto) 3f else 2f

                drawCircle(
                    color = color,
                    radius = radius,
                    center = offset
                )
                drawCircle(
                    color = Color.White,
                    radius = radius,
                    center = offset,
                    style = Stroke(width = strokeWidth)
                )

                // Si tiene foto, dibujamos un punto blanco en el centro para distinguirlo aún más
                if (hasPhoto) {
                    drawCircle(
                        color = Color.White,
                        radius = 4f,
                        center = offset
                    )
                }
            }

            // 4. Dibujar Punto de Salida
            if (trail.isNotEmpty()) {
                val startOffset = getCanvasCoords(trail.first().latitud, trail.first().longitud)
                drawCircle(
                    color = Color(0xFF2979FF),
                    radius = 11f,
                    center = startOffset
                )
                drawCircle(
                    color = Color.White,
                    radius = 11f,
                    center = startOffset,
                    style = Stroke(width = 2f)
                )
            }

            // 5. Dibujar Punto de Fin
            if (trail.size > 1) {
                val endOffset = getCanvasCoords(trail.last().latitud, trail.last().longitud)
                drawCircle(
                    color = Color(0xFFFF5252),
                    radius = 11f,
                    center = endOffset
                )
                drawCircle(
                    color = Color.White,
                    radius = 11f,
                    center = endOffset,
                    style = Stroke(width = 2f)
                )
            }
        }

        // 6. Controles flotantes de zoom (+ y -) con etiqueta z$currentZoom
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .background(Color(0xFF141A14).copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFF2A362A), RoundedCornerShape(8.dp))
                .padding(4.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "z$currentZoom",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color(0xFF1A221A), RoundedCornerShape(4.dp))
                        .clickable {
                            println("DEBUG: Click + button! currentZoom=$currentZoom")
                            if (currentZoom < 21) {
                                currentZoom++
                                panOffset = androidx.compose.ui.geometry.Offset.Zero
                                println("DEBUG: Zoom + updated currentZoom to $currentZoom")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color(0xFF1A221A), RoundedCornerShape(4.dp))
                        .clickable {
                            println("DEBUG: Click - button! currentZoom=$currentZoom")
                            if (currentZoom > 1) {
                                currentZoom--
                                panOffset = androidx.compose.ui.geometry.Offset.Zero
                                println("DEBUG: Zoom - updated currentZoom to $currentZoom")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("-", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NetworkImage(url: String, modifier: Modifier = Modifier) {
    var imageState by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    var isLoading by remember(url) { mutableStateOf(true) }

    LaunchedEffect(url) {
        isLoading = true
        imageState = ImageLoader.loadImage(url)
        isLoading = false
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isLoading) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        } else {
            val img = imageState
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = "Error",
                    tint = Color.Gray,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}
