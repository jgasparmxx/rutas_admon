import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class DbCheckTables {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://ep-orange-art-ayplax6p.c-5.us-east-2.aws.neon.tech:5432/neondb?sslmode=require";
        String user = "neondb_owner";
        String password = "npg_FCo2EfIRxcr6";

        String[] tables = {"agrupaciones", "rutas", "invitaciones_ruta", "participantes_invitacion", "requisitos_senderismo"};

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {
            
            for (String table : tables) {
                System.out.println("--- Table: " + table + " ---");
                ResultSet rs = stmt.executeQuery("SELECT column_name, data_type FROM information_schema.columns WHERE table_name = '" + table + "'");
                while (rs.next()) {
                    System.out.println(rs.getString("column_name") + " : " + rs.getString("data_type"));
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
