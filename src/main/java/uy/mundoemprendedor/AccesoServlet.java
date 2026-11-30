package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

@WebServlet("/acceso")
public class AccesoServlet extends HttpServlet {
    private static String escapar(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
    private static String token() { byte[] b = new byte[32]; new SecureRandom().nextBytes(b); return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
    private static String campo(HttpServletRequest r, String nombre) { String v = r.getParameter(nombre); return v == null ? "" : v.trim(); }
    private static void redirigir(HttpServletRequest r, HttpServletResponse s, String mensaje) throws IOException { s.sendRedirect(r.getContextPath() + "/acceso" + (mensaje.isEmpty() ? "" : "?mensaje=" + mensaje)); }
    private static boolean administrador(Connection c, long id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT 1 FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id JOIN roles r ON r.id=ur.rol_id WHERE u.id=? AND u.habilitado AND r.nombre='ADMIN'")) { p.setLong(1,id); try (ResultSet rs=p.executeQuery()) { return rs.next(); } }
    }
    private static void auditar(Connection c, Long actor, String accion, String detalle) throws SQLException {
        try (PreparedStatement p=c.prepareStatement("INSERT INTO auditoria_acceso(actor_id,accion,detalle) VALUES (?,?,?)")) { if(actor == null) p.setNull(1,Types.BIGINT); else p.setLong(1,actor); p.setString(2,accion); p.setString(3,detalle); p.executeUpdate(); }
    }
    @Override protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException {
        r.setCharacterEncoding("UTF-8"); s.setContentType("text/html;charset=UTF-8"); s.setHeader("Cache-Control", "no-store");
        HttpSession sesion=r.getSession(true); if(sesion.getAttribute("csrf")==null) sesion.setAttribute("csrf",token());
        Long id=(Long)sesion.getAttribute("usuario");
        try (Connection c=AccesoDatos.conectar()) {
            String nombre=null; boolean admin=false;
            if(id!=null) {
                try(PreparedStatement p=c.prepareStatement("SELECT nombre FROM usuarios WHERE id=? AND habilitado AND EXISTS (SELECT 1 FROM usuario_rol WHERE usuario_id=usuarios.id)")) { p.setLong(1,id); try(ResultSet rs=p.executeQuery()) { if(rs.next()) nombre=rs.getString(1); } }
                if(nombre==null) { sesion.invalidate(); redirigir(r,s,"sesion"); return; }
                admin=administrador(c,id);
            }
            PrintWriter w=s.getWriter(); String csrf=escapar((String)sesion.getAttribute("csrf"));
            w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1'><title>Acceso | MundoEmprendedor</title><link rel='stylesheet' href='estilos.css'></head><body><main class='acceso wrap'><a class='brand' href='./'><span class='brand-icon'>m<span>✳</span></span><span>Mundo<span>Emprendedor</span></span></a>");
            String msg=campo(r,"mensaje");
            String aviso=switch(msg) { case "error" -> "No pudimos iniciar sesión. Revisá tus datos y el estado de tu usuario."; case "sesion" -> "Tu usuario ya no tiene acceso. Iniciá sesión nuevamente."; case "ok" -> "Los cambios se guardaron correctamente."; case "invalido" -> "No se pudo guardar. Revisá los datos ingresados."; default -> ""; };
            if(!aviso.isEmpty()) w.print("<p class='aviso' role='status'>"+aviso+"</p>");
            if(id!=null) {
                boolean banca=false, funcionario=false, auditor=false;
                try (PreparedStatement roles = c.prepareStatement("SELECT r.nombre FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE ur.usuario_id=?")) {
                    roles.setLong(1,id); try (ResultSet rr=roles.executeQuery()) { while(rr.next()) { String nombreRol=rr.getString(1); banca |= nombreRol.equals("CLIENTE") || nombreRol.equals("FUNCIONARIO") || nombreRol.equals("ADMIN"); funcionario |= nombreRol.equals("FUNCIONARIO"); auditor |= nombreRol.equals("AUDITOR"); } }
                }
                Navegacion.mostrar(w,banca,funcionario,admin,auditor,"acceso");
            }
            if(id==null) {
                w.print("<section class='login-layout'><div class='login-intro'><div class='eyebrow'><span></span> TU ESPACIO PARA CRECER</div><h1>Las buenas ideas <em>empiezan acá.</em></h1><p>Un lugar para acompañar tus proyectos, paso a paso.</p><svg class='login-art' viewBox='0 0 330 210' fill='none' aria-hidden='true'><circle cx='165' cy='105' r='94' stroke='#b7d49f' stroke-dasharray='3 8'/><circle cx='165' cy='105' r='68' fill='#dcecc3'/><path d='M165 153V70M165 119c0-23-18-35-39-35 0 23 13 38 39 38M165 101c0-24 19-40 41-40 0 25-15 43-41 43' stroke='#568768' stroke-width='4' stroke-linecap='round' stroke-linejoin='round'/><path d='M134 153h62' stroke='#568768' stroke-width='4' stroke-linecap='round'/><path d='M255 33l3 9 9 3-9 3-3 9-3-9-9-3 9-3 3-9z' fill='#a9c96a'/></svg><div class='login-intro-note'>✳ &nbsp; Ideas en movimiento.</div></div><div class='panel login'><div class='eyebrow'><span></span> BIENVENIDO</div><h2>Ingresá a tu cuenta.</h2><p>Accedé con tu correo y contraseña.</p><form method='post' action='acceso'><input type='hidden' name='accion' value='login'><input type='hidden' name='csrf' value='"+csrf+"'><label>Correo electrónico<input name='correo' type='email' maxlength='254' autocomplete='username' required></label><label>Contraseña<input name='clave' type='password' maxlength='256' autocomplete='current-password' required></label><button class='button'>Iniciar sesión <span>↗</span></button></form><p class='login-footer'>Tu próximo gran paso empieza acá <span>↗</span></p></div></section>");
            } else {
                w.print("<div class='bienvenida'><div><div class='eyebrow'><span></span> TU ESPACIO</div><h1>Hola, "+escapar(nombre)+".</h1><p>Tu sesión está activa.</p></div><form method='post' action='acceso'><input type='hidden' name='csrf' value='"+csrf+"'><input type='hidden' name='accion' value='salir'><button class='button'>Cerrar sesión</button></form></div><section class='panel roles-panel'><div class='section-kicker'>TU PERFIL <span>✳</span></div><h2>Tus roles</h2><p>");
                try(PreparedStatement p=c.prepareStatement("SELECT r.nombre FROM roles r JOIN usuario_rol ur ON ur.rol_id=r.id WHERE ur.usuario_id=? ORDER BY r.nombre")) { p.setLong(1,id); try(ResultSet rs=p.executeQuery()) { while(rs.next()) w.print("<span class='etiqueta'>"+escapar(rs.getString(1))+"</span> "); } }
                w.print("</p></section>");
                try (PreparedStatement banca = c.prepareStatement("SELECT 1 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE ur.usuario_id=? AND r.nombre IN ('CLIENTE','FUNCIONARIO','ADMIN')")) {
                    banca.setLong(1,id); try (ResultSet rr=banca.executeQuery()) { if(rr.next()) w.print("<p><a class='button' href='banca'>🏦 Ir a banca</a></p>"); }
                }
                try (PreparedStatement acceso = c.prepareStatement("SELECT 1 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE ur.usuario_id=? AND r.nombre='FUNCIONARIO'")) {
                    acceso.setLong(1,id); try (ResultSet rr=acceso.executeQuery()) { if(rr.next()) w.print("<p><a class='button' href='operaciones'>📋 Ir a operaciones</a></p>"); }
                }
                try (PreparedStatement avisoCajero = c.prepareStatement("SELECT 1 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE ur.usuario_id=? AND r.nombre='CAJERO'")) {
                    avisoCajero.setLong(1,id); try (ResultSet rr=avisoCajero.executeQuery()) { if(rr.next()) w.print("<section class='panel'><h2>Rol cajero</h2><p>Funcionalidad movida a funcionario, consulte a su administrador local.</p></section>"); }
                }
                if(admin) {
                    w.print("<section class='panel admin-roles'><div class='section-kicker'>CONFIGURACIÓN <span>↗</span></div><h2>Administrar roles</h2><p>Creá roles y asignalos a los usuarios existentes. Los roles nuevos no otorgan permisos automáticamente.</p><form class='fila' method='post' action='acceso'><input type='hidden' name='csrf' value='"+csrf+"'><input type='hidden' name='accion' value='crearRol'><label>Nombre del rol<input name='rol' maxlength='50' pattern='[A-Za-z0-9_]{2,50}' required></label><button class='button'>Crear rol</button></form></section><section class='panel admin-usuarios'><div class='section-kicker'>GESTIÓN DE ACCESOS <span>✳</span></div><h2>Usuarios y habilitaciones</h2><p>Administrá quiénes pueden ingresar y qué roles tienen asignados.</p><div class='usuarios'>");
                    try(Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT id,nombre,correo,habilitado,pendiente FROM usuarios ORDER BY pendiente DESC,nombre,correo")) {
                        while(rs.next()) { long uid=rs.getLong(1); w.print("<article class='usuario'><div class='usuario-info'><strong>"+escapar(rs.getString(2))+"</strong><p>"+escapar(rs.getString(3))+" · "+(rs.getBoolean(5)?"Pendiente de habilitación":rs.getBoolean(4)?"Habilitado":"Deshabilitado")+"</p></div><form class='estado-form' method='post' action='acceso'><input type='hidden' name='csrf' value='"+csrf+"'><input type='hidden' name='accion' value='habilitar'><input type='hidden' name='usuario' value='"+uid+"'><input type='hidden' name='habilitado' value='"+(!rs.getBoolean(4))+"'><button>"+(rs.getBoolean(4)?"Deshabilitar":"Habilitar")+"</button></form><form class='fila' method='post' action='acceso'><input type='hidden' name='csrf' value='"+csrf+"'><input type='hidden' name='accion' value='asignar'><input type='hidden' name='usuario' value='"+uid+"'><label>Asignar rol<select name='rolId' required><option value='' selected disabled>Seleccioná un rol</option>");
                            try(Statement roles=c.createStatement(); ResultSet rr=roles.executeQuery("SELECT id,nombre FROM roles ORDER BY nombre")) { while(rr.next()) w.print("<option value='"+rr.getLong(1)+"'>"+escapar(rr.getString(2))+"</option>"); }
                            w.print("</select></label><button>Asignar</button></form><p>Roles: ");
                            try(PreparedStatement p=c.prepareStatement("SELECT r.nombre FROM roles r JOIN usuario_rol ur ON ur.rol_id=r.id WHERE ur.usuario_id=? ORDER BY r.nombre")) {p.setLong(1,uid); try(ResultSet rr=p.executeQuery()) {boolean primero=true; while(rr.next()){if(!primero)w.print(", "); w.print(escapar(rr.getString(1))); primero=false;}}} w.print("</p></article>");
                        }
                    }
                    w.print("</div></section><section class='admin-cierre'><div><div class='eyebrow'><span></span> IDEAS EN MOVIMIENTO</div><h2>Crecer empieza<br><em>con cada paso.</em></h2><p>Gracias por acompañar a quienes hacen que las ideas avancen.</p></div><svg viewBox='0 0 230 140' fill='none' aria-hidden='true'><circle cx='125' cy='70' r='59' stroke='#a9cb91' stroke-dasharray='3 7'/><circle cx='125' cy='70' r='42' fill='#dcecc3'/><path d='M125 104V49M125 82c0-16-13-24-26-24 0 16 9 26 26 26M125 71c0-16 12-27 27-27 0 17-10 29-27 29M103 104h44' stroke='#608d6a' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'/><path d='M184 25l2 7 7 2-7 2-2 7-2-7-7-2 7-2 2-7z' fill='#97ba67'/></svg></section>");
                }
            }
            w.print("</main></body></html>");
        } catch(Exception e) { getServletContext().log("Error al mostrar acceso",e); if(!s.isCommitted()) s.sendError(500); }
    }
    @Override protected void doPost(HttpServletRequest r, HttpServletResponse s) throws IOException {
        r.setCharacterEncoding("UTF-8"); HttpSession sesion=r.getSession(false);
        if(sesion==null || sesion.getAttribute("csrf")==null || !java.security.MessageDigest.isEqual(((String)sesion.getAttribute("csrf")).getBytes(java.nio.charset.StandardCharsets.UTF_8), campo(r,"csrf").getBytes(java.nio.charset.StandardCharsets.UTF_8))) { s.sendError(403); return; }
        String accion=campo(r,"accion");
        if("salir".equals(accion)) { sesion.invalidate(); redirigir(r,s,""); return; }
        try(Connection c=AccesoDatos.conectar()) {
            if("login".equals(accion)) {
                String correo=campo(r,"correo").toLowerCase(Locale.ROOT), clave=r.getParameter("clave");
                if(clave == null || clave.length() > 256) { redirigir(r,s,"error"); return; }
                try(PreparedStatement p=c.prepareStatement("SELECT id,clave_hash,habilitado,EXISTS(SELECT 1 FROM usuario_rol WHERE usuario_id=usuarios.id) FROM usuarios WHERE correo=?")) {
                    p.setString(1,correo); try(ResultSet rs=p.executeQuery()) {
                        if(rs.next() && rs.getBoolean(3) && rs.getBoolean(4) && AccesoDatos.verificar(clave,rs.getString(2))) { long id=rs.getLong(1); auditar(c,id,"LOGIN","Inicio de sesión"); sesion.invalidate(); HttpSession nueva=r.getSession(true); nueva.setAttribute("usuario",id); nueva.setAttribute("csrf",token()); nueva.setMaxInactiveInterval(1800); redirigir(r,s,""); return; }
                    }
                }
                redirigir(r,s,"error"); return;
            }
            Long actor=(Long)sesion.getAttribute("usuario");
            if(actor==null || !administrador(c,actor)) { s.sendError(403); return; }
            c.setAutoCommit(false);
            try {
                if("crearRol".equals(accion)) {
                    String rol=campo(r,"rol").toUpperCase(Locale.ROOT); if(!rol.matches("[A-Z0-9_]{2,50}")) throw new IllegalArgumentException();
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO roles(nombre) VALUES (?)")) {p.setString(1,rol); p.executeUpdate();} auditar(c,actor,"CREAR_ROL",rol);
                } else if("asignar".equals(accion)) {
                    long usuario=Long.parseLong(campo(r,"usuario")), rol=Long.parseLong(campo(r,"rolId"));
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO usuario_rol(usuario_id,rol_id) VALUES (?,?) ON CONFLICT DO NOTHING")) {p.setLong(1,usuario); p.setLong(2,rol); if(p.executeUpdate()>0) auditar(c,actor,"ASIGNAR_ROL","Usuario "+usuario+", rol "+rol);}
                } else if("habilitar".equals(accion)) {
                    long usuario=Long.parseLong(campo(r,"usuario")); String valor=campo(r,"habilitado"); if(!valor.equals("true")&&!valor.equals("false")) throw new IllegalArgumentException(); boolean habilitado=Boolean.parseBoolean(valor); if(usuario==actor && !habilitado) throw new IllegalArgumentException();
                    try(PreparedStatement p=c.prepareStatement("UPDATE usuarios SET habilitado=?, pendiente=FALSE WHERE id=? AND (habilitado<>? OR pendiente)")) {p.setBoolean(1,habilitado); p.setLong(2,usuario); p.setBoolean(3,habilitado); if(p.executeUpdate()>0) auditar(c,actor,"HABILITACION","Usuario "+usuario+", habilitado: "+habilitado);}
                } else { s.sendError(400); return; }
                c.commit(); redirigir(r,s,"ok");
            } catch(IllegalArgumentException | SQLException e) { c.rollback(); getServletContext().log("No se pudo guardar el cambio",e); redirigir(r,s,"invalido"); }
        } catch(Exception e) { getServletContext().log("Error al procesar acceso",e); s.sendError(500); }
    }
}
