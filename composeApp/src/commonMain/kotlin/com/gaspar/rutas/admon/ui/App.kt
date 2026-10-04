package com.gaspar.rutas.admon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.RequisitosSenderismoEntity
import com.gaspar.rutas.admon.sync.SessionManager
import com.gaspar.rutas.admon.ui.screens.*
import rutas_admon.composeapp.generated.resources.Res
import rutas_admon.composeapp.generated.resources.tekins_icon
import kotlinx.coroutines.launch

enum class AppTab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HIKERS("Senderistas", Icons.Default.DirectionsWalk),
    ROUTES("Rutas", Icons.Default.Map),
    CONVOCATIONS("Convocatorias", Icons.Default.Event),
    CRM("Estadísticas", Icons.Default.Analytics)
}

@Composable
fun App(
    db: RutasAdmonDatabase,
    onTitleChanged: (String) -> Unit = {},
    onExitApp: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var loggedInGroupId by remember { mutableStateOf(SessionManager.getLoggedInGroupId()) }
    var groupName by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }

    LaunchedEffect(loggedInGroupId) {
        if (loggedInGroupId != null) {
            val group = db.rutasAdmonDao().getAgrupacionById(loggedInGroupId!!)
            if (group != null) {
                groupName = group.nombre
                onTitleChanged("Tekins - ${group.nombre}")

                // Background transparent sync check
                scope.launch {
                    try {
                        val localMax = db.rutasAdmonDao().getMaxFupdate() ?: 0L
                        val syncManager = com.gaspar.rutas.admon.sync.SyncManager()
                        val remoteMaxResult = syncManager.getRemoteMaxFupdate()
                        if (remoteMaxResult.isSuccess) {
                            val remoteMax = remoteMaxResult.getOrNull() ?: 0L
                            if (remoteMax > localMax) {
                                // Realizar sincronización transparente en segundo plano
                                syncManager.syncAll(db) {}
                            }
                        }
                    } catch (e: Exception) {
                        // Ignorar fallos de sincronización en segundo plano
                    }
                }
            } else if (SessionManager.getAdminRole() == "O") {
                groupName = "Organizador Global"
                onTitleChanged("Tekins - Organizador Global")
                scope.launch {
                    try {
                        val syncManager = com.gaspar.rutas.admon.sync.SyncManager()
                        syncManager.syncAll(db) {}
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            } else {
                // If database was cleared, reset session
                SessionManager.setLoggedInGroupId(null)
                loggedInGroupId = null
                groupName = ""
                onTitleChanged("Tekins Senderismo Admon")
            }
        } else {
            groupName = ""
            onTitleChanged("Tekins Senderismo Admon")
        }
    }

    LaunchedEffect(Unit) {
        val rDao = db.rutasAdmonDao()
        try {
            if (rDao.getRequisitosCount() != 4 || rDao.getEquipoRequeridoPorNivel("NIVEL_DIOS") == null) {
                rDao.clearRequisitos()
                
                rDao.insertRequisito(RequisitosSenderismoEntity(
                    nivelCodigo = "PRINCIPIANTE",
                    nivelNombre = "Principiante",
                    descripcionTerreno = "Es fácil, hasta mi abuelita en pantuflas lo haría.",
                    equipoRequerido = """CALZADO Y VESTIMENTA:
- Tenis deportivos con buena suela (no lisa) o tenis/botas de senderismo amoldados.
- Ropa cómoda y transpirable (evitar mezclilla).
- Gorra o sombrero para protección solar.

HIDRATACIÓN:
- 1.5 a 2 Litros de agua o electrolitos.

ALIMENTACIÓN:
• Comida de marcha (durante el camino):
  - Frutos secos, barras de cereal, fruta fresca (plátano, manzana) o deshidratada.
• Comida intermedia / Lunch (descanso principal):
  - Sándwich, lonche ligero, wrap o ensalada fría fácil de transportar.

EQUIPO BÁSICO Y SEGURIDAD:
- Mochila ligera de dos tirantes (para mantener las manos libres).
- Bloqueador solar y lentes de sol.
- Bolsa para basura (Principio de No Dejar Rastro).
- Identificación y dinero en efectivo."""
                ))

                rDao.insertRequisito(RequisitosSenderismoEntity(
                    nivelCodigo = "INTERMEDIO",
                    nivelNombre = "Intermedio",
                    descripcionTerreno = "Tienes que entrenar, mi chavo, para poder terminarla.",
                    equipoRequerido = """CALZADO Y VESTIMENTA:
- Botas o tenis de senderismo (trail running) con excelente tracción y soporte.
- Sistema de capas: Playera sintética transpirable + sudadera/rompevientos + chamarra ligera.
- Calcetines de repuesto (por si hay humedad o agua en el camino).
- Gorra, sombrero y lentes de sol.

HIDRATACIÓN:
- Mínimo 2.5 a 3 Litros de agua y/o suero oral.

ALIMENTACIÓN:
• Comida de marcha (durante el camino):
  - Gomitas de glucosa, frutos secos, barras energéticas, chocolates o fruta seca.
• Comida intermedia / Lunch (descanso principal):
  - Comida sustanciosa pero ligera: baguette de carnes frías, ensalada de atún con pasta o torta bien empacada.

EQUIPO BÁSICO Y SEGURIDAD:
- Mochila de senderismo (20 a 30 Litros).
- Bastones de senderismo (muy recomendados para proteger rodillas).
- Bloqueador solar y repelente de insectos.
- Lámpara frontal o de mano con baterías cargadas (por prevención).
- Botiquín básico de primeros auxilios.
- Bolsa para basura personal."""
                ))

                rDao.insertRequisito(RequisitosSenderismoEntity(
                    nivelCodigo = "EXPERTO",
                    nivelNombre = "Experto",
                    descripcionTerreno = "Lleva suficiente agua y despídete de tus rodillas por una semana.",
                    equipoRequerido = """CALZADO Y VESTIMENTA:
- Botas técnicas de montaña/senderismo, previamente amoldadas y con buen agarre.
- Ropa técnica por capas (térmica, capa aislante e impermeable de alta resistencia).
- Ropa seca de cambio guardada en bolsa hermética.
- Guantes ligeros y cuello multifuncional (buff).

HIDRATACIÓN:
- Mínimo 3.5 a 4 Litros (o sistema de filtración/pastillas purificadoras si hay fuentes de agua).

ALIMENTACIÓN:
• Comida de marcha (alta densidad calórica en ruta):
  - Geles energéticos, frutos secos con semillas, chocolates, semillas saladas (para reponer sodio).
• Comida intermedia / Lunch (descanso principal):
  - Comida rica en carbohidratos complejos y proteínas (ej. pasta preparada, arroz con vegetales/pollo, burritos).

EQUIPO BÁSICO Y SEGURIDAD OBLIGATORIO:
- Mochila técnica de montaña con soporte lumbar.
- Bastones de senderismo técnicos.
- Lámpara frontal potente + baterías/batería externa de repuesto.
- Manta térmica de emergencia y silbato.
- Botiquín personal completo + medicamentos específicos.
- Mapa offline de la ruta descargado en GPS/App móvil + Powerbank.
- Bolsa para basura personal."""
                ))

                rDao.insertRequisito(RequisitosSenderismoEntity(
                    nivelCodigo = "NIVEL_DIOS",
                    nivelNombre = "Nivel Dios",
                    descripcionTerreno = "Sólo para cabritos monteses y semidioses del Olimpo. ¡Buena suerte!",
                    equipoRequerido = """CALZADO Y VESTIMENTA:
- Botas técnicas de montaña de caña alta, impermeables y con suela de alto agarre.
- Sistema de capas profesional: térmica merino, capa de aislamiento de plumón/sintético, y capa impermeable de alta resistencia.
- Ropa de repuesto completa en bolsa estanca.
- Guantes térmicos + cortaviento, buff de lana y gorro térmico.

HIDRATACIÓN:
- Mínimo 4 a 5 Litros (obligatorio sistema de filtración rápida de agua o pastillas purificadoras).

ALIMENTACIÓN EXTREMA:
- Ración de marcha de alta densidad calórica para esfuerzo prolongado (geles, gomitas, barras energéticas premium, frutos secos salados, electrolitos).
- Comida fuerte deshidratada o de preparación rápida de alto contenido calórico y proteico.

EQUIPO DE SEGURIDAD Y SUPERVIVENCIA CRÍTICO:
- Mochila de expedición técnica con ajuste ergonómico avanzado.
- Dispositivo de comunicación satelital o radio VHF.
- Bastones de senderismo técnicos.
- Lámpara frontal potente (+300 lúmenes) + baterías de repuesto + linterna secundaria.
- Manta térmica de emergencia aluminizada pesada o vivac (bivy bag).
- Silbato de rescate de alto decibelio.
- Botiquín de trauma completo (vendajes, gasas hemostáticas, analgésicos fuertes, etc.).
- GPS de montaña dedicado con mapas cartográficos y rutas offline + Powerbank de gran capacidad (+20,000 mAh).
- Navaja multiusos, encendedor/pedernal y manta reflectante.
- Bolsa para basura personal (Principio de No Dejar Rastro)."""
                ))
            }
        } catch (e: Exception) {
            // ignore database compile-related issues during initial build
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF9ECB9E), // Brighter, more readable Sage Green
            onPrimary = Color(0xFF0A0E0A),
            secondary = Color(0xFFC0D2C0), // Soft Slate Sage
            onSecondary = Color(0xFF0A0E0A),
            background = Color(0xFF0D0F0D), // Deeper dark background for contrast
            onBackground = Color(0xFFE9F1E9),
            surface = Color(0xFF171E17), // Lighter surface card
            onSurface = Color(0xFFDCE6DC),
            outline = Color(0xFF222C22)
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (loggedInGroupId == null) {
                LoginScreen(
                    db = db,
                    onLoginSuccess = { groupId ->
                        loggedInGroupId = groupId
                    }
                )
            } else {
                var currentTab by remember { mutableStateOf(AppTab.HIKERS) }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Cabecera superior delgada (reemplaza barra lateral)
                    TopHeaderBar(
                        currentTab = currentTab,
                        groupName = groupName,
                        onTabSelected = { currentTab = it },
                        onAboutClicked = { showProfileDialog = true },
                        onSyncClicked = { showSyncDialog = true }
                    )

                    // Contenido de la Pantalla Activa
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(16.dp)
                    ) {
                        when (currentTab) {
                            AppTab.HIKERS -> HikersScreen(db)
                            AppTab.ROUTES -> RoutesScreen(db)
                            AppTab.CONVOCATIONS -> ConvocationsScreen(db)
                            AppTab.CRM -> CrmScreen(db, loggedInGroupId!!)
                        }
                    }
                }
            }
        }
    }

    // Diálogo flotante con datos de la agrupación
    if (showProfileDialog) {
        GroupProfileDialog(
            db = db,
            onDismissRequest = {
                showProfileDialog = false
                scope.launch {
                    val group = db.rutasAdmonDao().getAgrupacionById(loggedInGroupId ?: "")
                    if (group != null) {
                        groupName = group.nombre
                        onTitleChanged("Tekins - ${group.nombre}")
                    }
                }
            },
            onLogout = {
                showProfileDialog = false
                loggedInGroupId = null
                onExitApp()
            }
        )
    }

    // Diálogo de Sincronización con Logs en vivo
    if (showSyncDialog) {
        SyncProgressDialog(
            db = db,
            onDismissRequest = { showSyncDialog = false }
        )
    }
}

