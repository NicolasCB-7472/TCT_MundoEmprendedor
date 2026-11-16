package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;

@WebServlet("/salud-db")
public class SaludDbServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        boolean disponible = false;
        try {
            Class.forName("org.postgresql.Driver");
            Properties config = new Properties();
            config.setProperty("user", System.getenv("DB_USER"));
            config.setProperty("password", System.getenv("DB_PASSWORD"));
            config.setProperty("connectTimeout", "3");
            config.setProperty("socketTimeout", "3");
            try (Connection conexion = DriverManager.getConnection(System.getenv("DB_URL"), config);
                 Statement consulta = conexion.createStatement();
                 ResultSet resultado = consulta.executeQuery("SELECT 1")) {
                disponible = resultado.next() && resultado.getInt(1) == 1;
            }
        } catch (Exception e) {
            getServletContext().log("No se pudo comprobar la conexión con la base de datos", e);
        }
        if (!disponible) response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.getWriter().write(disponible ? "{\"estado\":\"disponible\"}" : "{\"estado\":\"no_disponible\"}");
    }
}
