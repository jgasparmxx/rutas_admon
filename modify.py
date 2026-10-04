import sys
import re

file_path = 'c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt'

with open(file_path, 'r', encoding='utf-8') as f:
    lines = f.readlines()

# find the exact lines
start_idx = 1144 - 1 # line 1144 is index 1143
end_idx = 1164 # line 1164 is index 1163

new_lines = [
    "                        val participantsState = produceState<List<com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity>>(initialValue = emptyList(), key1 = conv) {\n",
    "                            value = dao.getParticipantesForInvitacion(conv.idInvitacion)\n",
    "                        }\n",
    "                        val totalCooperacion = participantsState.value.sumOf { it.cooperacion }\n",
    "\n",
    "                        val msg = if (isEvent) {\n",
    "                            val avanceStr = if (conv.costo > 0.0) {\n",
    "                                val avancePct = (totalCooperacion / conv.costo) * 100\n",
    "                                \"\\navance ${String.format(java.util.Locale.US, \\\"%.1f\\\", totalCooperacion)} / ${String.format(java.util.Locale.US, \\\"%.1f\\\", conv.costo)} > ${String.format(java.util.Locale.US, \\\"%.1f\\\", avancePct)} %\"\n",
    "                            } else \"\"\n",
    "                            \"\"\"\n",
    "${conv.idRuta}\n",
    "salida : $departureStr\n",
    "detalle\n",
    "$instructionsText\n",
    "Punto de reunion\n",
    "${conv.puntoReunion}\n",
    "mapa\n",
    "$cleanMapsLink\n",
    "Costos e Informacion adicional\n",
    "${conv.comentario ?: \"\"}\n",
    "cooperacion : ${conv.cooperacionMinima}$avanceStr\n",
    "                            \"\"\".trimIndent()\n",
    "                        } else {\n",
    "                            \"\"\"\n",
]

# Keep the original "else" part from the file to avoid encoding issues
original_else_part = lines[1144:1164]
new_lines.extend(original_else_part)

new_lines.append("                            \"\"\".trimIndent()\n")
new_lines.append("                        }\n")

final_lines = lines[:start_idx] + new_lines + lines[end_idx:]

with open(file_path, 'w', encoding='utf-8') as f:
    f.writelines(final_lines)

print("Done")
