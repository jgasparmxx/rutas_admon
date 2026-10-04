package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Map
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaspar.rutas.admon.data.RutaEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.SenderistaEntity
import com.gaspar.rutas.admon.sync.SyncManager
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HikersScreen(db: RutasAdmonDatabase) {
    val scope = rememberCoroutineScope()
    val dao = db.rutasAdmonDao()

    val hikers by dao.getAllSenderistasFlow().collectAsState(initial = emptyList())
    val groups by dao.getAllAgrupacionesFlow().collectAsState(initial = emptyList())
    
    var selectedHiker by remember { mutableStateOf<SenderistaEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeRouteForDialog by remember { mutableStateOf<RutaEntity?>(null) }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val guiasRoles = remember { setOf("G", "A", "O") }
    val guiasCount = remember(hikers) { hikers.count { it.rol in guiasRoles } }
    val senderistasCount = remember(hikers) { hikers.count { it.rol !in guiasRoles } }
    val tabs = remember(guiasCount, senderistasCount) {
        listOf("Guías ($guiasCount)", "Senderistas ($senderistasCount)")
    }

    val filteredHikers = remember(hikers, searchQuery, selectedTabIndex) {
        val searchFiltered = hikers.filter {
            it.nombre.contains(searchQuery, ignoreCase = true) ||
            it.email.contains(searchQuery, ignoreCase = true)
        }
        if (selectedTabIndex == 0) {
            searchFiltered.filter { it.rol in guiasRoles }
        } else {
            searchFiltered.filter { it.rol !in guiasRoles }
        }
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(filteredHikers) {
        if (selectedHiker == null && filteredHikers.isNotEmpty()) {
            selectedHiker = filteredHikers.first()
        } else if (selectedHiker != null && !filteredHikers.any { it.email == selectedHiker?.email }) {
            selectedHiker = filteredHikers.firstOrNull()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 840.dp
        val isVeryCompact = maxWidth < 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = if (isCompact) 8.dp else 16.dp, vertical = if (isCompact) 6.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = if (isCompact) "Senderistas" else "Senderistas / Miembros",
                    fontSize = if (isCompact) 18.sp else 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isVeryCompact) {
                    Text(
                        text = if (isCompact) "Perfiles y salud" else "Perfiles, contactos de emergencia y parámetros de salud",
                        fontSize = if (isCompact) 11.sp else 14.sp,
                        color = Color(0xFF90A490),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            var isSyncing by remember { mutableStateOf(false) }
            var isGenerating by remember { mutableStateOf(false) }
            var isAssigning by remember { mutableStateOf(false) }

            val isAdminJgr = com.gaspar.rutas.admon.sync.SessionManager.getAdminEmail()?.startsWith("jgr", ignoreCase = true) == true
            
            if (isAdminJgr) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                isGenerating = true
                                try {
                                    val dao = db.rutasAdmonDao()
                                    val ags = dao.getAllAgrupaciones()
                                    val groupId = com.gaspar.rutas.admon.sync.SessionManager.getLoggedInGroupId() ?: ags.firstOrNull()?.idAgrupacion ?: "AGRUPACION_DEFAULT"
                                    val currentTime = System.currentTimeMillis()
                                    val maleNames = listOf("Juan", "Carlos", "Miguel", "Luis", "José", "Pedro", "Antonio", "Diego", "Jorge", "Javier", "Andrés", "Fernando", "Francisco", "Ricardo", "Daniel", "Manuel", "Alejandro", "Raúl", "Roberto", "Eduardo", "Mario", "Héctor", "Arturo", "Gerardo")
                                    val femaleNames = listOf("María", "Ana", "Laura", "Carmen", "Rosa", "Patricia", "Marta", "Isabel", "Paula", "Elena", "Lucía", "Teresa", "Silvia", "Beatriz", "Sofía", "Diana", "Natalia", "Victoria", "Mónica", "Andrea", "Daniela", "Gabriela", "Alejandra", "Adriana")
                                    val lastNames = listOf("García", "Martínez", "López", "González", "Pérez", "Rodríguez", "Sánchez", "Ramírez", "Cruz", "Gómez", "Flores", "Morales", "Vázquez", "Jiménez", "Reyes", "Díaz", "Torres", "Gutiérrez", "Ruiz", "Mendoza", "Aguilar", "Ortiz", "Moreno", "Castillo", "Romero", "Álvarez", "Chávez", "Rivera", "Juárez", "Ramos", "Domínguez", "Herrera", "Medina", "Castro", "Vargas", "Guzmán", "Rojas", "Muñoz", "Luna", "Salazar", "Rojas", "Acosta", "Soto", "Cortés", "Navarro")

                                    for (i in 1..230) {
                                        try {
                                            val isMale = kotlin.random.Random.nextBoolean()
                                            val firstName = if (isMale) maleNames.random() else femaleNames.random()
                                            val lastName1 = lastNames.random()
                                            val lastName2 = lastNames.random()
                                            val fullName = "$firstName $lastName1 $lastName2"
                                            
                                            val cleanFirstName = firstName.lowercase().replace("á","a").replace("é","e").replace("í","i").replace("ó","o").replace("ú","u")
                                            val cleanLastName = lastName1.lowercase().replace("á","a").replace("é","e").replace("í","i").replace("ó","o").replace("ú","u")
                                            val emailAddress = "$cleanFirstName.$cleanLastName$i@ejemplo.com"
                                            
                                            val rand = kotlin.random.Random.nextFloat()
                                            val age = when {
                                                rand < 0.40f -> kotlin.random.Random.nextInt(18, 30)
                                                rand < 0.75f -> kotlin.random.Random.nextInt(30, 60)
                                                else -> kotlin.random.Random.nextInt(60, 75)
                                            }
                                            val birthYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - age
                                            val birthMonth = kotlin.random.Random.nextInt(1, 13)
                                            val birthDay = kotlin.random.Random.nextInt(1, 29)
                                            val fechaNacimientoStr = java.util.Calendar.getInstance().apply { set(birthYear, birthMonth - 1, birthDay) }.timeInMillis.toString()
                                            
                                            val simHiker = com.gaspar.rutas.admon.data.SenderistaEntity(
                                                email = emailAddress,
                                                rol = "S",
                                                telefono = "555" + i.toString().padStart(7, '0'),
                                                nombre = fullName,
                                                sexo = if (isMale) "M" else "F",
                                                idAgrupacion = groupId,
                                                fechaNacimiento = fechaNacimientoStr,
                                                aQuienesAvisar = "Contacto $i",
                                                aQuienAvisarTelefono1 = "555111" + i.toString().padStart(4, '0'),
                                                tipoSangre = listOf("O+", "A+", "B+", "AB+").random(),
                                                nivelSenderista = listOf("principiante", "intermedio", "avanzado").random(),
                                                fupdate = currentTime,
                                                tieneEnfermedadCronica = "N",
                                                tieneAuto = "N",
                                                llevaMascota = "N"
                                            )
                                            dao.insertSenderista(simHiker)
                                        } catch (e: Exception) {
                                            // Ignore single failure to allow the rest to continue
                                        }
                                    }
                                } finally {
                                    isGenerating = false
                                }
                            }
                        },
                        enabled = !isGenerating && !isSyncing && !isAssigning,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50), contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = if (isCompact) PaddingValues(horizontal = 8.dp, vertical = 6.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            if (isGenerating) "Generando..." else if (isCompact) "Simulados" else "Generar 230 Simulados",
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 11.sp else 13.sp
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isAssigning = true
                                try {
                                    val dao = db.rutasAdmonDao()
                                    val allRoutes = dao.getAllRutas()
                                    val allSenderistas = dao.getAllSenderistas()
                                    val existingInvs = dao.getAllInvitaciones()
                                    
                                    val startOfToday = java.util.Calendar.getInstance().apply {
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                    
                                    val pastRoutes = allRoutes.filter { r ->
                                        val time = r.fecha.toLongOrNull()
                                        if (time != null) {
                                            time < startOfToday
                                        } else {
                                            try {
                                                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                val d = sdf.parse(r.fecha)
                                                d != null && d.time < startOfToday
                                            } catch(e: Exception) { false }
                                        }
                                    }
                                    
                                    for (ruta in pastRoutes) {
                                        try {
                                            var inv = existingInvs.firstOrNull { it.idRuta == ruta.id }
                                            val invId = if (inv != null) {
                                                inv.idInvitacion
                                            } else {
                                                val newInv = com.gaspar.rutas.admon.data.InvitacionRutaEntity(
                                                    idRuta = ruta.id,
                                                    telefono = ruta.telefonoCreador,
                                                    fechaHoraSalida = ruta.fecha,
                                                    puntoReunion = "Punto de Inicio",
                                                    nombreAgrupacion = ruta.agrupacion
                                                )
                                                dao.insertInvitacion(newInv).toInt()
                                            }
                                            
                                            dao.deleteParticipantesForInvitacion(invId) // Borramos asignaciones previas para recrearlas variadas
                                            
                                            val count = kotlin.random.Random.nextInt(25, 41)
                                            val selectedHikers = allSenderistas.shuffled().take(count)
                                            
                                            for (hiker in selectedHikers) {
                                                val part = com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity(
                                                    idInvitacion = invId,
                                                    emailSenderista = hiker.email,
                                                    telefonoSenderista = hiker.telefono,
                                                    cooperacion = if (kotlin.random.Random.nextBoolean()) 50.0 else 0.0,
                                                    fechaRegistro = ruta.fecha
                                                )
                                                dao.insertParticipante(part)
                                            }
                                        } catch (e: Exception) {
                                            // Ignore single failure
                                        }
                                    }
                                } finally {
                                    isAssigning = false
                                }
                            }
                        },
                        enabled = !isGenerating && !isSyncing && !isAssigning,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3), contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = if (isCompact) PaddingValues(horizontal = 8.dp, vertical = 6.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            if (isAssigning) "Asignando..." else if (isCompact) "Asignar" else "Asignar a Rutas Pasadas",
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 11.sp else 13.sp
                        )
                    }

                    // Boton de sincronizacion manual se oculta al demo
                    Button(
                        onClick = {
                            scope.launch {
                                isSyncing = true
                                com.gaspar.rutas.admon.sync.SyncManager().syncSenderistasOnly(db)
                                isSyncing = false
                            }
                        },
                        enabled = !isSyncing && !isGenerating && !isAssigning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = if (isCompact) PaddingValues(horizontal = 8.dp, vertical = 6.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CloudSync, contentDescription = "Sync", modifier = if (isCompact) Modifier.size(16.dp) else Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 8.dp))
                        Text(
                            if (isSyncing) "Actualizando..." else if (isCompact) "Actualizar" else "Actualizar de Servidor",
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 11.sp else 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompact) 10.dp else 20.dp))

        // Split Layout
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            // Left list
            Column(
                modifier = Modifier
                    .weight(if (isCompact) 0.38f else 0.3f)
                    .fillMaxHeight()
                    .padding(end = 8.dp)
            ) {
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { Text(title, fontSize = if (isCompact) 12.sp else 14.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(if (isCompact) "Buscar..." else "Buscar por nombre o email", fontSize = if (isCompact) 11.sp else 13.sp) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar", modifier = Modifier.size(if (isCompact) 18.dp else 24.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredHikers) { hiker ->
                    val isSelected = selectedHiker?.email == hiker.email
                    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF2A362A)
                    val bgColor = if (hiker.rol == "G") Color(0xFF1E2F1E) else Color(0xFF1E262F)
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { selectedHiker = hiker }
                            .padding(if (isCompact) 10.dp else 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (hiker.rol in listOf("G", "A", "O")) Icons.Default.Terrain else Icons.Default.DirectionsWalk,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF809080),
                                modifier = Modifier.size(if (isCompact) 24.dp else 32.dp)
                            )
                            Spacer(modifier = Modifier.width(if (isCompact) 8.dp else 16.dp))
                            Column {
                                Text(
                                    text = hiker.nombre,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompact) 13.sp else 15.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Nivel: ${hiker.nivelSenderista.uppercase()} | Rol: ${when(hiker.rol) { "S" -> "Senderista"; "G" -> "Guía"; "A" -> "Administrador"; "O" -> "Operador"; else -> hiker.rol }}",
                                    fontSize = if (isCompact) 10.sp else 12.sp,
                                    color = Color(0xFF809080),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                    .weight(if (isCompact) 0.62f else 0.7f)
                    .fillMaxHeight()
                    .padding(start = if (isCompact) 12.dp else 24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                selectedHiker?.let { hiker ->
                    var isSyncingRoutes by remember(hiker.email) { mutableStateOf(false) }
                    var syncRoutesResult by remember(hiker.email) { mutableStateOf<String?>(null) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Información de Rutas - ${hiker.nombre}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            syncRoutesResult?.let { msg ->
                                Text(
                                    text = msg,
                                    color = if (msg.contains("éxito")) MaterialTheme.colorScheme.primary else Color(0xFFFF5252),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSyncingRoutes) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            isSyncingRoutes = true
                                            syncRoutesResult = "Sincronizando..."
                                            val res = com.gaspar.rutas.admon.sync.SyncManager().syncRoutesForHiker(db, hiker.email)
                                            isSyncingRoutes = false
                                            if (res.isSuccess) {
                                                syncRoutesResult = "Sincronizado con éxito"
                                            } else {
                                                syncRoutesResult = "Error al sincronizar"
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = "Sincronizar Rutas",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showDeleteConfirm = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Eliminar localmente",
                                    tint = Color(0xFFFF5252)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    val isStaffOrGuia = hiker.rol in listOf("G", "A", "O")

                    val hikerRoutes by remember(hiker.telefono, hiker.email, hiker.rol) {
                        if (isStaffOrGuia) {
                            dao.getRutasByCreadorFlow(hiker.telefono)
                        } else {
                            dao.getRutasAsistidasFlow(hiker.email)
                        }
                    }.collectAsState(initial = emptyList())

                    val pastRoutes = remember(hikerRoutes, hiker.rol) {
                        if (isStaffOrGuia) {
                            hikerRoutes
                        } else {
                            // Filter logic for past routes
                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            val today = Date()
                            
                            // To just compare dates without time
                            val todayStr = sdf.format(today)
                            val todayOnlyDate = sdf.parse(todayStr) ?: today

                            hikerRoutes.filter { route ->
                                try {
                                    val time = route.fecha.toLongOrNull()
                                    if (time != null) {
                                        time < todayOnlyDate.time
                                    } else {
                                        val date = sdf.parse(route.fecha)
                                        date != null && date.before(todayOnlyDate)
                                    }
                                } catch (e: Exception) {
                                    false
                                }
                            }
                        }
                    }

                    val titleText = if (isStaffOrGuia) "Rutas Creadas (${pastRoutes.size})" else "Rutas Asistidas (Anteriores) (${pastRoutes.size})"

                    Text(
                        text = titleText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (pastRoutes.isEmpty()) {
                        Text(
                            text = if (isStaffOrGuia) "Este guía/administrador no ha registrado ninguna ruta." else "Este senderista no ha participado en rutas anteriores.",
                            color = Color(0xFF809080),
                            fontSize = 14.sp
                        )
                    } else {
                        pastRoutes.forEach { route ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clickable { activeRouteForDialog = route },
                                border = BorderStroke(1.dp, Color(0xFF2A362A)),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF141A14))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = route.nombre,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = route.fecha,
                                            fontSize = 12.sp,
                                            color = Color(0xFF809080)
                                        )
                                    }
                                    if (route.descripcion.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = route.descripcion,
                                            fontSize = 13.sp,
                                            color = Color(0xFFC0D0C0),
                                            maxLines = 2
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Text(
                                            text = "📏 ${route.distanciaGps} km",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "📈 +${route.desnivelPositivo.toInt()} m",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "⏱️ ${formatDuration(route.duracionSegundos)}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                } ?: Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay senderistas registrados", color = Color(0xFF809080))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        val hikerToDelete = selectedHiker
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    showDeleteConfirm = false
                    deleteError = null
                }
            },
            title = { Text("Eliminar Senderista") },
            text = {
                Column {
                    Text("¿Está seguro de que desea eliminar a ${hikerToDelete?.nombre} de la agrupación localmente?")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "En el servidor, su pertenencia a la agrupación se cambiará a 'L'.",
                        fontWeight = FontWeight.SemiBold
                    )
                    if (deleteError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = deleteError!!, color = Color(0xFFFF5252), fontSize = 14.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (hikerToDelete != null) {
                            scope.launch {
                                isDeleting = true
                                deleteError = null
                                val res = com.gaspar.rutas.admon.sync.SyncManager().removeSenderistaFromGroupOnServer(hikerToDelete.email)
                                isDeleting = false
                                if (res.isSuccess) {
                                    dao.deleteSenderista(hikerToDelete)
                                    selectedHiker = null
                                    showDeleteConfirm = false
                                } else {
                                    deleteError = "Error al actualizar el servidor: ${res.exceptionOrNull()?.message}\nPor favor, verifique su conexión a Internet."
                                }
                            }
                        }
                    },
                    enabled = !isDeleting,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252), contentColor = Color.White)
                ) {
                    Text(if (isDeleting) "Eliminando..." else "Confirmar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        deleteError = null
                    },
                    enabled = !isDeleting
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

        activeRouteForDialog?.let { route ->
            val hikersPhoneMap = remember(hikers) {
                hikers.associateBy({ it.telefono }, { it.email })
            }
            val creatorEmail = hikersPhoneMap[route.telefonoCreador] ?: route.emailCreador
            val coroutineScope = rememberCoroutineScope()
            FullScreenRouteDialog(
                route = route,
                creatorEmail = creatorEmail,
                senderistas = hikers,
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
    }
}

@Composable
private fun DetailsGrid(
    items: List<Pair<String, String>>,
    columns: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        for (colIndex in 0 until columns) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Top
            ) {
                items.forEachIndexed { index, pair ->
                    if (index % columns == colIndex) {
                        DetailItem(label = pair.first, value = pair.second)
                    }
                }
            }
        }
    }
}

private fun formatBirthDate(birthDateStr: String): String {
    return try {
        val millis = birthDateStr.toLongOrNull()
        if (millis != null) {
            val date = Date(millis)
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            sdf.format(date)
        } else {
            birthDateStr
        }
    } catch (e: Exception) {
        birthDateStr
    }
}

@Composable
fun FullScreenRouteDialog(
    route: RutaEntity,
    creatorEmail: String? = null,
    senderistas: List<SenderistaEntity> = emptyList(),
    onDismiss: () -> Unit,
    onUpdateRouteCreator: (SenderistaEntity) -> Unit = {}
) {
    val routeDetails = remember(route.id, route.datosEncriptados) {
        val encrypted = route.datosEncriptados
        if (encrypted != null) {
            val decrypted = com.gaspar.rutas.admon.sync.CryptoUtils.decryptString(encrypted)
            parseRouteDetails(decrypted)
        } else {
            RouteDetails(emptyList(), emptyList())
        }
    }

    var selectedPointForPhoto by remember { mutableStateOf<RoutePoint?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable(enabled = true, onClick = onDismiss)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = true, onClick = {})
                .border(1.dp, Color(0xFF2A362A), RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Parsear autor
                val authorName = remember(route.descripcion, creatorEmail, route.emailCreador) {
                    val desc = route.descripcion.trim()
                    if (desc.startsWith("autor", ignoreCase = true)) {
                        desc.substringAfter(";").substringAfter(":").substringBefore("\n").trim()
                    } else {
                        creatorEmail ?: route.emailCreador ?: "Desconocido"
                    }
                }

                // Header Delgado Unificado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val annotatedHeader = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)) {
                            append("RUTA: ${route.nombre.uppercase()}".trim())
                        }
                        append("  |  ")
                        
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)) {
                            append("Desnivel: ")
                        }
                        append("+${route.desnivelPositivo.toInt()}m / -${route.desnivelNegativo.toInt()}m".trim())
                        
                        append("  |  ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)) {
                            append("Duración: ")
                        }
                        append(formatDuration(route.duracionSegundos).trim())
                        
                        append("  |  ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF809080), fontSize = 11.sp)) {
                            append("Fecha: ")
                        }
                        append(formatDateString(route.fecha).trim())

                        append("  |  ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 11.sp)) {
                            append("Distancia: ")
                        }
                        append("${route.distanciaGps} km".trim())
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = annotatedHeader,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        Text(
                            text = "  |  ",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 11.sp
                        )
                        
                        var showSenderistasMenu by remember { mutableStateOf(false) }
                        
                        Box {
                            val authorAnnotated = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF809080), fontSize = 11.sp)) {
                                    append("Autor: ")
                                }
                                append(authorName)
                            }
                            Text(
                                text = authorAnnotated,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .pointerInput(authorName) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                showSenderistasMenu = true
                                            }
                                        )
                                    }
                                    .padding(horizontal = 2.dp)
                            )
                            
                            DropdownMenu(
                                expanded = showSenderistasMenu,
                                onDismissRequest = { showSenderistasMenu = false }
                            ) {
                                if (senderistas.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No hay senderistas disponibles") },
                                        onClick = { showSenderistasMenu = false }
                                    )
                                } else {
                                    senderistas.forEach { senderista ->
                                        DropdownMenuItem(
                                            text = { Text("${senderista.nombre} (${senderista.telefono})") },
                                            onClick = {
                                                showSenderistasMenu = false
                                                onUpdateRouteCreator(senderista)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = "Puntos de Interés / Control (${routeDetails.points.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        if (routeDetails.points.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.dp, Color(0xFF2A362A), RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F140F)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No hay puntos registrados.", color = Color.Gray, fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.dp, Color(0xFF2A362A), RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0F140F))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(routeDetails.points) { point ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (point.fotoPath != null) {
                                                    selectedPointForPhoto = point
                                                }
                                            },
                                        border = BorderStroke(1.dp, Color(0xFF1E281E)),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141A14))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (point.fotoPath != null) {
                                                NetworkImage(
                                                    url = point.fotoPath,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.Black)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF1A221A)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.BrokenImage,
                                                        contentDescription = null,
                                                        tint = Color.Gray,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = point.descripcion.ifBlank { "Punto de Control" },
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "(${point.latitud}, ${point.longitud})",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF809080)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    val connText = if (point.tieneConectividad) "Con Conectividad" else "Sin Conectividad"
                                                    val connColor = if (point.tieneConectividad) Color(0xFF81C784) else Color(0xFFE57373)
                                                    Text(
                                                        text = connText,
                                                        fontSize = 11.sp,
                                                        color = connColor,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = "Mapa de la Trayectoria",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        VectorRouteMap(
                            trail = routeDetails.trail,
                            points = routeDetails.points,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp)),
                            onPointClick = { point ->
                                if (point.fotoPath != null) {
                                    selectedPointForPhoto = point
                                }
                            }
                        )
                    }
                }
            }
        }

        selectedPointForPhoto?.let { point ->
            val photoPoints = remember(routeDetails.points) { routeDetails.points.filter { it.fotoPath != null } }
            val currentIndex = photoPoints.indexOf(point)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { selectedPointForPhoto = null },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .padding(24.dp)
                        .clickable(enabled = true, onClick = {}),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, Color(0xFF2A362A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Punto de Control",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                point.fotoPath?.let { url ->
                                    var showMenu by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { showMenu = true }) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Compartir",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showMenu,
                                            onDismissRequest = { showMenu = false }
                                        ) {
                                            val clipboardManager = LocalClipboardManager.current
                                            val uriHandler = LocalUriHandler.current
                                            val shareAction = PlatformShareAction(url) { showMenu = false }

                                            DropdownMenuItem(
                                                text = { Text("Copiar enlace") },
                                                onClick = {
                                                    showMenu = false
                                                    clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(url))
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Abrir en navegador") },
                                                onClick = {
                                                    showMenu = false
                                                    uriHandler.openUri(url)
                                                }
                                            )
                                            if (shareAction != null) {
                                                DropdownMenuItem(
                                                    text = { Text("Compartir por otras apps...") },
                                                    onClick = shareAction
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { selectedPointForPhoto = null }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cerrar",
                                        tint = Color.Gray
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(350.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            point.fotoPath?.let { url ->
                                NetworkImage(
                                    url = url,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (photoPoints.size > 1 && currentIndex != -1) {
                                IconButton(
                                    onClick = {
                                        val prevIndex = (currentIndex - 1 + photoPoints.size) % photoPoints.size
                                        selectedPointForPhoto = photoPoints[prevIndex]
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowLeft,
                                        contentDescription = "Anterior",
                                        tint = Color.White
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val nextIndex = (currentIndex + 1) % photoPoints.size
                                        selectedPointForPhoto = photoPoints[nextIndex]
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(8.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Siguiente",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = point.descripcion.ifBlank { "Punto de Control sin descripción." },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Coordenadas: (${point.latitud}, ${point.longitud})",
                            fontSize = 12.sp,
                            color = Color(0xFF809080),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun formatDateString(dateStr: String): String {
    return try {
        val millis = dateStr.toLongOrNull()
        if (millis != null) {
            val date = java.util.Date(millis)
            val sdf = java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.getDefault())
            sdf.format(date)
        } else {
            dateStr
        }
    } catch (e: Exception) {
        dateStr
    }
}
