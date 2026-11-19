package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.Locale;

@WebServlet("/operaciones")
public class OperacionesServlet extends HttpServlet {
    private static String campo(HttpServletRequest r, String n) { String v=r.getParameter(n); return v==null ? "" : v.trim(); }
    private static String e(String v) { return v==null ? "" : v.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;"); }
    private static boolean rol(Connection c,long id,String rol) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("SELECT 1 FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id JOIN roles r ON r.id=ur.rol_id WHERE u.id=? AND u.habilitado AND r.nombre=?")) { p.setLong(1,id); p.setString(2,rol); try(ResultSet rs=p.executeQuery()) { return rs.next(); } }
    }
    private static void asiento(Connection c,long actor,String accion,String detalle) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("INSERT INTO asientos(actor_id,accion,detalle) VALUES (?,?,?)")) { p.setLong(1,actor); p.setString(2,accion); p.setString(3,detalle); p.executeUpdate(); }
    }
    private static String texto(HttpServletRequest r,String n,int max) { String v=campo(r,n); if(v.isEmpty()||v.length()>max) throw new IllegalArgumentException(); return v; }
    private static long numero(HttpServletRequest r,String n) { long v=Long.parseLong(campo(r,n)); if(v<=0) throw new IllegalArgumentException(); return v; }
    private static BigDecimal dinero(HttpServletRequest r,String n,boolean positivo) { BigDecimal v=new BigDecimal(campo(r,n)); if(v.scale()>2||v.precision()>16||v.signum()==0||(positivo&&v.signum()<0)) throw new IllegalArgumentException(); return v; }
    private static void cliente(Connection c,long id) throws SQLException {
        if(!rol(c,id,"CLIENTE")) throw new IllegalArgumentException("Cliente inexistente o deshabilitado");
    }
    private static String ocultos(String csrf,String accion) { return "<input type='hidden' name='csrf' value='"+e(csrf)+"'><input type='hidden' name='accion' value='"+accion+"'>"; }
    private static void clientes(Connection c,PrintWriter w) throws SQLException {
        w.print("<label>Cliente<select name='cliente' required><option value=''>Seleccioná un cliente</option>");
        try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT u.id,u.nombre,u.correo FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id JOIN roles r ON r.id=ur.rol_id WHERE u.habilitado AND r.nombre='CLIENTE' ORDER BY u.nombre,u.id")) { while(rs.next()) w.print("<option value='"+rs.getLong(1)+"'>"+e(rs.getString(2))+" · "+e(rs.getString(3))+"</option>"); }
        w.print("</select></label>");
    }
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s) throws IOException {
        s.setContentType("text/html;charset=UTF-8"); s.setHeader("Cache-Control","no-store"); HttpSession ses=r.getSession(false);
        if(ses==null || !(ses.getAttribute("usuario") instanceof Long actor) || !(ses.getAttribute("csrf") instanceof String csrf)) { s.sendRedirect(r.getContextPath()+"/acceso"); return; }
        try(Connection c=AccesoDatos.conectar()) {
            boolean funcionario=rol(c,actor,"FUNCIONARIO"), cajero=rol(c,actor,"CAJERO");
            if(!funcionario&&!cajero) { s.sendError(403); return; }
            PrintWriter w=s.getWriter();
            w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Operaciones | MundoEmprendedor</title><link rel='stylesheet' href='estilos.css'></head><body><main class='acceso wrap'><a href='acceso'>← Volver a mi perfil</a><h1>Operaciones</h1>");
            if("ok".equals(campo(r,"mensaje"))) w.print("<p class='aviso' role='status'>Operación guardada.</p>");
            if("invalido".equals(campo(r,"mensaje"))) w.print("<p class='aviso' role='alert'>No se pudo guardar. Revisá los datos, el estado del cliente y que el registro siga activo.</p>");
            if(funcionario) {
                w.print("<section class='panel'><h2>Agregar cajero o cliente</h2><p>La cuenta se crea habilitada con el rol elegido.</p><form method='post'>"+ocultos(csrf,"usuario")+"<label>Nombre<input name='nombre' maxlength='100' required></label><label>Correo<input name='correo' type='email' maxlength='254' required></label><label>Contraseña inicial<input name='clave' type='password' minlength='12' maxlength='256' required></label><label>Rol<select name='rol'><option>CLIENTE</option><option>CAJERO</option></select></label><button class='button'>Crear usuario</button></form></section>");
                w.print("<section class='panel'><h2>Pizarra</h2><form method='post'>"+ocultos(csrf,"pizarraCrear")+"<label>Título<input name='titulo' maxlength='150' required></label><label>Contenido<textarea name='contenido' maxlength='5000' required></textarea></label><button class='button'>Publicar</button></form>");
                try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT id,titulo,contenido FROM pizarra WHERE activa ORDER BY id DESC")) { while(rs.next()) { long id=rs.getLong(1); w.print("<article class='usuario'><form method='post'>"+ocultos(csrf,"pizarraEditar")+"<input type='hidden' name='id' value='"+id+"'><label>Título<input name='titulo' maxlength='150' value='"+e(rs.getString(2))+"' required></label><label>Contenido<textarea name='contenido' maxlength='5000' required>"+e(rs.getString(3))+"</textarea></label><button>Guardar cambios</button></form><form method='post'>"+ocultos(csrf,"pizarraEliminar")+"<input type='hidden' name='id' value='"+id+"'><button>Eliminar</button></form></article>"); } } w.print("</section>");
            }
            for(String tipo:new String[]{"prestamos","dpf"}) {
                String titulo=tipo.equals("dpf")?"Depósitos a plazo fijo (DPF)":"Préstamos";
                w.print("<section class='panel'><h2>"+titulo+"</h2><p>Registro administrativo: estas operaciones no modifican el saldo de la cuenta.</p><form method='post'>"+ocultos(csrf,"crear")+"<input type='hidden' name='tipo' value='"+tipo+"'>"); clientes(c,w);
                w.print("<label>Monto<input type='number' name='monto' min='0.01' max='99999999999999.99' step='0.01' required></label><label>Detalle<input name='detalle' maxlength='500' required></label><button class='button'>Agregar</button></form>");
                try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT t.id,u.nombre,u.correo,t.monto,t.detalle FROM "+tipo+" t JOIN usuarios u ON u.id=t.cliente_id WHERE t.activo ORDER BY t.id DESC")) { while(rs.next()) { long id=rs.getLong(1); w.print("<article class='usuario'><strong>"+e(rs.getString(2))+" · "+e(rs.getString(3))+"</strong><form method='post'>"+ocultos(csrf,"editar")+"<input type='hidden' name='tipo' value='"+tipo+"'><input type='hidden' name='id' value='"+id+"'><label>Monto<input type='number' name='monto' min='0.01' max='99999999999999.99' step='0.01' value='"+rs.getBigDecimal(4)+"' required></label><label>Detalle<input name='detalle' maxlength='500' value='"+e(rs.getString(5))+"' required></label><button>Guardar cambios</button></form><form method='post'>"+ocultos(csrf,"eliminar")+"<input type='hidden' name='tipo' value='"+tipo+"'><input type='hidden' name='id' value='"+id+"'><button>Eliminar</button></form></article>"); } } w.print("</section>");
            }
            w.print("<section class='panel'><h2>Ajustar saldo</h2><p>Ingresá un importe positivo para sumar o negativo para restar. El ajuste queda registrado.</p><form method='post'>"+ocultos(csrf,"ajuste")); clientes(c,w); w.print("<label>Importe del ajuste<input type='number' name='monto' step='0.01' required></label><label>Motivo<input name='detalle' maxlength='500' required></label><button class='button'>Aplicar ajuste</button></form><h3>Saldos</h3>");
            try(Statement st=c.createStatement(); ResultSet rs=st.executeQuery("SELECT u.nombre,u.correo,c.saldo FROM cuentas c JOIN usuarios u ON u.id=c.cliente_id ORDER BY u.nombre")) { while(rs.next()) w.print("<p>"+e(rs.getString(1))+" · "+e(rs.getString(2))+": "+rs.getBigDecimal(3)+"</p>"); } w.print("</section>");
            if(funcionario) { w.print("<section class='panel'><h2>Asientos realizados</h2><p>Historial de operaciones realizadas por funcionarios y cajeros.</p>"); try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT a.id,a.fecha,u.nombre,a.accion,a.detalle FROM asientos a JOIN usuarios u ON u.id=a.actor_id ORDER BY a.id DESC")) { while(rs.next()) w.print("<article class='usuario'><strong>#"+rs.getLong(1)+" · "+e(rs.getString(4))+"</strong><p>"+e(rs.getString(2))+" · "+e(rs.getString(3))+"</p><p>"+e(rs.getString(5))+"</p></article>"); } w.print("</section>"); }
            w.print("</main></body></html>");
        } catch(Exception ex) { getServletContext().log("Error al mostrar operaciones",ex); if(!s.isCommitted()) s.sendError(500); }
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse s) throws IOException {
        r.setCharacterEncoding("UTF-8"); HttpSession ses=r.getSession(false);
        if(ses==null || !(ses.getAttribute("usuario") instanceof Long actor) || !(ses.getAttribute("csrf") instanceof String csrf) || !MessageDigest.isEqual(csrf.getBytes(StandardCharsets.UTF_8),campo(r,"csrf").getBytes(StandardCharsets.UTF_8))) { s.sendError(403); return; }
        try(Connection c=AccesoDatos.conectar()) {
            boolean funcionario=rol(c,actor,"FUNCIONARIO"), cajero=rol(c,actor,"CAJERO"); if(!funcionario&&!cajero) { s.sendError(403); return; }
            String a=campo(r,"accion"); if((a.equals("usuario")||a.startsWith("pizarra"))&&!funcionario) { s.sendError(403); return; }
            c.setAutoCommit(false);
            try {
                String detalle;
                if(a.equals("usuario")) {
                    String nombre=texto(r,"nombre",100), correo=texto(r,"correo",254).toLowerCase(Locale.ROOT), clave=r.getParameter("clave"), rol=campo(r,"rol");
                    if(!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || clave==null || clave.length()<12 || clave.length()>256 || !(rol.equals("CLIENTE")||rol.equals("CAJERO"))) throw new IllegalArgumentException();
                    long id; try(PreparedStatement p=c.prepareStatement("INSERT INTO usuarios(nombre,correo,clave_hash,habilitado) VALUES (?,?,?,TRUE) RETURNING id")) { p.setString(1,nombre); p.setString(2,correo); p.setString(3,AccesoDatos.hash(clave)); try(ResultSet rs=p.executeQuery()) { rs.next(); id=rs.getLong(1); } }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO usuario_rol(usuario_id,rol_id) SELECT ?,id FROM roles WHERE nombre=?")) { p.setLong(1,id); p.setString(2,rol); if(p.executeUpdate()!=1) throw new SQLException("Rol inexistente"); } detalle="Usuario "+id+", rol "+rol;
                } else if(a.startsWith("pizarra")) {
                    if(a.equals("pizarraCrear")) { try(PreparedStatement p=c.prepareStatement("INSERT INTO pizarra(titulo,contenido) VALUES (?,?) RETURNING id")) { p.setString(1,texto(r,"titulo",150)); p.setString(2,texto(r,"contenido",5000)); try(ResultSet rs=p.executeQuery()) { rs.next(); detalle="Publicación "+rs.getLong(1); } } }
                    else { long id=numero(r,"id"); String sql=a.equals("pizarraEditar")?"UPDATE pizarra SET titulo=?,contenido=? WHERE id=? AND activa":a.equals("pizarraEliminar")?"UPDATE pizarra SET activa=FALSE WHERE id=? AND activa":null; if(sql==null) throw new IllegalArgumentException(); try(PreparedStatement p=c.prepareStatement(sql)) { int i=1; if(a.equals("pizarraEditar")) { p.setString(i++,texto(r,"titulo",150)); p.setString(i++,texto(r,"contenido",5000)); } p.setLong(i,id); if(p.executeUpdate()!=1) throw new IllegalArgumentException(); } detalle="Publicación "+id; }
                } else if(a.equals("ajuste")) {
                    long id=numero(r,"cliente"); cliente(c,id); BigDecimal monto=dinero(r,"monto",false); String motivo=texto(r,"detalle",500);
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO cuentas(cliente_id,saldo) VALUES (?,?) ON CONFLICT(cliente_id) DO UPDATE SET saldo=cuentas.saldo+EXCLUDED.saldo RETURNING saldo")) { p.setLong(1,id); p.setBigDecimal(2,monto); try(ResultSet rs=p.executeQuery()) { rs.next(); detalle="Cliente "+id+", ajuste "+monto.toPlainString()+", saldo resultante "+rs.getBigDecimal(1).toPlainString()+", motivo: "+motivo; } }
                } else if(a.equals("crear")||a.equals("editar")||a.equals("eliminar")) {
                    String tipo=campo(r,"tipo"); if(!tipo.equals("prestamos")&&!tipo.equals("dpf")) throw new IllegalArgumentException();
                    if(a.equals("crear")) { long id=numero(r,"cliente"); cliente(c,id); BigDecimal monto=dinero(r,"monto",true); String desc=texto(r,"detalle",500); try(PreparedStatement p=c.prepareStatement("INSERT INTO "+tipo+"(cliente_id,monto,detalle) VALUES (?,?,?) RETURNING id")) { p.setLong(1,id); p.setBigDecimal(2,monto); p.setString(3,desc); try(ResultSet rs=p.executeQuery()) { rs.next(); detalle=tipo+" "+rs.getLong(1)+", cliente "+id+", monto "+monto+", detalle: "+desc; } } }
                    else { long id=numero(r,"id"); String sql=a.equals("editar")?"UPDATE "+tipo+" SET monto=?,detalle=? WHERE id=? AND activo RETURNING cliente_id,monto,detalle":"UPDATE "+tipo+" SET activo=FALSE WHERE id=? AND activo RETURNING cliente_id,monto,detalle"; try(PreparedStatement p=c.prepareStatement(sql)) { int i=1; if(a.equals("editar")) { p.setBigDecimal(i++,dinero(r,"monto",true)); p.setString(i++,texto(r,"detalle",500)); } p.setLong(i,id); try(ResultSet rs=p.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException(); detalle=tipo+" "+id+", cliente "+rs.getLong(1)+", monto "+rs.getBigDecimal(2)+", detalle: "+rs.getString(3); } } }
                } else throw new IllegalArgumentException();
                asiento(c,actor,a,detalle); c.commit(); s.sendRedirect(r.getContextPath()+"/operaciones?mensaje=ok");
            } catch(IllegalArgumentException|SQLException ex) { c.rollback(); getServletContext().log("Operación rechazada",ex); s.sendRedirect(r.getContextPath()+"/operaciones?mensaje=invalido"); }
        } catch(Exception ex) { getServletContext().log("Error al procesar operación",ex); s.sendError(500); }
    }
}
