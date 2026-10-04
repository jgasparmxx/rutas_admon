import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class DbCheckEventos {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://ep-orange-art-ayplax6p.c-5.us-east-2.aws.neon.tech:5432/neondb?sslmode=require";
        String user = "neondb_owner";
        String password = "npg_FCo2EfIRxcr6";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {
            
            System.out.println("--- Table: eventos ---");
            ResultSet rs = stmt.executeQuery("SELECT column_name, data_type FROM information_schema.columns WHERE table_name = 'eventos'");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println(rs.getString("column_name") + " : " + rs.getString("data_type"));
            }
            if (!found) {
                System.out.println("Table 'eventos' not found in schema 'public'.");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
