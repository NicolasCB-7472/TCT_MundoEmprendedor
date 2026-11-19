package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Base64;
import java.util.Locale;

@WebServlet("/registro")
public class RegistroServlet extends HttpServlet {
    private static String token() { byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private static String campo(HttpServletRequest r, String nombre) { String valor = r.getParameter(nombre); return valor == null ? "" : valor.trim(); }
    private static void ir(HttpServletRequest r, HttpServletResponse s, String mensaje) throws IOException { s.sendRedirect(r.getContextPath() + "/registro?mensaje=" + mensaje); }
    @Override protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException {
        s.setContentType("text/html;charset=UTF-8"); s.setHeader("Cache-Control", "no-store");
        HttpSession sesion = r.getSession(true);
        if (sesion.getAttribute("csrf") == null) sesion.setAttribute("csrf", token());
        String mensaje = campo(r, "mensaje");
        var w = s.getWriter();
        w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1'><title>Crear cuenta | MundoEmprendedor</title><link rel='stylesheet' href='estilos.css'></head><body><main class='acceso wrap'><a class='brand' href='./'><span class='brand-icon'>m<span>✳</span></span><span>Mundo<span>Emprendedor</span></span></a><section class='login-layout registro-layout'><div class='login-intro'><div class='eyebrow'><span></span> EMPECEMOS JUNTOS</div><h1>Tu próxima idea <em>empieza acá.</em></h1><p>Creá tu cuenta y comenzá a formar parte de MundoEmprendedor.</p><svg class='login-art' viewBox='0 0 330 210' fill='none' aria-hidden='true'><circle cx='165' cy='105' r='94' stroke='#b7d49f' stroke-dasharray='3 8'/><circle cx='165' cy='105' r='68' fill='#dcecc3'/><path d='M165 153V70M165 119c0-23-18-35-39-35 0 23 13 38 39 38M165 101c0-24 19-40 41-40 0 25-15 43-41 43M134 153h62' stroke='#568768' stroke-width='4' stroke-linecap='round' stroke-linejoin='round'/></svg></div><div class='panel login registro'>");
        if ("enviado".equals(mensaje)) {
            w.print("<div class='eyebrow'><span></span> SOLICITUD RECIBIDA</div><h2>¡Gracias por sumarte!</h2><p>Tu cuenta quedó pendiente de habilitación. Cuando un administrador la habilite, podrás iniciar sesión.</p><a class='button registro-link' href='acceso'>Ir a iniciar sesión <span>↗</span></a>");
        } else {
            w.print("<div class='eyebrow'><span></span> CREÁ TU CUENTA</div><h2>Empezá tu camino.</h2><p>Completá tus datos para registrarte como cliente. Tu cuenta deberá ser habilitada antes de ingresar.</p>");
            if ("invalido".equals(mensaje)) w.print("<p class='aviso' role='alert'>Revisá los datos. La contraseña debe tener entre 12 y 256 caracteres y coincidir con la confirmación.</p>");
            if ("existente".equals(mensaje)) w.print("<p class='aviso' role='alert'>No pudimos completar el registro con ese correo. Si ya tenés una cuenta, intentá iniciar sesión.</p>");
            w.print("<form method='post' action='registro'><input type='hidden' name='csrf' value='" + sesion.getAttribute("csrf") + "'><label>Nombre completo<input name='nombre' maxlength='100' autocomplete='name' required></label><label>Correo electrónico<input name='correo' type='email' maxlength='254' autocomplete='email' required></label><label>Contraseña<input name='clave' type='password' minlength='12' maxlength='256' autocomplete='new-password' required></label><label>Confirmar contraseña<input name='confirmacion' type='password' minlength='12' maxlength='256' autocomplete='new-password' required></label><button class='button'>Crear mi cuenta <span>↗</span></button></form><p class='login-footer'>¿Ya tenés cuenta? <a href='acceso'>Iniciá sesión ↗</a></p>");
        }
        w.print("</div></section></main></body></html>");
    }
    @Override protected void doPost(HttpServletRequest r, HttpServletResponse s) throws IOException {
        r.setCharacterEncoding("UTF-8"); HttpSession sesion = r.getSession(false);
        if (sesion == null || !(sesion.getAttribute("csrf") instanceof String csrf) || !MessageDigest.isEqual(csrf.getBytes(StandardCharsets.UTF_8), campo(r,"csrf").getBytes(StandardCharsets.UTF_8))) { s.sendError(403); return; }
        String nombre = campo(r,"nombre"), correo = campo(r,"correo").toLowerCase(Locale.ROOT), clave = r.getParameter("clave"), confirmacion = r.getParameter("confirmacion");
        if (nombre.isEmpty() || nombre.length() > 100 || correo.length() > 254 || !correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || clave == null || clave.length() < 12 || clave.length() > 256 || !clave.equals(confirmacion)) { ir(r,s,"invalido"); return; }
        try (Connection c = AccesoDatos.conectar()) {
            c.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement p = c.prepareStatement("INSERT INTO usuarios(nombre,correo,clave_hash,habilitado,pendiente) VALUES (?,?,?,FALSE,TRUE) RETURNING id")) {
                    p.setString(1,nombre); p.setString(2,correo); p.setString(3,AccesoDatos.hash(clave));
                    try (ResultSet rs = p.executeQuery()) { rs.next(); id = rs.getLong(1); }
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO usuario_rol(usuario_id,rol_id) SELECT ?,id FROM roles WHERE nombre='CLIENTE'")) { p.setLong(1,id); if (p.executeUpdate() != 1) throw new SQLException("Falta el rol CLIENTE"); }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO auditoria_acceso(actor_id,accion,detalle) VALUES (NULL,'REGISTRO_CLIENTE',?)")) { p.setString(1,"Usuario " + id + " pendiente de habilitación"); p.executeUpdate(); }
                c.commit(); ir(r,s,"enviado");
            } catch (SQLException e) {
                c.rollback(); if ("23505".equals(e.getSQLState())) ir(r,s,"existente"); else throw e;
            }
        } catch (Exception e) { getServletContext().log("No se pudo completar el registro",e); s.sendError(500); }
    }
}
