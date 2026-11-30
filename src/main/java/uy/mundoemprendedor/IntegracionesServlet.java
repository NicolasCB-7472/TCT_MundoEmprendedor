package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/integraciones")
public class IntegracionesServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException {
        s.setContentType("text/html;charset=UTF-8"); s.setHeader("Cache-Control", "no-store");
        HttpSession sesion = r.getSession(false);
        if (sesion == null || !(sesion.getAttribute("usuario") instanceof Long id)) { s.sendRedirect("acceso"); return; }
        try (Connection c = AccesoDatos.conectar(); PreparedStatement p = c.prepareStatement("SELECT r.nombre FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id JOIN roles r ON r.id=ur.rol_id WHERE u.id=? AND u.habilitado")) {
            p.setLong(1,id); boolean admin=false, funcionario=false, auditor=false;
            try (ResultSet rs=p.executeQuery()) { while(rs.next()) { admin |= "ADMIN".equals(rs.getString(1)); funcionario |= "FUNCIONARIO".equals(rs.getString(1)); auditor |= "AUDITOR".equals(rs.getString(1)); } }
            if (!admin) { s.sendError(403); return; }
            var w=s.getWriter();
            w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Integraciones | MundoEmprendedor</title><link rel='stylesheet' href='estilos.css'></head><body><main class='acceso wrap'>");
            Navegacion.mostrar(w,true,funcionario,true,auditor,"integraciones");
            w.print("<h1>Integraciones</h1><p>Panel visual de sistemas y sucursales.</p><section class='integraciones-grid' aria-label='Integraciones disponibles'>");
            for (String[] item : new String[][]{{"👥","Personas Total"},{"🛡️","Garantías Total"},{"💳","Transaccional Bantotal"},{"🏢","Sucursales"}}) {
                w.print("<button type='button' class='integracion-card' disabled><span class='integracion-icon' aria-hidden='true'>"+item[0]+"</span><strong>"+item[1]+"</strong><span class='integracion-estado'>Vista demostrativa · Sin conexión</span></button>");
            }
            w.print("</section></main></body></html>");
        } catch(Exception ex) { getServletContext().log("Error al mostrar integraciones",ex); if(!s.isCommitted()) s.sendError(500); }
    }
}
