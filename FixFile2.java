import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public class FixFile2 {
    public static void main(String[] args) throws Exception {
        Path p = Paths.get("c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt");
        List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
        
        List<String> newLines = new ArrayList<>();
        // Copy 0 to 1142
        for(int i = 0; i <= 1142; i++) {
            newLines.add(lines.get(i));
        }
        
        // Add new block
        newLines.add("                        val participantsState = produceState<List<com.gaspar.rutas.admon.data.ParticipanteInvitacionEntity>>(initialValue = emptyList(), key1 = conv) {");
        newLines.add("                            value = dao.getParticipantesForInvitacion(conv.idInvitacion)");
        newLines.add("                        }");
        newLines.add("                        val totalCooperacion = participantsState.value.sumOf { it.cooperacion }");
        newLines.add("");
        newLines.add("                        val msg = if (isEvent) {");
        newLines.add("                            val avanceStr = if (conv.costo > 0.0) {");
        newLines.add("                                val avancePct = (totalCooperacion / conv.costo) * 100");
        newLines.add("                                \"\\navance ${String.format(java.util.Locale.US, \\\"%.1f\\\", totalCooperacion)} / ${String.format(java.util.Locale.US, \\\"%.1f\\\", conv.costo)} > ${String.format(java.util.Locale.US, \\\"%.1f\\\", avancePct)} %\"");
        newLines.add("                            } else \"\"");
        newLines.add("                            \"\"\"");
        newLines.add("${conv.idRuta}");
        newLines.add("salida : $departureStr");
        newLines.add("detalle");
        newLines.add("$instructionsText");
        newLines.add("Punto de reunion");
        newLines.add("${conv.puntoReunion}");
        newLines.add("mapa");
        newLines.add("$cleanMapsLink");
        newLines.add("Costos e Informacion adicional");
        newLines.add("${conv.comentario ?: \"\"}");
        newLines.add("cooperacion : ${conv.cooperacionMinima}$avanceStr");
        newLines.add("                            \"\"\".trimIndent()");
        newLines.add("                        } else {");
        newLines.add("                            \"\"\"");
        
        // Add original else lines
        newLines.add("âš ï¸  *Favor de abrir o instalar la aplicaciÃ³n Tekins Senderismo para registrarse y ver el detalle.* âš ï¸ ");
        newLines.add("");
        newLines.add("$headerText");
        newLines.add("");
        newLines.add("ðŸŒ² *${if (isEvent) \"Evento:*\" else \"Ruta:*\"} ${if (isEvent) conv.idRuta else route?.nombre ?: \"Sin nombre\"}");
        newLines.add("ðŸ“… *Fecha de Salida:* $departureStr");
        newLines.add("â ±ï¸  *Fecha LÃ­mite de Registro:* $deadlineStr");
        newLines.add("${coopLine}ðŸ“  *Punto de ReuniÃ³n:* ${conv.puntoReunion}");
        newLines.add("ðŸ—ºï¸  *UbicaciÃ³n Google Maps:* $cleanMapsLink");
        newLines.add("${comentarioLine}");
        newLines.add("$caracteristicasRuta");
        newLines.add("");
        newLines.add("ðŸŽ’ *Equipo e Instrucciones:*");
        newLines.add("$instructionsText");
        newLines.add("");
        newLines.add("âš ï¸  *IMPORTANTE:*");
        newLines.add("*Favor de abrir o instalar la aplicaciÃ³n Tekins Senderismo para registrarse y ver el detalle.*");
        newLines.add("");
        newLines.add("Â¡AcompÃ¡Ã±anos a esta aventura! ðŸŒ²");

        newLines.add("                            \"\"\".trimIndent()");
        newLines.add("                        }");
        
        // Resume from line index 1192 ("Button(")
        for (int i = 1192; i < lines.size(); i++) {
            newLines.add(lines.get(i));
        }
        
        Files.write(p, newLines, StandardCharsets.UTF_8);
        System.out.println("Done rewriting file again");
    }
}
