package com.gaspar.rutas.admon.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import rutas_admon.composeapp.generated.resources.Res
import rutas_admon.composeapp.generated.resources.logo_senderismo
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaspar.rutas.admon.data.AgrupacionEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.data.SenderistaEntity
import com.gaspar.rutas.admon.sync.SessionManager
import com.gaspar.rutas.admon.sync.SyncManager
import kotlinx.coroutines.launch

sealed class LoginStep {
    object EnterCredentials : LoginStep()
    class SyncingData(val groupId: String) : LoginStep()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    db: RutasAdmonDatabase,
    onLoginSuccess: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val dao = db.rutasAdmonDao()

    var currentStep by remember { mutableStateOf<LoginStep>(LoginStep.EnterCredentials) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Parámetro de aplicación: ID de agrupación para esta instalación (ejemplo: 'MH')
    var appGroupId by remember { mutableStateOf(SessionManager.getAppGroupId() ?: "") }
    var showAppGroupConfigDialog by remember { mutableStateOf(SessionManager.getAppGroupId().isNullOrBlank()) }
    var appGroupInput by remember { mutableStateOf(SessionManager.getAppGroupId() ?: "MH") }
    var isValidatingGroup by remember { mutableStateOf(false) }
    var groupValidationError by remember { mutableStateOf<String?>(null) }

    // Credentials screen inputs
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Sync progress logs
    var syncLogs by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF101410),
                        Color(0xFF070B07)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val screenWidth = maxWidth
            val screenHeight = maxHeight
            val isLandscape = screenWidth > screenHeight
            val isCompactWidth = screenWidth < 820.dp
            val isShortHeight = screenHeight < 540.dp

            val logoSize = when {
                !isLandscape -> minOf(160.dp, screenHeight * 0.22f)
                isShortHeight -> minOf(120.dp, screenHeight * 0.35f)
                isCompactWidth -> minOf(170.dp, screenHeight * 0.40f)
                else -> 260.dp
            }

            val cardWidth = when {
                !isLandscape -> minOf(440.dp, screenWidth * 0.92f)
                isCompactWidth -> minOf(380.dp, screenWidth * 0.54f)
                else -> 430.dp
            }

            val endPaddingLogo = when {
                !isLandscape -> 0.dp
                isCompactWidth -> 20.dp
                else -> 48.dp
            }

            val outerPadding = when {
                isShortHeight || isCompactWidth -> 12.dp
                else -> 24.dp
            }

            val cardInnerPadding = when {
                isShortHeight -> 16.dp
                isCompactWidth -> 20.dp
                else -> 28.dp
            }