@Composable
fun TopHeaderBar(
    currentTab: AppTab,
    groupName: String,
    onTabSelected: (AppTab) -> Unit,
    onAboutClicked: () -> Unit,
    onSyncClicked: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isCompact = maxWidth < 780.dp
            val isVeryCompact = maxWidth < 620.dp
            val horizontalPadding = if (isVeryCompact) 8.dp else if (isCompact) 12.dp else 20.dp

            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Izquierda: Logo y Nombre de Agrupación (con indicador de estado embebido)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        androidx.compose.foundation.Image(
                            painter = org.jetbrains.compose.resources.painterResource(Res.drawable.tekins_icon),
                            contentDescription = "Logo",
                            modifier = Modifier.size(if (isCompact) 22.dp else 26.dp)
                        )
                        // Sutil punto indicador de estado Local
                        Box(
                            modifier = Modifier
                                .size(if (isCompact) 6.dp else 7.dp)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .border(1.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(3.5.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(if (isVeryCompact) 6.dp else 10.dp))
                    Column {
                        Text(
                            text = if (groupName.isNotBlank()) groupName else "Senderismo",
                            fontSize = if (isVeryCompact) 12.sp else if (isCompact) 14.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (isVeryCompact) 90.dp else if (isCompact) 130.dp else 220.dp)
                        )
                        Text(
                            text = "TEKINS",
                            fontSize = if (isCompact) 9.sp else 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Centro: Pestañas de Navegación horizontales
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isVeryCompact) 2.dp else if (isCompact) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.values().forEach { tab ->
                        val isSelected = currentTab == tab
                        val bg = if (isSelected) Color(0xFF222B22) else Color.Transparent
                        val tint = if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFF9EABA0)

                        val tabLabel = when {
                            isVeryCompact -> ""
                            isCompact -> when(tab) {
                                AppTab.HIKERS -> "Senderistas"
                                AppTab.ROUTES -> "Rutas"
                                AppTab.CONVOCATIONS -> "Convoc."
                                AppTab.CRM -> "Estadíst."
                            }
                            else -> tab.title
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .clickable { onTabSelected(tab) }
                                .padding(
                                    horizontal = if (isVeryCompact) 8.dp else if (isCompact) 8.dp else 14.dp,
                                    vertical = if (isCompact) 6.dp else 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = tint,
                                modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                            )
                            if (tabLabel.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 8.dp))
                                Text(
                                    text = tabLabel,
                                    color = tint,
                                    fontSize = if (isCompact) 12.sp else 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Derecha: Quick Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Botón Sincronizar Global
                    IconButton(
                        onClick = onSyncClicked,
                        modifier = Modifier
                            .size(if (isCompact) 32.dp else 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF222B22))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Actualizar de Servidor",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    }

                    // Botón Mi Agrupación
                    IconButton(
                        onClick = onAboutClicked,
                        modifier = Modifier
                            .size(if (isCompact) 32.dp else 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF222B22))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Mi Agrupación",
                            tint = Color(0xFF9EABA0),
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SyncProgressDialog(
    db: RutasAdmonDatabase,
    onDismissRequest: () -> Unit
) {
    var logs by remember { mutableStateOf("Conectando con servidor remoto...\n") }
    var isDone by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val syncManager = com.gaspar.rutas.admon.sync.SyncManager()
        val result = syncManager.syncAll(db) { log ->
            logs += "$log\n"
        }
        if (result.isSuccess) {
            logs += "\n[ÉXITO] Sincronización realizada correctamente."
        } else {
            error = result.exceptionOrNull()?.message
            logs += "\n[ERROR] Falló la sincronización."
        }
        isDone = true
    }

    Dialog(onDismissRequest = { if (isDone) onDismissRequest() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .heightIn(max = 480.dp)
                .clip(RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Sincronizando con la Nube",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .padding(12.dp)
                ) {
                    val scrollState = rememberScrollState()
                    LaunchedEffect(logs) {
                        scrollState.scrollTo(scrollState.maxValue)
                    }
                    Text(
                        text = logs,
                        color = Color(0xFF00FF66),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
                    )
                }

                if (error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Error: $error",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismissRequest,
                        enabled = isDone,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Cerrar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
