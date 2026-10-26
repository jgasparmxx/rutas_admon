import sys

file_path = "c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt"

with open(file_path, "r", encoding="utf-8") as f:
    content = f.read()

target1 = """                            Column(modifier = Modifier.padding(20.dp)) {
                                // Compute level dynamically if empty"""

replacement1 = """                            Column(modifier = Modifier.padding(20.dp)) {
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
                                            DetailItem(label = "Fecha Límite", value = conv.fechaLimiteRegistro?.let { formatTimeMillis(it) } ?: "N/A")
                                        }
                                    }
                                    
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                    
                                    if (conv.instrucciones.isNotBlank()) {
                                        Text("Detalles del evento", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val detailsText = com.gaspar.rutas.admon.util.htmlToWhatsAppMarkdown(conv.instrucciones)
                                        Text(
                                            text = detailsText,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                                    
                                    DetailItem(label = "Agrupación que Invita", value = conv.nombreAgrupacion.ifBlank { "No especificada" })
                                    DetailItem(label = "Punto de Reunión", value = conv.puntoReunion)
                                    DetailItem(label = "Enlace Google Maps", value = conv.linkGoogleMaps ?: "Ninguno")
                                    
                                    if (!conv.comentario.isNullOrBlank()) {
                                        DetailItem(label = "Costos del evento (Comentario)", value = conv.comentario)
                                    }
                                    if (conv.costo > 0.0) {
                                        DetailItem(label = "Costo Total", value = f"${conv.costo} MXN")
                                    }
                                    if (conv.cooperacionMinima > 0.0) {
                                        DetailItem(label = "Cooperación Mínima", value = f"${conv.cooperacionMinima} MXN")
                                    }
                                    
                                    DetailItem(label = "Teléfono de Coordinador", value = conv.telefono)
                                } else {
                                // Compute level dynamically if empty"""

target2 = """                                if (displayInstructions.isNotBlank()) {
                                    DetailItem(label = "Equipo e Instrucciones", value = displayInstructions)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))"""

replacement2 = """                                if (displayInstructions.isNotBlank()) {
                                    DetailItem(label = "Equipo e Instrucciones", value = displayInstructions)
                                }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))"""

content = content.replace(target1, replacement1.replace("f\"{conv.costo} MXN\"", "\"$$${conv.costo} MXN\"").replace("f\"{conv.cooperacionMinima} MXN\"", "\"$$${conv.cooperacionMinima} MXN\""))
content = content.replace(target2, replacement2)

with open(file_path, "w", encoding="utf-8") as f:
    f.write(content)

print("done")
