package com.gaspar.rutas.admon.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gaspar.rutas.admon.data.AgrupacionEntity
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.sync.SessionManager
import com.gaspar.rutas.admon.sync.SyncManager
import kotlinx.coroutines.launch
import com.gaspar.rutas.admon.data.clearAllData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupProfileDialog(
    db: RutasAdmonDatabase,
    onDismissRequest: () -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val dao = db.rutasAdmonDao()
    val loggedInId = SessionManager.getLoggedInGroupId() ?: ""

    var group by remember { mutableStateOf<AgrupacionEntity?>(null) }
    var isEditMode by remember { mutableStateOf(false) }

    // Form inputs
    var nameInput by remember { mutableStateOf("") }
    var responsibleInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }

    // Dialog control
    var showPasswordChallenge by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var challengePasswordValue by remember { mutableStateOf("") }
    var challengeError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    
    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }

    // Load active group from SQLite
    LaunchedEffect(loggedInId) {
        if (loggedInId.isNotBlank()) {
            val localGroup = dao.getAgrupacionById(loggedInId)
            if (localGroup != null) {
                group = localGroup
                nameInput = localGroup.nombre
                responsibleInput = localGroup.responsable
                phoneInput = localGroup.telefono
                emailInput = localGroup.email
                passwordInput = localGroup.clave ?: ""
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Cabecera del diálogo con botón Cerrar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mi Agrupación",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Configuración de perfil y credenciales",
                            fontSize = 12.sp,
                            color = Color(0xFF90A490)
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (group != null) {
                    saveError?.let { err ->
                        Text(err, color = Color(0xFFFF5252), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Campos de Formulario
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DetailField(
                            label = "ID único de Agrupación",
                            value = loggedInId,
                            isEditable = false,
                            onValueChange = {}
                        )

                        DetailField(
                            label = "Nombre del Club / Agrupación",
                            value = nameInput,
                            isEditable = isEditMode && !isSaving,
                            onValueChange = { nameInput = it }
                        )

                        DetailField(
                            label = "Nombre del Responsable",
                            value = responsibleInput,
                            isEditable = isEditMode && !isSaving,
                            onValueChange = { responsibleInput = it }
                        )

                        DetailField(
                            label = "Teléfono de Contacto",
                            value = phoneInput,
                            isEditable = isEditMode && !isSaving,
                            onValueChange = { phoneInput = it }
                        )

                        DetailField(
                            label = "Correo Electrónico",
                            value = emailInput,
                            isEditable = isEditMode && !isSaving,
                            onValueChange = { emailInput = it }
                        )

                        DetailField(
                            label = "Contraseña de Acceso",
                            value = passwordInput,
                            isEditable = isEditMode && !isSaving,
                            isPassword = true,
                            onValueChange = { passwordInput = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Fila de botones de acciones al fondo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Botón Cerrar Sesión
                            OutlinedButton(
                                onClick = { showLogoutConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFFF5252))),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cerrar Sesión", fontSize = 13.sp)
                            }

                            // Botón Sincronizar Global
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isSyncing = true
                                        syncMessage = "Borrando caché local..."
                                        dao.clearAllData()
                                        syncMessage = "Sincronizando desde cero..."
                                        val result = SyncManager().syncAll(db) { progress ->
                                            syncMessage = progress
                                        }
                                        isSyncing = false
                                        syncMessage = if (result.isSuccess) "Sincronización completa" else "Error: ${result.exceptionOrNull()?.message}"
                                        
                                        // Reload active group to refresh UI
                                        group = dao.getAgrupacionById(loggedInId)
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sincronizar", fontSize = 13.sp)
                            }
                        }

                        // Acciones de edición
                        AnimatedContent(targetState = isEditMode) { editMode ->
                            if (editMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            nameInput = group!!.nombre
                                            responsibleInput = group!!.responsable
                                            phoneInput = group!!.telefono
                                            emailInput = group!!.email
                                            passwordInput = group!!.clave ?: ""
                                            isEditMode = false
                                            saveError = null
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Cancelar", fontSize = 13.sp)
                                    }

                                    Button(
                                        onClick = {
                                            if (nameInput.isBlank() || responsibleInput.isBlank() || phoneInput.isBlank() || emailInput.isBlank() || passwordInput.isBlank()) {
                                                saveError = "Todos los campos son obligatorios."
                                                return@Button
                                            }
                                            isSaving = true
                                            saveError = null
                                            scope.launch {
                                                val updated = group!!.copy(
                                                    nombre = nameInput.trim(),
                                                    responsable = responsibleInput.trim(),
                                                    telefono = phoneInput.trim(),
                                                    email = emailInput.trim(),
                                                    clave = passwordInput.trim()
                                                )
                                                val syncManager = SyncManager()
                                                val res = syncManager.uploadAgrupacion(updated)
                                                if (res.isSuccess) {
                                                    dao.insertAgrupacion(updated)
                                                    group = updated
                                                    isEditMode = false
                                                } else {
                                                    saveError = "Error al actualizar: ${res.exceptionOrNull()?.message}"
                                                }
                                                isSaving = false
                                            }
                                        },
                                        enabled = !isSaving,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.Black
                                        )
                                    ) {
                                        if (isSaving) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black)
                                        } else {
                                            Text("Guardar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        showPasswordChallenge = true
                                        challengePasswordValue = ""
                                        challengeError = null
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Modificar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                } else if (SessionManager.getAdminRole() == "O") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Sesión de Organizador Global",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Correo: ${SessionManager.getAdminEmail() ?: "Sin correo"}",
                            fontSize = 13.sp,
                            color = Color.LightGray
                        )
                        Text(
                            text = "Teléfono: ${SessionManager.getAdminPhone() ?: "Sin teléfono"}",
                            fontSize = 13.sp,
                            color = Color.LightGray
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { showLogoutConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF662222), contentColor = Color(0xFFFF8888)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ExitToApp, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cerrar Sesión")
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    // Dialogo de confirmación de contraseña para modificar
    if (showPasswordChallenge) {
        var challengePasswordVisible by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPasswordChallenge = false },
            title = { Text("Verificación de Seguridad") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Para modificar los datos de la agrupación, ingresa tu contraseña actual.",
                        fontSize = 14.sp,
                        color = Color(0xFFC0D0C0)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = challengePasswordValue,
                        onValueChange = { 
                            challengePasswordValue = it
                            challengeError = null
                        },
                        label = { Text("Contraseña actual") },
                        visualTransformation = if (challengePasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { challengePasswordVisible = !challengePasswordVisible }) {
                                Icon(
                                    imageVector = if (challengePasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    challengeError?.let { err ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = err, color = Color(0xFFFF5252), fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (challengePasswordValue == group?.clave) {
                            showPasswordChallenge = false
                            isEditMode = true
                        } else {
                            challengeError = "Contraseña incorrecta."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Confirmar", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordChallenge = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialogo de confirmación de Cerrar Sesión
    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Cerrar Sesión") },
            text = {
                Text("¿Estás seguro de que deseas cerrar sesión?\nSe borrarán todas las tablas locales y el historial sincronizado de este dispositivo y la aplicación se cerrará. Para ingresar de nuevo requerirás conexión a internet.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        scope.launch {
                            dao.clearAllData()
                            SessionManager.setLoggedInGroupId(null)
                            onLogout()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252), contentColor = Color.White)
                ) {
                    Text("Cerrar Sesión", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (syncMessage != null) {
        AlertDialog(
            onDismissRequest = { if (!isSyncing) syncMessage = null },
            title = { Text("Sincronización Global") },
            text = { Text(syncMessage!!) },
            confirmButton = {
                if (!isSyncing) {
                    TextButton(onClick = { syncMessage = null }) {
                        Text("OK")
                    }
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        )
    }
}

@Composable
fun DetailField(
    label: String,
    value: String,
    isEditable: Boolean,
    isPassword: Boolean = false,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))

        if (isEditable) {
            var isVisible by remember { mutableStateOf(false) }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = if (!isPassword || isVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = if (isPassword) {
                    {
                        IconButton(onClick = { isVisible = !isVisible }) {
                            Icon(
                                imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        } else {
            val displayValue = if (isPassword) "••••••••" else value
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F140F))
                    .border(1.dp, Color(0xFF1E281E), RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = displayValue,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}
