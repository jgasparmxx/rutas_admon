$filePath = 'c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt'
$lines = Get-Content $filePath -Encoding UTF8

$newLines = @(
    '                        val participantsState = produceState<List<com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity>>(initialValue = emptyList(), key1 = conv) {',
    '                            value = dao.getParticipantesForInvitacion(conv.idInvitacion)',
    '                        }',
    '                        val totalCooperacion = participantsState.value.sumOf { it.cooperacion }',
    '',
    '                        val msg = if (isEvent) {',
    '                            val avanceStr = if (conv.costo > 0.0) {',
    '                                val avancePct = (totalCooperacion / conv.costo) * 100',
    '                                "\n_avance_ ${String.format(java.util.Locale.US, `"%.1f`", totalCooperacion)} / ${String.format(java.util.Locale.US, `"%.1f`", conv.costo)} > ${String.format(java.util.Locale.US, `"%.1f`", avancePct)} %"',
    '                            } else ""',
    '                            """',
    '*${conv.idRuta}*',
    '--------------------------',
    '_salida_ : *$departureStr*',
    '----------------------------------',
    '_detalle_',
    '*',
    '$instructionsText',
    '*',
    '----------------------------------------',
    '_Punto de reunion_',
    '*',
    '${conv.puntoReunion}',
    '*',
    '_mapa_',
    '$cleanMapsLink',
    '--------------------------------------',
    'Costos e Informacion adicional',
    '-----------------------------------',
    '*',
    '${conv.comentario ?: ""}',
    '*',
    '_Cooperacion :_* ${conv.cooperacionMinima} *$avanceStr',
    '                            """.trimIndent()',
    '                        } else {',
    '                            """'
)

$finalLines = @()
for ($i = 0; $i -le 1142; $i++) {
    $finalLines += $lines[$i]
}

foreach ($nl in $newLines) {
    $finalLines += $nl
}

for ($i = 1169; $i -le 1187; $i++) {
    $finalLines += $lines[$i]
}

$finalLines += '                            """.trimIndent()'
$finalLines += '                        }'

for ($i = 1191; $i -lt $lines.Count; $i++) {
    $finalLines += $lines[$i]
}

$finalLines | Set-Content $filePath -Encoding UTF8
Write-Host "Done"
