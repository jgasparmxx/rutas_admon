$filePath = 'c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt'
$lines = [System.IO.File]::ReadAllLines($filePath, [System.Text.Encoding]::UTF8)

$startIdx = 1143
$endIdx = 1191

$newLines = @(
    '                        val participantsState = produceState<List<com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity>>(initialValue = emptyList(), key1 = conv) {',
    '                            value = dao.getParticipantesForInvitacion(conv.idInvitacion)',
    '                        }',
    '                        val totalCooperacion = participantsState.value.sumOf { it.cooperacion }',
    '',
    '                        val msg = if (isEvent) {',
    '                            val avanceStr = if (conv.costo > 0.0) {',
    '                                val avancePct = (totalCooperacion / conv.costo) * 100',
    '                                "\navance ${String.format(java.util.Locale.US, `"%.1f`", totalCooperacion)} / ${String.format(java.util.Locale.US, `"%.1f`", conv.costo)} > ${String.format(java.util.Locale.US, `"%.1f`", avancePct)} %"',
    '                            } else ""',
    '                            """',
    '${conv.idRuta}',
    'salida : $departureStr',
    'detalle',
    '$instructionsText',
    'Punto de reunion',
    '${conv.puntoReunion}',
    'mapa',
    '$cleanMapsLink',
    'Costos e Informacion adicional',
    '${conv.comentario ?: ""}',
    'cooperacion : ${conv.cooperacionMinima}$avanceStr',
    '                            """.trimIndent()',
    '                        } else {',
    '                            """',
    'âš ï¸  *Favor de abrir o instalar la aplicaciÃ³n Tekins Senderismo para registrarse y ver el detalle.* âš ï¸ ',
    '',
    '$headerText',
    '',
    'ðŸŒ² *${if (isEvent) "Evento:*" else "Ruta:*"} ${if (isEvent) conv.idRuta else route?.nombre ?: "Sin nombre"}',
    'ðŸ“… *Fecha de Salida:* $departureStr',
    'â ±ï¸  *Fecha LÃ­mite de Registro:* $deadlineStr',
    '${coopLine}ðŸ“  *Punto de ReuniÃ³n:* ${conv.puntoReunion}',
    'ðŸ—ºï¸  *UbicaciÃ³n Google Maps:* $cleanMapsLink',
    '${comentarioLine}',
    '$caracteristicasRuta',
    '',
    'ðŸŽ’ *Equipo e Instrucciones:*',
    '$instructionsText',
    '',
    'âš ï¸  *IMPORTANTE:*',
    '*Favor de abrir o instalar la aplicaciÃ³n Tekins Senderismo para registrarse y ver el detalle.*',
    '',
    'Â¡AcompÃ¡Ã±anos a esta aventura! ðŸŒ²',
    '                            """.trimIndent()',
    '                        }'
)

$finalLines = @()
for ($i = 0; $i -lt $startIdx; $i++) {
    $finalLines += $lines[$i]
}

foreach ($nl in $newLines) {
    $finalLines += $nl
}

for ($i = $endIdx + 1; $i -lt $lines.Count; $i++) {
    $finalLines += $lines[$i]
}

[System.IO.File]::WriteAllLines($filePath, $finalLines, (New-Object System.Text.UTF8Encoding($false)))
Write-Host 'Replaced successfully.'
