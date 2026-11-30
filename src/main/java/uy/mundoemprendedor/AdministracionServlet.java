package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.Set;

@WebServlet({"/administracion", "/auditoria"})
public class AdministracionServlet extends HttpServlet {
    private static String campo(HttpServletRequest r, String nombre) {
        String valor = r.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }

    private static String escapar(String valor) {
        return valor == null ? "" : valor.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static boolean rol(Connection c, long id, String nombre) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "SELECT 1 FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id " +
                        "JOIN roles r ON r.id=ur.rol_id WHERE u.id=? AND u.habilitado AND r.nombre=?")) {
            p.setLong(1, id);
            p.setString(2, nombre);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static boolean autorizado(Connection c, long id, boolean auditoria) throws SQLException {
        return rol(c, id, "ADMIN") || (auditoria && rol(c, id, "AUDITOR"));
    }

    private static void asiento(Connection c, long actor, String accion, String detalle) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO asientos(actor_id,accion,detalle) VALUES (?,?,?)")) {
            p.setLong(1, actor);
            p.setString(2, accion);
            p.setString(3, detalle);
            p.executeUpdate();
        }
    }

    private static void auditarAcceso(Connection c, long actor, String detalle) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(
                "INSERT INTO auditoria_acceso(actor_id,accion,detalle) VALUES (?,'HABILITACION',?)")) {
            p.setLong(1, actor);
            p.setString(2, detalle);
            p.executeUpdate();
        }
    }

    private static long numero(HttpServletRequest r, String nombre) {
        long valor = Long.parseLong(campo(r, nombre));
        if (valor <= 0) throw new IllegalArgumentException();
        return valor;
    }

    private static String ocultos(String csrf, String accion) {
        return "<input type='hidden' name='csrf' value='" + escapar(csrf) +
                "'><input type='hidden' name='accion' value='" + accion + "'>";
    }

    private static void personas(Connection c, PrintWriter w, String csrf, long actor,
                                  String rol, String titulo)
            throws SQLException {
        w.print("<section class='panel'><h2>" + titulo + "</h2><div class='usuarios'>");
        try (PreparedStatement p = c.prepareStatement(
                "SELECT u.id,u.nombre,u.correo,u.habilitado,u.pendiente " +
                        "FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id " +
                        "JOIN roles r ON r.id=ur.rol_id WHERE r.nombre=? ORDER BY u.nombre,u.id")) {
            p.setString(1, rol);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong(1);
                    boolean habilitado = rs.getBoolean(4);
                    boolean pendiente = rs.getBoolean(5);
                    w.print("<article class='usuario'><div><strong>" + escapar(rs.getString(2)) +
                            "</strong><p>" + escapar(rs.getString(3)) + " · " +
                            (pendiente ? "Pendiente de habilitación" : habilitado ? "Habilitado" : "Bloqueado") + "</p></div>");
                    if (id != actor && !pendiente) {
                        w.print("<form method='post'>" + ocultos(csrf, "usuario") +
                                "<input type='hidden' name='id' value='" + id + "'>" +
                                "<input type='hidden' name='bloqueado' value='" + habilitado + "'>" +
                                "<button>" + (habilitado ? "Bloquear usuario" : "Desbloquear usuario") +
                                "</button></form>");
                    }
                    w.print("</article>");
                }
            }
        }
        w.print("</div></section>");
    }

    @Override protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException {
        s.setContentType("text/html;charset=UTF-8");
        s.setHeader("Cache-Control", "no-store");
        HttpSession sesion = r.getSession(false);
        if (sesion == null || !(sesion.getAttribute("usuario") instanceof Long actor) ||
                !(sesion.getAttribute("csrf") instanceof String csrf)) {
            s.sendRedirect(r.getContextPath() + "/acceso");
            return;
        }
        try (Connection c = AccesoDatos.conectar()) {
            boolean auditoria = r.getServletPath().equals("/auditoria");
            if (!autorizado(c, actor, auditoria)) {
                s.sendError(403);
                return;
            }
            PrintWriter w = s.getWriter();
            w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'>" +
                    "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
                    "<title>" + (auditoria ? "Auditoría" : "Administración") + " | MundoEmprendedor</title>" +
                    "<link rel='stylesheet' href='estilos.css'></head><body>" +
                    "<main class='acceso wrap'><h1>" + (auditoria ? "Auditoría" : "Administración") + "</h1>");
            boolean admin = rol(c, actor, "ADMIN"), funcionario = rol(c, actor, "FUNCIONARIO");
            Navegacion.mostrar(w, admin || funcionario || rol(c, actor, "CLIENTE"), funcionario,
                    admin, rol(c, actor, "AUDITOR"), auditoria ? "auditoria" : "administracion");
            switch (campo(r, "mensaje")) {
                case "ok" -> w.print("<p class='aviso' role='status'>El cambio se guardó correctamente.</p>");
                case "invalido" -> w.print("<p class='aviso' role='alert'>No se pudo guardar el cambio. Revisá el registro seleccionado.</p>");
                default -> { }
            }
            personas(c, w, csrf, actor, "CLIENTE", "Clientes");
            personas(c, w, csrf, actor, "CAJERO", "Cajeros");
            personas(c, w, csrf, actor, "FUNCIONARIO", "Funcionarios");

            w.print("<section class='panel'><h2>Cuentas</h2><p>Bloquear una cuenta impide operar con esa moneda. "
                    + "Las cuentas en UYU, USD y eGC se administran por separado.</p><div class='usuarios'>");
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(
                    "SELECT u.nombre,u.correo,'UYU' AS moneda,c.saldo,c.bloqueada,c.cliente_id " +
                            "FROM cuentas c JOIN usuarios u ON u.id=c.cliente_id " +
                            "UNION ALL SELECT u.nombre,u.correo,d.moneda,d.saldo,d.bloqueada,d.cliente_id " +
                            "FROM saldos_divisas d JOIN usuarios u ON u.id=d.cliente_id " +
                            "ORDER BY 1,3")) {
                while (rs.next()) {
                    long id = rs.getLong(6);
                    String moneda = rs.getString(3);
                    boolean bloqueada = rs.getBoolean(5);
                    w.print("<article class='usuario'><div><strong>" + escapar(rs.getString(1)) +
                            " · " + escapar(moneda) + "</strong><p>" + escapar(rs.getString(2)) +
                            " · Saldo: " + rs.getBigDecimal(4) + " · " +
                            (bloqueada ? "Bloqueada" : "Activa") + "</p></div><form method='post'>" +
                            ocultos(csrf, "cuenta") + "<input type='hidden' name='id' value='" + id +
                            "'><input type='hidden' name='moneda' value='" + escapar(moneda) +
                            "'><input type='hidden' name='bloqueado' value='" + !bloqueada +
                            "'><button>" + (bloqueada ? "Desbloquear cuenta" : "Bloquear cuenta") +
                            "</button></form></article>");
                }
            }
            w.print("</div></section><section class='panel'><h2>Transacciones</h2>" +
                    "<p>Bloquear una transacción la marca para revisión; no revierte movimientos ya ejecutados.</p>" +
                    "<div class='usuarios'>");
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(
                    "SELECT m.id,m.fecha,m.tipo,m.detalle,u.nombre,u.correo,m.bloqueada " +
                            "FROM movimientos_cliente m JOIN usuarios u ON u.id=m.cliente_id ORDER BY m.id DESC")) {
                while (rs.next()) {
                    long id = rs.getLong(1);
                    boolean bloqueada = rs.getBoolean(7);
                    w.print("<article class='usuario'><div><strong>Transacción #" + id + " · " +
                            escapar(rs.getString(3)) + "</strong><p>" + escapar(rs.getString(5)) +
                            " · " + escapar(rs.getString(6)) + " · " + escapar(rs.getString(2)) +
                            " · " + (bloqueada ? "Bloqueada para revisión" : "Activa") +
                            "</p><p>" + escapar(rs.getString(4)) + "</p></div><form method='post'>" +
                            ocultos(csrf, "transaccion") + "<input type='hidden' name='id' value='" + id +
                            "'><input type='hidden' name='bloqueado' value='" + !bloqueada +
                            "'><button>" + (bloqueada ? "Quitar bloqueo" : "Bloquear transacción") +
                            "</button></form></article>");
                }
            }
            w.print("</div></section></main></body></html>");
        } catch (Exception ex) {
            getServletContext().log("Error al mostrar administración", ex);
            if (!s.isCommitted()) s.sendError(500);
        }
    }

    @Override protected void doPost(HttpServletRequest r, HttpServletResponse s) throws IOException {
        r.setCharacterEncoding("UTF-8");
        HttpSession sesion = r.getSession(false);
        if (sesion == null || !(sesion.getAttribute("usuario") instanceof Long actor) ||
                !(sesion.getAttribute("csrf") instanceof String csrf) ||
                !MessageDigest.isEqual(csrf.getBytes(StandardCharsets.UTF_8),
                        campo(r, "csrf").getBytes(StandardCharsets.UTF_8))) {
            s.sendError(403);
            return;
        }
        try (Connection c = AccesoDatos.conectar()) {
            boolean auditoria = r.getServletPath().equals("/auditoria");
            if (!autorizado(c, actor, auditoria)) {
                s.sendError(403);
                return;
            }
            c.setAutoCommit(false);
            try {
                String accion = campo(r, "accion");
                long id = numero(r, "id");
                String bloqueadoParam = campo(r, "bloqueado");
                if (!bloqueadoParam.equals("true") && !bloqueadoParam.equals("false")) {
                    throw new IllegalArgumentException();
                }
                boolean bloquear = Boolean.parseBoolean(bloqueadoParam);
                String detalle;
                if (accion.equals("usuario")) {
                    if (!bloquear || id != actor) {
                        try (PreparedStatement p = c.prepareStatement(
                                "UPDATE usuarios SET habilitado=? WHERE id=? AND NOT pendiente AND habilitado<>? " +
                                        "AND EXISTS (SELECT 1 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id " +
                                        "WHERE ur.usuario_id=usuarios.id AND r.nombre IN ('CLIENTE','CAJERO','FUNCIONARIO'))")) {
                            p.setBoolean(1, !bloquear);
                            p.setLong(2, id);
                            p.setBoolean(3, !bloquear);
                            if (p.executeUpdate() != 1) throw new IllegalArgumentException();
                        }
                    } else {
                        throw new IllegalArgumentException();
                    }
                    detalle = "Usuario " + id + ", habilitado: " + !bloquear;
                    auditarAcceso(c, actor, detalle);
                } else if (accion.equals("cuenta")) {
                    String moneda = campo(r, "moneda");
                    if (!moneda.equals("UYU") && !Set.of("USD", "EGC").contains(moneda)) {
                        throw new IllegalArgumentException();
                    }
                    String sql = moneda.equals("UYU")
                            ? "UPDATE cuentas SET bloqueada=? WHERE cliente_id=? AND bloqueada<>?"
                            : "UPDATE saldos_divisas SET bloqueada=? WHERE cliente_id=? AND moneda=? AND bloqueada<>?";
                    try (PreparedStatement p = c.prepareStatement(sql)) {
                        p.setBoolean(1, bloquear);
                        p.setLong(2, id);
                        int estadoParam = 3;
                        if (!moneda.equals("UYU")) {
                            p.setString(3, moneda);
                            estadoParam = 4;
                        }
                        p.setBoolean(estadoParam, bloquear);
                        if (p.executeUpdate() != 1) throw new IllegalArgumentException();
                    }
                    detalle = "Cliente " + id + ", cuenta " + moneda + ", bloqueada: " + bloquear;
                    asiento(c, actor, "BLOQUEAR_CUENTA", detalle);
                } else if (accion.equals("transaccion")) {
                    try (PreparedStatement p = c.prepareStatement(
                            "UPDATE movimientos_cliente SET bloqueada=? WHERE id=? AND bloqueada<>?")) {
                        p.setBoolean(1, bloquear);
                        p.setLong(2, id);
                        p.setBoolean(3, bloquear);
                        if (p.executeUpdate() != 1) throw new IllegalArgumentException();
                    }
                    detalle = "Transacción " + id + ", bloqueada para revisión: " + bloquear;
                    asiento(c, actor, "BLOQUEAR_TRANSACCION", detalle);
                } else {
                    s.sendError(400);
                    c.rollback();
                    return;
                }
                c.commit();
                s.sendRedirect(r.getContextPath() + r.getServletPath() + "?mensaje=ok");
            } catch (IllegalArgumentException | SQLException ex) {
                c.rollback();
                getServletContext().log("Cambio administrativo rechazado", ex);
                s.sendRedirect(r.getContextPath() + r.getServletPath() + "?mensaje=invalido");
            }
        } catch (Exception ex) {
            getServletContext().log("Error al procesar administración", ex);
            s.sendError(500);
        }
    }
}
