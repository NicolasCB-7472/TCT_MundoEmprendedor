package uy.mundoemprendedor;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class InicioAplicacion implements ServletContextListener {
    @Override public void contextInitialized(ServletContextEvent evento) {
        try { AccesoDatos.iniciar(); }
        catch (Exception e) { throw new IllegalStateException("No se pudo inicializar la gestión de acceso", e); }
    }
}
