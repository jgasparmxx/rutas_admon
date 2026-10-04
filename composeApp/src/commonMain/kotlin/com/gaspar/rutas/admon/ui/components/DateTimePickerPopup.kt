package com.gaspar.rutas.admon.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphicalDateTimePicker(
    label: String,
    currentDateMillis: Long?,
    onDateSelected: (Long) -> Unit,
    minDateMillis: Long? = null,
    maxDateMillis: Long? = null,
    errorMessage: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }

    // Etiqueta con botón (Row clickable)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        
        OutlinedCard(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Calendario",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentDateMillis != null && currentDateMillis > 0) {
                        formatDateFriendly(currentDateMillis)
                    } else {
                        "Asignar fecha y hora"
                    },
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }

    if (showDialog) {
        // Usamos nuestro propio dialog para Fecha y luego Hora
        var step by remember { mutableStateOf(1) } // 1 = Fecha, 2 = Hora
        
        // Inicializar con la fecha actual si existe, sino ahora
        val initialMillis = if (currentDateMillis != null && currentDateMillis > 0) currentDateMillis else System.currentTimeMillis()
        
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis
        )
        
        val currentCal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(if (step == 1) "Seleccionar Fecha" else "Seleccionar Hora", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (step == 1) {
                        DatePicker(
                            state = datePickerState,
                            showModeToggle = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Spacer(modifier = Modifier.height(16.dp))
                        TimePicker(
                            state = timePickerState,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (step == 1) {
                            step = 2
                        } else {
                            val selectedDateMillis = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                            
                            val calDate = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            val finalCal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, calDate.get(Calendar.YEAR))
                                set(Calendar.MONTH, calDate.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, calDate.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                                set(Calendar.MINUTE, timePickerState.minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            
                            onDateSelected(finalCal.timeInMillis)
                            showDialog = false
                        }
                    }
                ) {
                    Text(if (step == 1) "Siguiente" else "Aceptar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (step == 2) {
                            step = 1
                        } else {
                            showDialog = false
                        }
                    }
                ) {
                    Text(if (step == 2) "Atrás" else "Cancelar")
                }
            }
        )
    }
}

fun formatDateFriendly(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    
    val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val monthNames = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
    val month = monthNames[cal.get(Calendar.MONTH)]
    val year = cal.get(Calendar.YEAR)
    val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
    
    return "$day $month $year - $hour:$minute hrs"
}
