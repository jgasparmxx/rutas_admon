import java.nio.file.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public class FixFile {
    public static void main(String[] args) throws Exception {
        Path p = Paths.get("c:/GASPAR/baches/rutas_admon/composeApp/src/commonMain/kotlin/com/gaspar/rutas/admon/ui/screens/ConvocationsScreen.kt");
        List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
        
        List<String> newLines = new ArrayList<>();
        // Copy 0 to 1143 (which is index 1143 included? line 1143 is index 1142)
        // Wait, index 1142 is line 1143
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
        
        // Grab the original "else" message body which is currently at lines 1170 to 1188 (index 1169 to 1187)
        for (int i = 1169; i <= 1187; i++) {
            newLines.add(lines.get(i));
        }
        
        newLines.add("                            \"\"\".trimIndent()");
        newLines.add("                        }");
        
        // Resume from line 1192 (index 1191) -> "                        Button("
        for (int i = 1191; i < lines.size(); i++) {
            newLines.add(lines.get(i));
        }
        
        Files.write(p, newLines, StandardCharsets.UTF_8);
        System.out.println("Done rewriting file");
    }
}