            val formCard = @Composable {
                Card(
                    modifier = Modifier.width(cardWidth),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(cardInnerPadding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    AnimatedContent(targetState = currentStep) { step ->
                        when (step) {
                            is LoginStep.EnterCredentials -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Iniciar Sesión",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Ingresa tu correo y los últimos 4 dígitos de tu teléfono registrado.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF90A490),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Indicador de ID de agrupación configurado en parámetros
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                appGroupInput = if (appGroupId.isNotBlank()) appGroupId else "MH"
                                                groupValidationError = null
                                                showAppGroupConfigDialog = true
                                            },
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Instalación Agrupación: ",
                                                    fontSize = 12.sp,
                                                    color = Color.LightGray
                                                )
                                                Text(
                                                    text = if (appGroupId.isNotBlank()) appGroupId else "No configurada (clic para configurar)",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (appGroupId.isNotBlank()) MaterialTheme.colorScheme.primary else Color(0xFFFFB74D)
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Configurar ID",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Campo 1: Correo del senderista
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { 
                                            emailInput = it
                                            errorMessage = null
                                        },
                                        label = { Text("Correo del Senderista") },
                                        placeholder = { Text("ej. usuario@correo.com") },
                                        leadingIcon = { Icon(Icons.Default.Email, null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !isLoading
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Campo 2: Contraseña (últimos 4 dígitos del teléfono o contraseña de acceso)
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { 
                                            passwordInput = it
                                            errorMessage = null
                                        },
                                        label = { Text("Contraseña") },
                                        placeholder = { Text("Últimos 4 dígitos o contraseña") },
                                        leadingIcon = { Icon(Icons.Default.Lock, null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        // Permitir teclado de contraseña alfanumérico para poder escribir pass "jgr"
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !isLoading
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Button(
                                        onClick = {
                                            val cleanEmail = emailInput.trim().lowercase()
                                            val cleanPassword = passwordInput.trim()

                                            if (cleanEmail.isBlank()) {
                                                errorMessage = "Por favor ingresa tu correo electrónico."
                                                return@Button
                                            }
                                            if (cleanPassword.isBlank()) {
                                                errorMessage = "Por favor ingresa tu contraseña."
                                                return@Button
                                            }

                                            // ========================================================================================
                                            // TODO: QUITAR EN PRODUCCION - MODO DEMO / OFFLINE TEMPORAL
                                            // Permite iniciar sesión sin señal / sin internet para la demostración en tablet.
                                            // Credenciales de prueba: Usuario: "jgr"  |  Contraseña: "jgr"
                                            // ========================================================================================
                                            if (cleanEmail == "jgr" && cleanPassword == "jgr") {
                                                isLoading = true
                                                errorMessage = null

                                                scope.launch {
                                                    try {
                                                        // Determinar agrupación objetivo (existente en BD o la configurada o "MH")
                                                        val existingGroups = dao.getAllAgrupaciones()
                                                        val targetGroupId = when {
                                                            appGroupId.isNotBlank() -> appGroupId.trim()
                                                            SessionManager.getAppGroupId()?.isNotBlank() == true -> SessionManager.getAppGroupId()!!.trim()
                                                            existingGroups.isNotEmpty() -> existingGroups.first().idAgrupacion
                                                            else -> "MH"
                                                        }

                                                        // Asegurar que exista la agrupación en SQLite (Room) local para evitar errores de consulta
                                                        var group = dao.getAgrupacionById(targetGroupId)
                                                        if (group == null) {
                                                            group = AgrupacionEntity(
                                                                idAgrupacion = targetGroupId,
                                                                nombre = if (existingGroups.isNotEmpty()) existingGroups.first().nombre else "Senderismo $targetGroupId",
                                                                responsable = "Administrador JGR (Offline)",
                                                                email = "jgr@rutas.com",
                                                                telefono = "1234567890",
                                                                clave = "jgr,jgr@rutas.com",
                                                                fechaCreacion = ""
                                                            )
                                                            dao.insertAgrupacion(group)
                                                        }

                                                        // Asegurar que exista el senderista localmente en SQLite (Room)
                                                        var senderista = dao.getSenderistaByEmail("jgr@rutas.com") ?: dao.getSenderistaByEmail("jgr")
                                                        if (senderista == null) {
                                                            senderista = SenderistaEntity(
                                                                email = "jgr@rutas.com",
                                                                nombre = "Administrador JGR",
                                                                telefono = "1234567890",
                                                                rol = "A",
                                                                sexo = "M",
                                                                fechaNacimiento = "01/01/1980",
                                                                aQuienesAvisar = "Contacto Administrador",
                                                                aQuienAvisarTelefono1 = "1234567890",
                                                                tipoSangre = "O+",
                                                                idAgrupacion = targetGroupId
                                                            )
                                                            dao.insertSenderista(senderista)
                                                        }

                                                        // Configurar sesión activa para App.kt
                                                        SessionManager.setAppGroupId(targetGroupId)
                                                        SessionManager.setLoggedInGroupId(targetGroupId)
                                                        SessionManager.setAdminEmail("jgr@rutas.com")
                                                        SessionManager.setAdminPhone("1234567890")
                                                        SessionManager.setAdminRole("A")

                                                        isLoading = false
                                                        // Acceso directo a la aplicación sin sincronización de red
                                                        onLoginSuccess(targetGroupId)
                                                    } catch (e: Throwable) {
                                                        isLoading = false
                                                        errorMessage = "Error al iniciar sesión offline: ${e.message ?: e.toString()}"
                                                    }
                                                }
                                                return@Button
                                            }
                                            // ========================================================================================

                                            if (appGroupId.isBlank()) {
                                                errorMessage = "Debes configurar y validar el ID de agrupación de la instalación primero."
                                                showAppGroupConfigDialog = true
                                                return@Button
                                            }

                                            isLoading = true
                                            errorMessage = null

                                            scope.launch {
                                                try {
                                                    val syncManager = SyncManager()

                                                    // 1. Buscar senderista en la nube o en caché local
                                                    var senderista: SenderistaEntity? = null
                                                    val fetchResult = syncManager.fetchSenderistaFromCloud(cleanEmail)
                                                    if (fetchResult.isSuccess) {
                                                        senderista = fetchResult.getOrNull()
                                                    }

                                                    if (senderista == null) {
                                                        senderista = dao.getSenderistaByEmail(cleanEmail)
                                                    }

                                                    if (senderista == null) {
                                                        isLoading = false
                                                        errorMessage = "El correo no está registrado como senderista."
                                                        return@launch
                                                    }

                                                    // 2. Validar contraseña: son los últimos 4 dígitos del teléfono
                                                    val phoneDigits = senderista.telefono.filter { it.isDigit() }
                                                    val phoneLast4 = if (phoneDigits.length >= 4) phoneDigits.takeLast(4) else phoneDigits
                                                    val rawLast4 = senderista.telefono.trim().takeLast(4)
                                                    if (cleanPassword != phoneLast4 && cleanPassword != rawLast4) {
                                                        isLoading = false
                                                        errorMessage = "Contraseña incorrecta (deben ser los últimos 4 dígitos del teléfono registrado)."
                                                        return@launch
                                                    }

                                                    // 3. Validar Rol: solo 'A' y 'O' tienen acceso
                                                    val role = senderista.rol.trim().uppercase()
                                                    if (role != "A" && role != "O") {
                                                        isLoading = false
                                                        errorMessage = "Acceso no autorizado. Tu rol actual ('$role') no tiene permisos de administración."
                                                        return@launch
                                                    }

                                                    val installedId = SessionManager.getAppGroupId()?.trim()?.ifBlank { null } ?: appGroupId.trim()
                                                    if (installedId.isBlank()) {
                                                        isLoading = false
                                                        errorMessage = "Debes configurar y validar el ID de agrupación de la instalación primero."
                                                        showAppGroupConfigDialog = true
                                                        return@launch
                                                    }

                                                    if (role == "A") {
                                                        // Regla Rol 'A':
                                                        // Validar que el id de agrupación del senderista coincida con el id de agrupación en parámetros
                                                        val senderistaGroupId = senderista.idAgrupacion?.trim() ?: ""
                                                        if (senderistaGroupId.isBlank()) {
                                                            isLoading = false
                                                            errorMessage = "El senderista no tiene una agrupación asignada."
                                                            return@launch
                                                        }

                                                        if (!senderistaGroupId.equals(installedId.trim(), ignoreCase = true)) {
                                                            isLoading = false
                                                            errorMessage = "Acceso denegado. Esta aplicación está configurada para la agrupación '$installedId' y tu usuario pertenece a '${if (senderistaGroupId.isEmpty()) "ninguna" else senderistaGroupId}'."
                                                            return@launch
                                                        }

                                                        // Validar existencia de la agrupación
                                                        var group: AgrupacionEntity? = null
                                                        val groupResult = syncManager.getRemoteGroup(installedId.trim())
                                                        if (groupResult.isSuccess) {
                                                            group = groupResult.getOrNull()
                                                        }
                                                        if (group == null) {
                                                            group = dao.getAgrupacionById(installedId.trim())
                                                        }

                                                        if (group == null) {
                                                            isLoading = false
                                                            errorMessage = "No se encontró la agrupación '$installedId' en el servidor ni localmente."
                                                            return@launch
                                                        }

                                                        // Candado extra: ver en el campo clave de la agrupación que exista el email del senderista
                                                        val clave = group.clave ?: ""
                                                        val emailExistsInClave = clave.split(",", ";", " ", "\n").any {
                                                            it.trim().equals(senderista.email.trim(), ignoreCase = true)
                                                        } || clave.contains(senderista.email.trim(), ignoreCase = true)

                                                        if (!emailExistsInClave) {
                                                            isLoading = false
                                                            errorMessage = "El correo del senderista no está autorizado en la clave de la agrupación '$installedId'."
                                                            return@launch
                                                        }

                                                        // 1. Guardar agrupación local PRIMERO (para satisfacer la foreign key en SQLite)
                                                        dao.insertAgrupacion(group)

                                                        // 2. Guardar senderista localmente DESPUÉS de la agrupación
                                                        dao.insertSenderista(senderista)

                                                        // Establecer sesión
                                                        SessionManager.setLoggedInGroupId(group.idAgrupacion)
                                                        SessionManager.setAdminEmail(senderista.email)
                                                        SessionManager.setAdminPhone(senderista.telefono)
                                                        SessionManager.setAdminRole("A")

                                                        // Pasar a sincronización inicial
                                                        currentStep = LoginStep.SyncingData(group.idAgrupacion)

                                                    } else {
                                                        // Regla Rol 'O':
                                                        // Para 'O' no se valida el ID de agrupación ni la clave
                                                        val targetGroupId = senderista.idAgrupacion?.trim()?.ifBlank { null } ?: installedId.trim()

                                                        if (targetGroupId.isNotBlank()) {
                                                            val groupResult = syncManager.getRemoteGroup(targetGroupId)
                                                            if (groupResult.isSuccess && groupResult.getOrNull() != null) {
                                                                dao.insertAgrupacion(groupResult.getOrNull()!!)
                                                            } else {
                                                                val localGroup = dao.getAgrupacionById(targetGroupId)
                                                                if (localGroup == null) {
                                                                    dao.insertAgrupacion(
                                                                        AgrupacionEntity(
                                                                            idAgrupacion = targetGroupId,
                                                                            nombre = targetGroupId,
                                                                            responsable = senderista.nombre,
                                                                            telefono = senderista.telefono,
                                                                            email = senderista.email
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        // Guardar senderista localmente
                                                        dao.insertSenderista(senderista)

                                                        SessionManager.setLoggedInGroupId(targetGroupId)
                                                        SessionManager.setAdminEmail(senderista.email)
                                                        SessionManager.setAdminPhone(senderista.telefono)
                                                        SessionManager.setAdminRole("O")

                                                        currentStep = LoginStep.SyncingData(targetGroupId)
                                                    }
                                                } catch (e: Throwable) {
                                                    isLoading = false
                                                    errorMessage = "Error Inesperado: ${e.message ?: e.toString()}"
                                                    e.printStackTrace()
                                                }
                                            }
                                        },
                                        enabled = !isLoading,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                                        } else {
                                            Text("Ingresar", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // ========================================================================================
                                    // TODO: QUITAR EN PRODUCCION - BOTON ACCESO RAPIDO MODO DEMO OFFLINE (jgr / jgr)
                                    // ========================================================================================
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = {
                                            emailInput = "jgr"
                                            passwordInput = "jgr"
                                        },
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF2E7D32)),
                                        enabled = !isLoading
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OfflinePin,
                                            contentDescription = null,
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Auto-Llenar Modo Offline (jgr / jgr)",
                                            fontSize = 12.sp,
                                            color = Color(0xFF2E7D32),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    // ========================================================================================
                                }
                            }

                            is LoginStep.SyncingData -> {
                                var syncFailed by remember { mutableStateOf(false) }

                                LaunchedEffect(Unit) {
                                    syncLogs = "Iniciando descarga y sincronización de datos...\n"
                                    val syncManager = SyncManager()
                                    val syncRes = syncManager.syncAll(db) { log ->
                                        syncLogs += "$log\n"
                                    }
                                    if (syncRes.isSuccess) {
                                        syncLogs += "\n[CORRECTO] Configuración inicial completada."
                                        isLoading = false
                                        onLoginSuccess(step.groupId)
                                    } else {
                                        syncLogs += "\n[ERROR] Falló la descarga: ${syncRes.exceptionOrNull()?.message}"
                                        syncLogs += "\nPuedes reintentar o entrar a la aplicación directamente."
                                        syncFailed = true
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Descargando información...",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black)
                                            .padding(12.dp)
                                    ) {
                                        val scrollState = rememberScrollState()
                                        LaunchedEffect(syncLogs) {
                                            scrollState.scrollTo(scrollState.maxValue)
                                        }
                                        Text(
                                            text = syncLogs,
                                            color = Color(0xFF00FF66),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(20.dp))

                                    if (syncFailed) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    syncFailed = false
                                                    currentStep = LoginStep.SyncingData(step.groupId)
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Reintentar")
                                            }

                                            Button(
                                                onClick = {
                                                    onLoginSuccess(step.groupId)
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.Black)
                                            ) {
                                                Text("Entrar de todos modos")
                                            }
                                        }
                                    } else {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    errorMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = msg,
                            color = Color(0xFFFF5252),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(outerPadding)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Columna Izquierda: Logo y Copyright
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(end = endPaddingLogo)
                    ) {
                        Image(
                            painter = org.jetbrains.compose.resources.painterResource(Res.drawable.logo_senderismo),
                            contentDescription = "Logo Senderismo con Amigos",
                            modifier = Modifier.size(logoSize)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "© tekins s.a.",
                            fontSize = if (isCompactWidth) 10.sp else 12.sp,
                            color = Color.LightGray,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Columna Derecha: Formulario
                    formCard()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(outerPadding)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = org.jetbrains.compose.resources.painterResource(Res.drawable.logo_senderismo),
                        contentDescription = "Logo Senderismo con Amigos",
                        modifier = Modifier.size(logoSize)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "© tekins s.a.",
                        fontSize = 11.sp,
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    formCard()
                }
            }
        }

        // Diálogo para configurar y VALIDAR el ID de Agrupación de la instalación
        if (showAppGroupConfigDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (!isValidatingGroup && appGroupId.isNotBlank()) {
                        showAppGroupConfigDialog = false
                    }
                },
                modifier = Modifier.widthIn(max = 480.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        if (appGroupId.isBlank()) "Configuración de Instalación" else "Modificar ID de Agrupación",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "En el momento de instalación se requiere el ID de la agrupación asignada a esta aplicación (por ejemplo: MH).",
                            fontSize = 13.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "La aplicación validará que el ID exista en el sistema antes de guardarlo en los parámetros.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = appGroupInput,
                            onValueChange = {
                                appGroupInput = it.uppercase()
                                groupValidationError = null
                            },
                            label = { Text("ID de Agrupación (ej. MH)") },
                            placeholder = { Text("MH") },
                            singleLine = true,
                            enabled = !isValidatingGroup,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (isValidatingGroup) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Validando ID con el servidor...", fontSize = 12.sp, color = Color.LightGray)
                            }
                        }

                        groupValidationError?.let { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val cleanId = appGroupInput.trim().uppercase()
                            if (cleanId.isBlank()) {
                                groupValidationError = "Por favor ingresa un ID de agrupación (ej. MH)."
                                return@Button
                            }

                            isValidatingGroup = true
                            groupValidationError = null

                            scope.launch {
                                try {
                                    val syncManager = SyncManager()
                                    var group: AgrupacionEntity? = null

                                    val remoteRes = syncManager.getRemoteGroup(cleanId)
                                    if (remoteRes.isSuccess) {
                                        group = remoteRes.getOrNull()
                                    }
                                    if (group == null) {
                                        group = dao.getAgrupacionById(cleanId)
                                    }

                                    if (group != null) {
                                        dao.insertAgrupacion(group)
                                        SessionManager.setAppGroupId(group.idAgrupacion)
                                        appGroupId = group.idAgrupacion
                                        showAppGroupConfigDialog = false
                                        groupValidationError = null
                                    } else {
                                        groupValidationError = "El ID '$cleanId' no fue encontrado en el servidor. Verifica el identificador de la agrupación."
                                    }
                                } catch (e: Exception) {
                                    val localGroup = dao.getAgrupacionById(cleanId)
                                    if (localGroup != null) {
                                        SessionManager.setAppGroupId(localGroup.idAgrupacion)
                                        appGroupId = localGroup.idAgrupacion
                                        showAppGroupConfigDialog = false
                                        groupValidationError = null
                                    } else {
                                        // ========================================================================================
                                        // TODO: QUITAR EN PRODUCCION - MODO DEMO / OFFLINE TEMPORAL
                                        // Si no hay internet para validar el grupo en la nube, permitir guardar localmente para operar offline
                                        val fallbackGroup = AgrupacionEntity(
                                            idAgrupacion = cleanId,
                                            nombre = "Agrupación $cleanId (Offline)",
                                            responsable = "Administrador JGR",
                                            email = "jgr@rutas.com",
                                            telefono = "1234567890",
                                            clave = "jgr,jgr@rutas.com",
                                            fechaCreacion = ""
                                        )
                                        dao.insertAgrupacion(fallbackGroup)
                                        SessionManager.setAppGroupId(cleanId)
                                        appGroupId = cleanId
                                        showAppGroupConfigDialog = false
                                        groupValidationError = null
                                        // ========================================================================================
                                    }
                                } finally {
                                    isValidatingGroup = false
                                }
                            }
                        },
                        enabled = !isValidatingGroup && appGroupInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(if (isValidatingGroup) "Validando..." else "Validar y Guardar", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = if (!isValidatingGroup) {
                    {
                        TextButton(onClick = {
                            if (appGroupId.isBlank()) {
                                val fallback = if (appGroupInput.isNotBlank()) appGroupInput.trim() else "MH"
                                SessionManager.setAppGroupId(fallback)
                                appGroupId = fallback
                            }
                            showAppGroupConfigDialog = false
                            groupValidationError = null
                        }) {
                            Text("Cerrar / Continuar Offline")
                        }
                    }
                } else null
            )
        }
    }
}
