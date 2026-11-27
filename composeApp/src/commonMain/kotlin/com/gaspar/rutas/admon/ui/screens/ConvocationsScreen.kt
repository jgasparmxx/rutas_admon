package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.gaspar.rutas.admon.data.InvitacionRutaEntity
import com.gaspar.rutas.admon.data.RutaEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.EventoEntity
import com.gaspar.rutas.admon.data.toConvocatoriaConRuta
import com.gaspar.rutas.admon.sync.MapUrlHelper
import com.gaspar.rutas.admon.sync.SyncManager
import rutas_admon.composeapp.generated.resources.Res
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvocationsScreen(db: RutasAdmonDatabase) {
    val scope = rememberCoroutineScope()
    val dao = db.rutasAdmonDao()
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    val invitaciones by dao.getInvitacionesConRutaFlow().collectAsState(initial = emptyList())
    val eventos by dao.getEventosConRutaFlow().collectAsState(initial = emptyList())
    
    val convocationsWithRoute = remember(invitaciones, eventos) {
        val eventosConvertidos = eventos.map { it.toConvocatoriaConRuta() }
        (invitaciones + eventosConvertidos).sortedByDescending { it.invitacion.fechaHoraSalida }
    }
    
    var filterType by remember { mutableStateOf("ALL") }

    val activeConvocations = remember(convocationsWithRoute, filterType) {
        val all = convocationsWithRoute.map { it.invitacion }
        when (filterType) {
            "EVENTS" -> all.filter { it.tipoRuta == "E" }
            "ROUTES" -> all.filter { it.tipoRuta != "E" }
            else -> all
        }
    }
    
    val routesMap = remember(convocationsWithRoute) {
        convocationsWithRoute.associate { it.invitacion.idInvitacion to it.ruta }
    }

    var selectedConvocation by remember { mutableStateOf<InvitacionRutaEntity?>(null) }
    var selectedTabIndex by remember { mutableStateOf(0) }

    val displayDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun formatTimeMillis(str: String): String {
        return try {
            displayDateFormat.format(Date(str.toLong()))
        } catch (e: Exception) {
            str
        }
    }

    if (selectedConvocation != null) {
        val updatedMatch = activeConvocations.find { it.idInvitacion == selectedConvocation!!.idInvitacion }
        if (updatedMatch != null) {
            selectedConvocation = updatedMatch
        } else {
            selectedConvocation = activeConvocations.firstOrNull()
        }
    } else if (activeConvocations.isNotEmpty()) {
        selectedConvocation = activeConvocations.first()
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var convocationToEdit by remember { mutableStateOf<InvitacionRutaEntity?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var eventToEdit by remember { mutableStateOf<InvitacionRutaEntity?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showFlyerThemeDialog by remember { mutableStateOf(false) }
    var flyerMsg by remember { mutableStateOf("") }
    var flyerBgTransparency by remember { mutableStateOf(95f) }
    var convocationToShare by remember { mutableStateOf<InvitacionRutaEntity?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var convocationToDelete by remember { mutableStateOf<InvitacionRutaEntity?>(null) }

    var isPublishing by remember { mutableStateOf(false) }
    var publishSuccess by remember { mutableStateOf<Boolean?>(null) }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val (realizadasCount, pendientesCount) = remember(activeConvocations, startOfToday) {
        val patterns = listOf(
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy"
        )
        var realizadas = 0
        var pendientes = 0
        for (conv in activeConvocations) {
            val rawTime = conv.fechaHoraSalida.toLongOrNull()
            val millis = if (rawTime != null) {
                rawTime
            } else {
                var parsed: Long? = null
                for (pattern in patterns) {
                    try {
                        val sdf = SimpleDateFormat(pattern, Locale.getDefault())
                        val d = sdf.parse(conv.fechaHoraSalida)
                        if (d != null) {
                            parsed = d.time
                            break
                        }
                    } catch (_: Exception) {}
                }
                parsed
            }

            if (millis != null) {
                if (millis < startOfToday) {
                    realizadas++
                } else {
                    pendientes++
                }
            } else {
                pendientes++
            }
        }
        Pair(realizadas, pendientes)
    }

    LaunchedEffect(selectedConvocation) {
        isPublishing = false
        publishSuccess = null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 820.dp
        val isVeryCompact = maxWidth < 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (isCompact) 8.dp else 16.dp, vertical = if (isCompact) 6.dp else 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Invitaciones pendientes $pendientesCount, realizadas $realizadasCount",
                        fontSize = if (isCompact) 16.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isVeryCompact) {
                        Text(
                            text = if (isCompact) "Eventos y puntos de reuniÃ³n" else "Listado de eventos y puntos de reuniÃ³n para las rutas",
                            fontSize = if (isCompact) 11.sp else 14.sp,
                            color = Color(0xFF90A490)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { 
                        eventToEdit = null
                        showEventDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1976D2), // Blue
                        contentColor = Color(0xFFFF9800)  // Orange
                    ),
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                ) {
                    Text(
                        text = "Agregar Salida",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isCompact) 14.sp else 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 10.dp else 20.dp))

            // Filters
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (isCompact) 8.dp else 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterType == "ALL",
                    onClick = { filterType = "ALL" },
                    label = { Text("Todos") }
                )
                FilterChip(
                    selected = filterType == "ROUTES",
                    onClick = { filterType = "ROUTES" },
                    label = { Text("Rutas") }
                )
                FilterChip(
                    selected = filterType == "EVENTS",
                    onClick = { filterType = "EVENTS" },
                    label = { Text("Eventos") }
                )
            }

            // Split panel
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                // Left list
                LazyColumn(
                    modifier = Modifier
                        .weight(if (isCompact) 0.40f else 0.45f)
                        .fillMaxHeight()
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                items(
                    items = activeConvocations,
                    key = { it.idInvitacion }
                ) { conv ->
                    val isSelected = selectedConvocation?.idInvitacion == conv.idInvitacion
                    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF2A362A)
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { selectedConvocation = conv }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF809080),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val prefix = if (conv.tipoRuta == "E") "Evento" else "Ruta"
                                        Text(
                                            text = "$prefix: ${conv.idRuta}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        if (conv.nivel.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            val badgeColor = when (conv.nivel) {
                                                 "PRINCIPIANTE" -> Color(0xFF15803D)
                                                 "INTERMEDIO" -> Color(0xFFD97706)
                                                 "EXPERTO" -> Color(0xFFBE123C)
                                                 "NIVEL_DIOS" -> Color(0xFF6D28D9)
                                                 else -> Color(0xFF15803D)
                                             }
                                             Box(
                                                 modifier = Modifier
                                                     .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                     .border(1.dp, badgeColor, RoundedCornerShape(4.dp))
                                                     .padding(horizontal = 6.dp, vertical = 2.dp)
                                             ) {
                                                 Text(
                                                     text = conv.nivel.replace('_', ' '),
                                                     color = badgeColor,
                                                     fontSize = 9.sp,
                                                     fontWeight = FontWeight.Bold
                                                 )
                                             }
                                        }
                                    }
                                    Text(
                                        text = "Salida: ${formatTimeMillis(conv.fechaHoraSalida)}",
                                        fontSize = 12.sp,
                                        color = Color(0xFF809080)
                                    )
                                    if (conv.instrucciones.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = conv.instrucciones.lines().firstOrNull() ?: "",
                                            fontSize = 11.sp,
                                            color = Color(0xFFB0C0B0),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            
                            IconButton(
                                onClick = {
                                    if (conv.tipoRuta == "E") {
                                        eventToEdit = conv
                                        showEventDialog = true
                                    } else {
                                        convocationToEdit = conv
                                        showEditDialog = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar convocatoria",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Separator
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(Color(0xFF2A362A))
            )

            // Right detail
            Column(
                modifier = Modifier
                    .weight(if (isCompact) 0.60f else 0.55f)
                    .fillMaxHeight()
                    .padding(start = if (isCompact) 12.dp else 24.dp)
            ) {                selectedConvocation?.let { conv ->
                    val route = routesMap[conv.idInvitacion]

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCompact) "Detalle #${conv.idInvitacion}" else "Detalle de Convocatoria #${conv.idInvitacion}",
                            fontSize = if (isCompact) 15.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                                // El botÃ³n "Publicar" ha sido removido, la sincronizaciÃ³n es automÃ¡tica
                            IconButton(
                                onClick = {
                                    convocationToShare = conv
                                    showShareDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Compartir convocatoria",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    convocationToDelete = conv
                                    showDeleteConfirm = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Eliminar convocatoria",
                                    tint = Color(0xFFFF5252)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    TabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = { Text(if (isCompact) "Detalle" else "Detalle de la Convocatoria", fontWeight = FontWeight.Bold, fontSize = if (isCompact) 12.sp else 14.sp) }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = { Text("Participantes", fontWeight = FontWeight.Bold, fontSize = if (isCompact) 12.sp else 14.sp) }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedTabIndex == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                // Compute level dynamically if empty
                                if (conv.tipoRuta == "E") {
                                    Text(
                                        text = "DATOS DEL EVENTO",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    DetailItem(label = "Nombre del Evento", value = conv.idRuta)
                                    
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            DetailItem(label = "Fecha/Hora Salida", value = formatTimeMillis(conv.fechaHoraSalida))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            DetailItem(label = "Fecha LÃ­mite", value = conv.fechaLimiteRegistro?.let { formatTimeMillis(it) } ?: "N/A")
                                        }
                                    }
                                    
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                    
                                    if (conv.instrucciones.isNotBlank()) {
                                        Text("Detalles del evento", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val detailsText = com.gaspar.rutas.admon.util.parseWhatsAppMarkdownToAnnotatedString(com.gaspar.rutas.admon.util.htmlToWhatsAppMarkdown(conv.instrucciones))
                                        Text(
                                            text = detailsText,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                    
                                    DetailItem(label = "AgrupaciÃ³n que Invita", value = conv.nombreAgrupacion.ifBlank { "No especificada" })
                                    LinkableDetailItem(label = "Punto de ReuniÃ³n", value = conv.puntoReunion, url = conv.linkGoogleMaps)
                                    
                                    if (!conv.comentario.isNullOrBlank()) {
                                        DetailItem(label = "Costos del evento (Comentario)", value = conv.comentario)
                                    }
                                    if (conv.costo > 0.0) {
                                        DetailItem(label = "Costo Total", value = "$${conv.costo} MXN")
                                    }
                                    if (conv.cooperacionMinima > 0.0) {
                                        DetailItem(label = "CooperaciÃ³n MÃ­nima", value = "$${conv.cooperacionMinima} MXN")
                                    }
                                    
                                    DetailItem(label = "TelÃ³fono de Coordinador", value = conv.telefono)
                                } else {
                                val calculatedLevelState = produceState(initialValue = conv.nivel, key1 = conv, key2 = route) {
                                    value = conv.nivel
                                    if (value.isBlank() && route != null) {
                                        val distanceKm = route.distanciaGps / 1000.0
                                        val elevation = route.desnivelPositivo
                                        value = when {
                                            distanceKm < 5.0 && elevation < 150.0 -> "PRINCIPIANTE"
                                            distanceKm < 12.0 && elevation < 500.0 -> "INTERMEDIO"
                                            distanceKm < 25.0 && elevation < 1200.0 -> "EXPERTO"
                                            else -> "NIVEL_DIOS"
                                        }
                                    }
                                }
                                val displayLevel = calculatedLevelState.value

                                // Row for Level, Signal Coverage, Departure Date, and Registration Deadline
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "NIVEL",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val badgeColor = when (displayLevel) {
                                            "PRINCIPIANTE" -> Color(0xFF15803D)
                                            "INTERMEDIO" -> Color(0xFFD97706)
                                            "EXPERTO" -> Color(0xFFBE123C)
                                            "NIVEL_DIOS" -> Color(0xFF6D28D9)
                                            else -> Color(0xFF15803D)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                .border(1.dp, badgeColor, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = displayLevel.ifBlank { "No definido" }.replace('_', ' '),
                                                color = badgeColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1.1f)) {
                                        Text(
                                            text = "COBERTURA",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val connPct = route?.conectividad ?: 0.0
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.2f%%", connPct),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(
                                            text = "SALIDA",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = formatTimeMillis(conv.fechaHoraSalida),
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(
                                            text = "LÃMITE REGISTRO",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = conv.fechaLimiteRegistro?.let { formatTimeMillis(it) } ?: "N/A",
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                                
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                
                                DetailItem(label = "AgrupaciÃ³n que Invita", value = conv.nombreAgrupacion.ifBlank { "No especificada" })
                                LinkableDetailItem(label = "Punto de ReuniÃ³n", value = conv.puntoReunion, url = conv.linkGoogleMaps)

                                if (conv.cooperacionMinima > 0.0) {
                                    DetailItem(label = "CooperaciÃ³n MÃ­nima Requerida", value = "$${conv.cooperacionMinima} MXN")
                                }
                                if (conv.costo > 0.0) {
                                    DetailItem(label = "Presupuesto/Costo", value = "$${conv.costo} MXN")
                                }
                                if (!conv.comentario.isNullOrBlank()) {
                                    DetailItem(label = "Comentario", value = conv.comentario)
                                }
                                DetailItem(label = "TelÃ©fono de Coordinador", value = conv.telefono)
                                
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                
                                Text(
                                    text = "CARACTERÃSTICAS DE LA RUTA",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                                )
                                
                                DetailItem(
                                    label = "Distancia de la Ruta",
                                    value = route?.let { String.format(java.util.Locale.US, "%.2f km", it.distanciaGps / 1000.0) } ?: "Cargando..."
                                )
                                
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        DetailItem(
                                            label = "Nivel +",
                                            value = route?.let { "+${it.desnivelPositivo.toInt()} m" } ?: "Cargando..."
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        DetailItem(
                                            label = "Nivel -",
                                            value = route?.let { "-${it.desnivelNegativo.toInt()} m" } ?: "Cargando..."
                                        )
                                    }
                                }
                                
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        DetailItem(
                                            label = "Veces +",
                                            value = route?.let { "${it.contadorSubidas} veces" } ?: "Cargando..."
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        DetailItem(
                                            label = "Veces -",
                                            value = route?.let { "${it.contadorBajadas} veces" } ?: "Cargando..."
                                        )
                                    }
                                }
                                
                                val instructionsState = produceState(initialValue = conv.instrucciones, key1 = conv, key2 = displayLevel) {
                                    value = conv.instrucciones
                                    if (value.isBlank() && displayLevel.isNotBlank()) {
                                        val dynInst = dao.getEquipoRequeridoPorNivel(displayLevel)
                                        if (dynInst != null) {
                                            value = dynInst
                                        }
                                    }
                                }
                                val displayInstructions = instructionsState.value
                                if (displayInstructions.isNotBlank()) {
                                    DetailItem(label = "Equipo e Instrucciones", value = displayInstructions)
                                }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = {
                                convocationToDelete = conv
                                showDeleteConfirm = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                            modifier = Modifier.align(Alignment.End),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Eliminar convocatoria")
                        }
                    }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            AttendanceTabContent(db, conv)
                        }
                    }
                } ?: Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay convocatorias registradas", color = Color(0xFF809080))
                }
            }
        }
    }
}

    if (showEditDialog && convocationToEdit != null) {
        val conv = convocationToEdit!!
        var phoneInput by remember(conv) { mutableStateOf(conv.telefono) }
        var meetingPointInput by remember(conv) { mutableStateOf(conv.puntoReunion) }
        var mapsLinkInput by remember(conv) { mutableStateOf(conv.linkGoogleMaps ?: "") }
        var cooperationInput by remember(conv) { mutableStateOf(conv.cooperacionMinima.toString()) }
        var costoInput by remember(conv) { mutableStateOf(conv.costo.toString()) }
        var comentarioInput by remember(conv) { mutableStateOf(conv.comentario ?: "") }
        var esPublicoInput by remember(conv) { mutableStateOf(conv.esPublico) }
        
        var costConcepts by remember(conv) { 
            mutableStateOf(com.gaspar.rutas.admon.util.CostBreakdownHelper.parseJson(conv.desgloseCostos))
        }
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
        var departureMillis by remember(conv) { 
            mutableStateOf(conv.fechaHoraSalida.toLongOrNull() ?: System.currentTimeMillis()) 
        }
        var deadlineMillis by remember(conv) { 
            mutableStateOf(conv.fechaLimiteRegistro?.toLongOrNull() ?: (departureMillis - 86400000L)) 
        }
        var dateErrorMessage by remember { mutableStateOf<String?>(null) }

        // Si cambia la fecha de salida, validar y ajustar si es necesario
        LaunchedEffect(departureMillis) {
            val dep = departureMillis
            if (dep != null && deadlineMillis != null && deadlineMillis!! >= dep) {
                dateErrorMessage = "La fecha lÃ­mite no puede ser igual o mayor a la fecha de salida"
            } else {
                dateErrorMessage = null
            }
        }
        LaunchedEffect(deadlineMillis) {
            val dep = departureMillis
            if (dep != null && deadlineMillis != null && deadlineMillis!! >= dep) {
                dateErrorMessage = "La fecha lÃ­mite no puede ser igual o mayor a la fecha de salida"
            } else {
                dateErrorMessage = null
            }
        }

        var errorMessage by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
                convocationToEdit = null
            },
            title = {
                Text(
                    text = "Editar Convocatoria #${conv.idInvitacion} ($phoneInput)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (errorMessage.isNotBlank()) {
                        Text(errorMessage, color = Color.Red, fontSize = 13.sp)
                    }

                    // Selector de Convocatoria Pública / Privada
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
                                text = if (esPublicoInput) "Pública (Acceso para miembros de otras comunidades)" else "Privada (Restringida sólo a miembros de la comunidad)",
                                fontSize = 11.sp,
                                color = if (esPublicoInput) Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = esPublicoInput,
                            onCheckedChange = { esPublicoInput = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF2E7D32)
                            )
                        )
                    }
                    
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
                                label = "Fecha LÃ­mite (Obligatorio)",
                                currentDateMillis = deadlineMillis,
                                onDateSelected = { deadlineMillis = it },
                                errorMessage = dateErrorMessage
                            )
                        }
                    }

                    // Comentario debajo de las fechas
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Costos del evento (Opcional)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = comentarioInput,
                            onValueChange = { comentarioInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }

                    // Fila para BotÃ³n Conceptos, Costo, Calculadora y CooperaciÃ³n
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

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Costo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                            OutlinedTextField(
                                value = costoInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        costoInput = it 
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                            )
                        }

                        IconButton(
                            onClick = { showCalculator = !showCalculator },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Text("\u00F7", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Coop.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                            OutlinedTextField(
                                value = cooperationInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        cooperationInput = it 
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                            )
                        }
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
                        Text("Puntos de Reunión (Obligatorio)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = meetingPointInput,
                            onValueChange = { meetingPointInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (meetingPointInput.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val query = meetingPointInput.trim()
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(query))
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
                            text = "ðŸ’¡ Clic al icono de lupa para buscar esta direcciÃ³n en Google Maps y copiarla al portapapeles.",
                            fontSize = 11.sp,
                            color = Color(0xFF809080)
                        )
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Enlace de Google Maps (Obligatorio)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = mapsLinkInput,
                            onValueChange = { mapsLinkInput = it },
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
                            text = "ðŸ’¡ DespuÃ©s de buscar en Maps, copie el lugar (BotÃ³n Compartir). Al pulsar este botÃ³n se llenarÃ¡ el nombre y el link.",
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
                            errorMessage = "La cooperaciÃ³n mÃ­nima debe ser un nÃºmero vÃ¡lido."
                            return@Button
                        }
                        
                        if (departureMillis == null) {
                            errorMessage = "Debe seleccionar la fecha y hora de salida."
                            return@Button
                        }
                        if (deadlineMillis == null) {
                            errorMessage = "Debe seleccionar la fecha lÃ­mite."
                            return@Button
                        }
                        if (deadlineMillis!! >= departureMillis!!) {
                            errorMessage = "La fecha lÃ­mite no puede ser mayor o igual a la salida."
                            return@Button
                        }

                        val depTime = departureMillis.toString()
                        val deadTime = deadlineMillis.toString()
                        
                        scope.launch {
                            try {
                                val route = dao.getRutaById(conv.idRuta)
                                val calculatedLevel = if (route != null) {
                                    val distanceKm = route.distanciaGps / 1000.0
                                    val elevation = route.desnivelPositivo
                                     when {
                                         distanceKm < 5.0 && elevation < 150.0 -> "PRINCIPIANTE"
                                         distanceKm < 12.0 && elevation < 500.0 -> "INTERMEDIO"
                                         distanceKm < 25.0 && elevation < 1200.0 -> "EXPERTO"
                                         else -> "NIVEL_DIOS"
                                     }
                                } else conv.nivel
                                
                                val equipmentInstructions = dao.getEquipoRequeridoPorNivel(calculatedLevel) ?: conv.instrucciones
                                val coords = MapUrlHelper.extractCoordinatesFromUrl(mapsLinkStr)
                                
                                val updatedConv = conv.copy(
                                    telefono = phoneStr,
                                    fechaHoraSalida = depTime,
                                    puntoReunion = meetingStr,
                                    linkGoogleMaps = mapsLinkStr,
                                    cooperacionMinima = cooperationVal,
                                    fechaLimiteRegistro = deadTime,
                                    nivel = calculatedLevel,
                                    instrucciones = equipmentInstructions,
                                    latitud = coords?.first,
                                    longitud = coords?.second,
                                    costo = costoInput.toDoubleOrNull() ?: 0.0,
                                    comentario = comentarioInput.ifBlank { null },
                                    desgloseCostos = com.gaspar.rutas.admon.util.CostBreakdownHelper.buildJson(costConcepts).ifBlank { null },
                                    fupdate = 0L,
                                    esPublico = esPublicoInput
                                )
                                dao.insertInvitacion(updatedConv)
                                
                                // Lanzar sincronizaciÃ³n en background de inmediato
                                kotlinx.coroutines.GlobalScope.launch {
                                    try {
                                        com.gaspar.rutas.admon.sync.SyncManager().syncAll(db) {}
                                    } catch(e: Exception) {
                                        println("Error en auto-sincronizaciÃ³n: ${e.message}")
                                    }
                                }
                                
                                showEditDialog = false
                                convocationToEdit = null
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
                TextButton(
                    onClick = {
                        showEditDialog = false
                        convocationToEdit = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showShareDialog && convocationToShare != null) {
        val conv = convocationToShare!!
        val routeState = produceState<RutaEntity?>(initialValue = null, key1 = conv) {
            value = dao.getRutaById(conv.idRuta)
        }
        val route = routeState.value
        
        val instructionsState = produceState(initialValue = conv.instrucciones, key1 = conv, key2 = route) {
            value = conv.instrucciones
            if (value.isBlank()) {
                val distanceKm = (route?.distanciaGps ?: 0.0) / 1000.0
                val elevation = route?.desnivelPositivo ?: 0.0
                val level = when {
                    distanceKm < 5.0 && elevation < 150.0 -> "PRINCIPIANTE"
                    distanceKm < 12.0 && elevation < 500.0 -> "INTERMEDIO"
                    distanceKm < 25.0 && elevation < 1200.0 -> "EXPERTO"
                    else -> "NIVEL_DIOS"
                }
                val dyn = dao.getEquipoRequeridoPorNivel(level)
                if (dyn != null) {
                    value = dyn
                }
            }
        }
        val instructionsText = com.gaspar.rutas.admon.util.htmlToWhatsAppMarkdown(instructionsState.value)
        
        AlertDialog(
            onDismissRequest = {
                showShareDialog = false
                convocationToShare = null
            },
            title = {
                Text("Compartir Convocatoria", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "Selecciona la plataforma para compartir esta convocatoria. El mensaje se copiará automáticamente al portapapeles.",
                        fontSize = 14.sp
                    )
                    

                    
                    val isLoaded = route != null || conv.tipoRuta == "E"
                    if (isLoaded) {
                        val distanceKm = route?.distanciaGps?.let { it / 1000.0 } ?: 0.0
                        val level = conv.nivel.ifBlank {
                            when {
                                distanceKm < 5.0 && (route?.desnivelPositivo ?: 0.0) < 150.0 -> "PRINCIPIANTE"
                                distanceKm < 12.0 && (route?.desnivelPositivo ?: 0.0) < 500.0 -> "INTERMEDIO"
                                distanceKm < 25.0 && (route?.desnivelPositivo ?: 0.0) < 1200.0 -> "EXPERTO"
                                else -> "NIVEL_DIOS"
                            }
                        }
                        val levelEmoji = when (level) {
                            "PRINCIPIANTE" -> "ðŸŸ¢"
                            "INTERMEDIO" -> "ðŸŸ "
                            "EXPERTO" -> "ðŸ”´"
                            "NIVEL_DIOS" -> "ðŸŸ£"
                            else -> "ðŸŸ¢"
                        }
                        val departureStr = formatTimeMillis(conv.fechaHoraSalida)
                        val deadlineStr = conv.fechaLimiteRegistro?.let { formatTimeMillis(it) } ?: "N/A"
                        val coopLine = if (conv.cooperacionMinima > 0.0) "ðŸ’° *CooperaciÃ³n:* $${conv.cooperacionMinima} MXN\n" else ""
                        val comentarioLine = if (!conv.comentario.isNullOrBlank()) "ðŸ“ *Nota:* ${conv.comentario}\n" else ""
                        val originalLink = conv.linkGoogleMaps ?: ""
                        val isShortOriginal = originalLink.isNotBlank() && (
                            originalLink.contains("maps.app.goo.gl") || 
                            originalLink.contains("goo.gl/maps") || 
                            originalLink.length < 60
                        )
                        val cleanMapsLink = if (isShortOriginal) {
                            originalLink
                        } else if (conv.latitud != null && conv.longitud != null && conv.latitud != 0.0 && conv.longitud != 0.0) {
                            String.format(java.util.Locale.US, "https://maps.google.com/?q=%.6f,%.6f", conv.latitud, conv.longitud)
                        } else {
                            originalLink.ifBlank { "No especificada" }
                        }

                        val isEvent = conv.tipoRuta == "E"
                        val headerText = if (isEvent) {
                            if (conv.nombreAgrupacion.isNotBlank()) {
                                "ðŸŒ² *EVENTO DE SENDERISMO - ${conv.nombreAgrupacion.uppercase()}* ðŸŒ²"
                            } else {
                                "ðŸŒ² *EVENTO DE SENDERISMO* ðŸŒ²"
                            }
                        } else {
                            if (conv.nombreAgrupacion.isNotBlank()) {
                                "ðŸ¥¾ *CONVOCATORIA DE SENDERISMO - ${conv.nombreAgrupacion.uppercase()}* ðŸ¥¾"
                            } else {
                                "ðŸ¥¾ *CONVOCATORIA DE SENDERISMO* ðŸ¥¾"
                            }
                        }

                        val caracteristicasRuta = if (isEvent || route == null) "" else """
ðŸ“ˆ *CaracterÃ­sticas de la Ruta:*
- *Dificultad:* $levelEmoji ${level.replace('_', ' ')}
- *Cobertura de SeÃ±al:* ðŸ“¶ ${String.format(java.util.Locale.US, "%.2f%%", route.conectividad)} de seÃ±al celular
- *Distancia de la Ruta:* ðŸ“ ${String.format(java.util.Locale.US, "%.2f km", distanceKm)}
- *Nivel +:* ðŸ“ˆ +${(route?.desnivelPositivo ?: 0.0).toInt()} m
- *Nivel -:* ðŸ“‰ -${(route?.desnivelNegativo ?: 0.0).toInt()} m
- *Veces +:* ðŸ”ï¸ ${route?.contadorSubidas ?: 0} veces
- *Veces -:* â›°ï¸ ${route?.contadorBajadas ?: 0} veces
                        """.trimIndent()

                        val participantsState = produceState<List<com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity>>(initialValue = emptyList(), key1 = conv) {
                            value = dao.getParticipantesForInvitacion(conv.idInvitacion)
                        }
                        val totalCooperacion = participantsState.value.sumOf { it.cooperacion }

                        val msg = if (isEvent) {
                            val avanceStr = if (conv.costo > 0.0) {
                                val avancePct = (totalCooperacion / conv.costo) * 100
                                "\n_avance_ ${String.format(java.util.Locale.US, "%.1f", totalCooperacion)} / ${String.format(java.util.Locale.US, "%.1f", conv.costo)} > ${String.format(java.util.Locale.US, "%.1f", avancePct)} %"
                            } else ""
                            """
*${conv.idRuta}*
--------------------------
_salida_ : *$departureStr*
----------------------------------
_detalle_
*
$instructionsText
*
----------------------------------------
_Punto de reunion_
*
${conv.puntoReunion}
*
_mapa_
$cleanMapsLink
--------------------------------------
Costos e Informacion adicional
-----------------------------------
*
${conv.comentario ?: ""}
*
_Cooperacion :_* ${conv.cooperacionMinima} *$avanceStr
                            """.trimIndent()
                        } else {
                            """

$headerText

ðŸŒ² *${if (isEvent) "Evento:*" else "Ruta:*"} ${if (isEvent) conv.idRuta else route?.nombre ?: "Sin nombre"}
ðŸ“… *Fecha de Salida:* $departureStr
â±ï¸ *Fecha LÃ­mite de Registro:* $deadlineStr
${coopLine}ðŸ“ *Punto de ReuniÃ³n:* ${conv.puntoReunion}
ðŸ—ºï¸ *UbicaciÃ³n Google Maps:* $cleanMapsLink
${comentarioLine}
$caracteristicasRuta

ðŸŽ’ *Equipo e Instrucciones:*
$instructionsText

âš ï¸ *IMPORTANTE:*
*Favor de abrir o instalar la aplicaciÃ³n Tekins Senderismo para registrarse y ver el detalle.*

Â¡AcompÃ¡Ã±anos a esta aventura! ðŸŒ²
                            """.trimIndent()
                        }
                        
                        Button(
                            onClick = { 
                                flyerMsg = msg
                                showFlyerThemeDialog = true
                                showShareDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Crear Flyer (JPG) 🖼️", fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(msg))
                                val url = "https://api.whatsapp.com/send?text=${encodeUrl(msg)}"
                                uriHandler.openUri(url)
                                showShareDialog = false
                                convocationToShare = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Compartir en WhatsApp (Grupo o Chat)")
                        }
                        
                        Button(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(msg))
                                val url = "https://t.me/share/url?url=&text=${encodeUrl(msg)}"
                                uriHandler.openUri(url)
                                showShareDialog = false
                                convocationToShare = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Compartir en Telegram (Grupo o Chat)")
                        }
                        
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(msg))
                                showShareDialog = false
                                convocationToShare = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Copiar Mensaje al Portapapeles")
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showShareDialog = false
                    convocationToShare = null
                }) {
                    Text("Cerrar")
                }
            }
        )
    }

    if (showDeleteConfirm && convocationToDelete != null) {
        val conv = convocationToDelete!!
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirm = false
                convocationToDelete = null
            },
            title = { Text("Eliminar Convocatoria") },
            text = {
                Text("Â¿EstÃ¡ seguro de que desea eliminar la convocatoria para la ruta '${conv.idRuta}' del ${formatTimeMillis(conv.fechaHoraSalida)}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            if (conv.tipoRuta == "E") {
                                // Para Eventos, borramos en la tabla 'eventos'
                                val evt = dao.getEventoById(conv.idInvitacion)
                                if (evt != null) {
                                    dao.deleteEvento(evt)
                                }
                                SyncManager().deleteEventoOnServer(conv.idInvitacion)
                            } else {
                                // Ruta normal
                                dao.deleteParticipantesForInvitacion(conv.idInvitacion)
                                dao.deleteInvitacion(conv)
                                SyncManager().deleteInvitacionOnServer(conv.idInvitacion)
                            }

                            if (selectedConvocation?.idInvitacion == conv.idInvitacion) {
                                selectedConvocation = null
                            }
                            showDeleteConfirm = false
                            convocationToDelete = null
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
                        convocationToDelete = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showEventDialog) {
        var eventNameInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.idRuta ?: "") }
        var phoneInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.telefono ?: com.gaspar.rutas.admon.sync.SessionManager.getAdminPhone() ?: "") }
        
        var departureMillis by remember(eventToEdit) { 
            mutableStateOf(eventToEdit?.fechaHoraSalida?.toLongOrNull() ?: System.currentTimeMillis()) 
        }
        var deadlineMillis by remember(eventToEdit) { 
            mutableStateOf(eventToEdit?.fechaLimiteRegistro?.toLongOrNull() ?: (departureMillis - 86400000L)) 
        }
        var esPublicoInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.esPublico ?: true) }
        var dateErrorMessage by remember { mutableStateOf<String?>(null) }
        
        LaunchedEffect(departureMillis, deadlineMillis) {
            val dep = departureMillis
            val dead = deadlineMillis
            if (dead >= dep) {
                dateErrorMessage = "La fecha lÃ­mite no puede ser igual o mayor a la fecha de salida"
            } else {
                dateErrorMessage = null
            }
        }
        
        val richTextState = com.mohamedrejeb.richeditor.model.rememberRichTextState()
        LaunchedEffect(eventToEdit) {
            richTextState.setHtml(eventToEdit?.instrucciones ?: "")
        }
        var meetingPointInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.puntoReunion ?: "") }
        var mapsLinkInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.linkGoogleMaps ?: "") }
        var cooperationInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.cooperacionMinima?.toString() ?: "0") }
        var costoInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.costo?.toString() ?: "0") }
        var comentarioInput by remember(eventToEdit) { mutableStateOf(eventToEdit?.comentario ?: "") }
        
        var costConcepts by remember(eventToEdit) { 
            mutableStateOf(com.gaspar.rutas.admon.util.CostBreakdownHelper.parseJson(eventToEdit?.desgloseCostos))
        }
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

        var errorMessage by remember { mutableStateOf("") }
        
        AlertDialog(
            onDismissRequest = {
                showEventDialog = false
                eventToEdit = null
            },
            title = {
                Text(
                    text = if (eventToEdit == null) "Nuevo evento ($phoneInput)" else "Editar Evento #${eventToEdit?.idInvitacion} ($phoneInput)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                val nameFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    if (eventToEdit == null) {
                        try { nameFocusRequester.requestFocus() } catch (e: Exception) {}
                    }
                }
                Column(
                    modifier = Modifier
                        .widthIn(max = 900.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (errorMessage.isNotBlank()) {
                        Text(errorMessage, color = Color.Red, fontSize = 13.sp)
                    }

                    // Selector de Evento Público / Privado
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
                                text = "¿Evento público?",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (esPublicoInput) "Público (Acceso para miembros de otras comunidades)" else "Privado (Restringido sólo a miembros de la comunidad)",
                                fontSize = 11.sp,
                                color = if (esPublicoInput) Color(0xFF2E7D32) else Color(0xFFC62828),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Switch(
                            checked = esPublicoInput,
                            onCheckedChange = { esPublicoInput = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF2E7D32)
                            )
                        )
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Nombre del Evento (Obligatorio)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = eventNameInput,
                            onValueChange = { eventNameInput = it },
                            modifier = Modifier.fillMaxWidth().focusRequester(nameFocusRequester),
                            enabled = eventToEdit == null // Can't change name if editing (since it's id_ruta)
                        )
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            com.gaspar.rutas.admon.ui.components.GraphicalDateTimePicker(
                                label = "Fecha/Hora Salida (Obligatorio)",
                                currentDateMillis = departureMillis,
                                onDateSelected = { departureMillis = it }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            com.gaspar.rutas.admon.ui.components.GraphicalDateTimePicker(
                                label = "Fecha LÃ­mite (Obligatorio)",
                                currentDateMillis = deadlineMillis,
                                onDateSelected = { deadlineMillis = it },
                                errorMessage = dateErrorMessage
                            )
                        }
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)).padding(4.dp)) {
                        Text("Detalles del evento", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, top = 4.dp))
                        Text(
                            text = "Utiliza los botones (B, I, •) para aplicar negritas, cursiva o crear items.",
                            fontSize = 10.sp,
                            color = Color.Black,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .background(Color.White, RoundedCornerShape(4.dp))
                                .padding(4.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { richTextState.toggleSpanStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) }) {
                                Text("B", fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { richTextState.toggleSpanStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) }) {
                                Text("I", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                            }
                            IconButton(onClick = { richTextState.toggleUnorderedList() }) {
                                Text("â€¢", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                        com.mohamedrejeb.richeditor.ui.material3.RichTextEditor(
                            state = richTextState,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
                        )
                    }
                    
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

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Costo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                            OutlinedTextField(
                                value = costoInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        costoInput = it 
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                            )
                        }

                        IconButton(
                            onClick = { showCalculator = !showCalculator },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Text("\u00F7", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("Coop.", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                            OutlinedTextField(
                                value = cooperationInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                        cooperationInput = it 
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                            )
                        }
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
                        Text("Costos del evento", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = comentarioInput,
                            onValueChange = { comentarioInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Puntos de Reunión (Obligatorio)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = meetingPointInput,
                            onValueChange = { meetingPointInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                if (meetingPointInput.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            val query = meetingPointInput.trim()
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(query))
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
                            text = "ðŸ’¡ Clic al icono de lupa para buscar en Maps.",
                            fontSize = 11.sp,
                            color = Color(0xFF809080)
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Enlace de Google Maps (Obligatorio)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp))
                        OutlinedTextField(
                            value = mapsLinkInput,
                            onValueChange = { mapsLinkInput = it },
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
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val eventNameStr = eventNameInput.trim()
                        val phoneStr = phoneInput.trim()
                        val meetingStr = meetingPointInput.trim()
                        val mapsLinkStr = mapsLinkInput.trim()
                        val coopStr = cooperationInput.trim()
                        
                        if (eventNameStr.isBlank() || phoneStr.isBlank() || meetingStr.isBlank() || mapsLinkStr.isBlank() || richTextState.annotatedString.text.trim().isBlank()) {
                            errorMessage = "Campos obligatorios incompletos."
                            return@Button
                        }
                        
                        val cooperationVal = if (coopStr.isBlank()) 0.0 else coopStr.toDoubleOrNull()
                        if (cooperationVal == null || cooperationVal < 0.0) {
                            errorMessage = "La cooperaciÃ³n debe ser un nÃºmero vÃ¡lido."
                            return@Button
                        }
                        
                        if (deadlineMillis >= departureMillis) {
                            errorMessage = "La fecha lÃ­mite no puede ser mayor o igual a la salida."
                            return@Button
                        }

                        scope.launch {
                            try {
                                val coords = MapUrlHelper.extractCoordinatesFromUrl(mapsLinkStr)
                                
                                if (eventToEdit == null) {
                                    val newEvent = EventoEntity(
                                        idRuta = eventNameStr,
                                        telefono = phoneStr,
                                        fechaHoraSalida = departureMillis.toString(),
                                        puntoReunion = meetingStr,
                                        linkGoogleMaps = mapsLinkStr,
                                        cooperacionMinima = cooperationVal,
                                        fechaLimiteRegistro = deadlineMillis.toString(),
                                        fechaCreacion = System.currentTimeMillis().toString(),
                                        nivel = "",
                                        instrucciones = richTextState.toHtml().trim(),
                                        latitud = coords?.first,
                                        longitud = coords?.second,
                                        nombreAgrupacion = com.gaspar.rutas.admon.sync.SessionManager.getLoggedInGroupId() ?: "",
                                        costo = costoInput.toDoubleOrNull() ?: 0.0,
                                        comentario = comentarioInput.ifBlank { null },
                                        desgloseCostos = com.gaspar.rutas.admon.util.CostBreakdownHelper.buildJson(costConcepts).ifBlank { null },
                                        tipoRuta = "E",
                                        fupdate = 0L,
                                        esPublico = esPublicoInput
                                    )
                                    val localId = dao.insertEvento(newEvent)
                                    kotlinx.coroutines.GlobalScope.launch {
                                        try {
                                            SyncManager().uploadEvento(newEvent.copy(idInvitacion = localId.toInt()))
                                            SyncManager().syncAll(db) {}
                                        } catch (e: Exception) { e.printStackTrace() }
                                    }
                                } else {
                                    val updatedEvent = EventoEntity(
                                        idInvitacion = eventToEdit!!.idInvitacion,
                                        idRuta = eventNameStr,
                                        telefono = phoneStr,
                                        fechaHoraSalida = departureMillis.toString(),
                                        puntoReunion = meetingStr,
                                        linkGoogleMaps = mapsLinkStr,
                                        cooperacionMinima = cooperationVal,
                                        fechaLimiteRegistro = deadlineMillis.toString(),
                                        fechaCreacion = eventToEdit!!.fechaCreacion,
                                        nivel = eventToEdit!!.nivel,
                                        instrucciones = richTextState.toHtml().trim(),
                                        latitud = coords?.first,
                                        longitud = coords?.second,
                                        nombreAgrupacion = eventToEdit!!.nombreAgrupacion,
                                        costo = costoInput.toDoubleOrNull() ?: 0.0,
                                        comentario = comentarioInput.ifBlank { null },
                                        desgloseCostos = com.gaspar.rutas.admon.util.CostBreakdownHelper.buildJson(costConcepts).ifBlank { null },
                                        tipoRuta = "E",
                                        fupdate = 0L,
                                        esPublico = esPublicoInput
                                    )
                                    dao.insertEvento(updatedEvent)
                                    kotlinx.coroutines.GlobalScope.launch {
                                        try {
                                            SyncManager().uploadEvento(updatedEvent)
                                            SyncManager().syncAll(db) {}
                                        } catch (e: Exception) { e.printStackTrace() }
                                    }
                                }
                                
                                showEventDialog = false
                                eventToEdit = null
                            } catch (e: Exception) {
                                e.printStackTrace()
                                errorMessage = "Error al guardar: ${e.message}"
                            }
                        }
                    }
                ) {
                    Text("Guardar Evento")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEventDialog = false
                        eventToEdit = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    } // Cierra if (showEventDialog...)
    
    if (showFlyerThemeDialog && convocationToShare != null) {
        val conv = convocationToShare!!
        val themes = listOf(
            "Playa" to "flyer_bg_beach.jpg",
            "Montaña" to "flyer_bg_mountain.jpg",
            "Río" to "flyer_bg_river.jpg",
            "Cascada" to "flyer_bg_waterfall.jpg",
            "Cañón" to "flyer_bg_canyon.jpg"
        )
        var isGenerating by remember { mutableStateOf(false) }
        
        AlertDialog(
            onDismissRequest = { if (!isGenerating) showFlyerThemeDialog = false },
            title = { Text("Elige un tema para el Flyer") },
            text = {
                if (isGenerating) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Generando Flyer...")
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Transparencia: ${flyerBgTransparency.toInt()}%", modifier = Modifier.padding(bottom = 4.dp))
                        androidx.compose.material3.Slider(
                            value = flyerBgTransparency,
                            onValueChange = { flyerBgTransparency = it },
                            valueRange = 0f..100f,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )
                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            item {
                                com.gaspar.rutas.admon.ui.components.ImagePicker(
                                    onImagePicked = { bytes ->
                                        if (bytes != null) {
                                            isGenerating = true
                                            scope.launch {
                                                try {
                                                    val groupId = routesMap[conv.idInvitacion]?.agrupacion ?: conv.nombreAgrupacion
                                                    val agName = dao.getAgrupacionById(groupId)?.nombre ?: groupId
                                                    val safeId = conv.idRuta.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                                    val path = com.gaspar.rutas.admon.util.exportFlyerToJpg("Flyer_$safeId.jpg", conv, bytes, flyerMsg, flyerBgTransparency, agName)
                                                    if (path != null) {
                                                        println("Flyer generado exitosamente en: $path")
                                                    }
                                                } catch (e: Exception) {
                                                    e.printStackTrace()
                                                } finally {
                                                    isGenerating = false
                                                    showFlyerThemeDialog = false
                                                }
                                            }
                                        }
                                    }
                                ) { onClick ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onClick() }
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text("Elegir imagen personalizada...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                HorizontalDivider()
                            }
                        items(themes) { theme ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        isGenerating = true
                                        scope.launch {
                                            try {
                                                // Load bytes via compose resources
                                                @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
                                                val bytes = rutas_admon.composeapp.generated.resources.Res.readBytes("files/flyers/${theme.second}")
                                                val groupId = routesMap[conv.idInvitacion]?.agrupacion ?: conv.nombreAgrupacion
                                                val agName = dao.getAgrupacionById(groupId)?.nombre ?: groupId
                                                val safeId = conv.idRuta.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                                val path = com.gaspar.rutas.admon.util.exportFlyerToJpg("Flyer_$safeId.jpg", conv, bytes, flyerMsg, flyerBgTransparency, agName)
                                                if (path != null) {
                                                    println("Flyer generado exitosamente en: $path")
                                                }
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            } finally {
                                                isGenerating = false
                                                showFlyerThemeDialog = false
                                            }
                                        }
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(theme.first, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider()
                        }
                    }
                }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFlyerThemeDialog = false }, enabled = !isGenerating) {
                    Text("Cancelar")
                }
            }
        )
    } // Cierra if (showFlyerThemeDialog...)
} // Cierra ConvocationsScreen

private fun encodeUrl(input: String): String {
    val sb = StringBuilder()
    val hexChars = "0123456789ABCDEF"
    val bytes = input.encodeToByteArray()
    for (b in bytes) {
        val i = b.toInt() and 0xFF
        val c = i.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            sb.append(c)
        } else if (c == ' ') {
            sb.append("%20")
        } else {
            sb.append('%')
            sb.append(hexChars[i ushr 4])
            sb.append(hexChars[i and 0x0F])
        }
    }
    return sb.toString()
}







