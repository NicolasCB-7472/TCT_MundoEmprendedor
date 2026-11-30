package uy.mundoemprendedor;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;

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
    private static BigDecimal aplicarProducto(Connection c,long cliente,String tipo,BigDecimal monto) throws SQLException {
        BigDecimal cambio=tipo.equals("dpf")?monto.negate():monto;
        try(PreparedStatement p=c.prepareStatement("UPDATE cuentas SET saldo=saldo+? WHERE cliente_id=? AND NOT bloqueada AND (? >= 0 OR saldo >= ?) RETURNING saldo")) {
            p.setBigDecimal(1,cambio); p.setLong(2,cliente); p.setBigDecimal(3,cambio); p.setBigDecimal(4,monto);
            try(ResultSet rs=p.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException("Cuenta inexistente o saldo insuficiente"); return rs.getBigDecimal(1); }
        }
    }
    private static void movimientoProducto(Connection c,long cliente,String detalle) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("INSERT INTO movimientos_cliente(cliente_id,tipo,detalle) VALUES (?,'SOLICITUD',?)")) { p.setLong(1,cliente); p.setString(2,detalle); p.executeUpdate(); }
    }
    private static String ocultos(String csrf,String accion) { return "<input type='hidden' name='csrf' value='"+e(csrf)+"'><input type='hidden' name='accion' value='"+accion+"'>"; }
    private static String campos(ResultSet rs) throws SQLException {
        String[] nombres={"direccion","categoria","fecha_operativa","fecha_valor","garantia"};
        String[] etiquetas={"Dirección","Categoría","Fecha operativa","Fecha valor","Garantía"};
        StringBuilder html=new StringBuilder();
        for(int i=0;i<nombres.length;i++) html.append("<label>").append(etiquetas[i]).append("<input name='").append(nombres[i]).append("' type='").append(i==2||i==3?"date":"text").append("' maxlength='").append(i==1?100:250).append("' value='").append(rs==null?"":e(rs.getString(nombres[i]))).append("'></label>");
        return html.toString();
    }
    private static int guardarCampos(PreparedStatement p, int i, HttpServletRequest r) throws SQLException {
        for(String n:new String[]{"direccion","categoria"}) { String v=campo(r,n); if(v.length()>(n.equals("categoria")?100:250)) throw new IllegalArgumentException(); p.setString(i++,v.isEmpty()?null:v); }
        for(String n:new String[]{"fecha_operativa","fecha_valor"}) { String v=campo(r,n); try { p.setDate(i++,v.isEmpty()?null:java.sql.Date.valueOf(v)); } catch(IllegalArgumentException ex) { throw new IllegalArgumentException("Fecha inválida",ex); } }
        String garantia=campo(r,"garantia"); if(garantia.length()>250) throw new IllegalArgumentException(); p.setString(i++,garantia.isEmpty()?null:garantia); return i;
    }
    private static void clientes(Connection c,PrintWriter w) throws SQLException {
        w.print("<label>Cliente<select name='cliente' required><option value=''>Seleccioná un cliente</option>");
        try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT u.id,u.nombre,u.correo FROM usuarios u JOIN usuario_rol ur ON ur.usuario_id=u.id JOIN roles r ON r.id=ur.rol_id WHERE u.habilitado AND r.nombre='CLIENTE' ORDER BY u.nombre,u.id")) { while(rs.next()) w.print("<option value='"+rs.getLong(1)+"'>"+e(rs.getString(2))+" · "+e(rs.getString(3))+"</option>"); }
        w.print("</select></label>");
    }
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s) throws IOException {
        s.setContentType("text/html;charset=UTF-8"); s.setHeader("Cache-Control","no-store"); HttpSession ses=r.getSession(false);
        if(ses==null || !(ses.getAttribute("usuario") instanceof Long actor) || !(ses.getAttribute("csrf") instanceof String csrf)) { s.sendRedirect(r.getContextPath()+"/acceso"); return; }
        try(Connection c=AccesoDatos.conectar()) {
            boolean funcionario=rol(c,actor,"FUNCIONARIO");
            if(!funcionario) { s.sendError(403); return; }
            PrintWriter w=s.getWriter();
            w.print("<!doctype html><html lang='es'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Operaciones | MundoEmprendedor</title><link rel='stylesheet' href='estilos.css'></head><body><main class='acceso wrap'><h1>Operaciones</h1>");
            Navegacion.mostrar(w,true,true,rol(c,actor,"ADMIN"),rol(c,actor,"AUDITOR"),"operaciones");
            if("ok".equals(campo(r,"mensaje"))) w.print("<p class='aviso' role='status'>Operación guardada.</p>");
            if("invalido".equals(campo(r,"mensaje"))) w.print("<p class='aviso' role='alert'>No se pudo guardar. Revisá los datos, el saldo del cliente y que el registro siga activo.</p>");
            for(String tipo:new String[]{"prestamos","dpf"}) {
                String titulo=tipo.equals("dpf")?"Depósitos a plazo fijo (DPF)":"Préstamos";
                w.print("<section class='panel producto-panel'><h2>"+titulo+"</h2><p>"+(tipo.equals("dpf")?"Al crear el DPF, el importe se descuenta del saldo en pesos del cliente.":"Al crear el préstamo, el importe se acredita al saldo en pesos del cliente.")+" Las ediciones y eliminaciones posteriores son administrativas y no modifican el saldo.</p><form class='producto-form' method='post'>"+ocultos(csrf,"crear")+"<input type='hidden' name='tipo' value='"+tipo+"'><div class='producto-campos'>"); clientes(c,w);
                w.print("<label>Monto<input type='number' name='monto' min='0.01' max='99999999999999.99' step='0.01' required></label><label>Detalle<input name='detalle' maxlength='500' required></label>"+campos(null)+"</div><button class='button'>Guardar operación</button></form>");
                try(Statement st=c.createStatement();ResultSet rs=st.executeQuery("SELECT t.id,u.nombre,u.correo,t.monto,t.detalle,t.direccion,t.categoria,t.fecha_operativa,t.fecha_valor,t.garantia FROM "+tipo+" t JOIN usuarios u ON u.id=t.cliente_id WHERE t.activo ORDER BY t.id DESC")) { while(rs.next()) { long id=rs.getLong(1); w.print("<article class='usuario'><strong>"+e(rs.getString(2))+" · "+e(rs.getString(3))+"</strong><form class='producto-form producto-edicion' method='post'>"+ocultos(csrf,"editar")+"<input type='hidden' name='tipo' value='"+tipo+"'><input type='hidden' name='id' value='"+id+"'><div class='producto-campos'><label>Monto<input type='number' name='monto' min='0.01' max='99999999999999.99' step='0.01' value='"+rs.getBigDecimal(4)+"' required></label><label>Detalle<input name='detalle' maxlength='500' value='"+e(rs.getString(5))+"' required></label>"+campos(rs)+"</div><button>Guardar cambios</button></form><form method='post'>"+ocultos(csrf,"eliminar")+"<input type='hidden' name='tipo' value='"+tipo+"'><input type='hidden' name='id' value='"+id+"'><button>Eliminar</button></form></article>"); } } w.print("</section>");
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
            boolean funcionario=rol(c,actor,"FUNCIONARIO"); if(!funcionario) { s.sendError(403); return; }
            String a=campo(r,"accion");
            c.setAutoCommit(false);
            try {
                String detalle;
                if(a.equals("ajuste")) {
                    long id=numero(r,"cliente"); cliente(c,id); BigDecimal monto=dinero(r,"monto",false); String motivo=texto(r,"detalle",500);
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO cuentas(cliente_id,saldo) VALUES (?,?) ON CONFLICT(cliente_id) DO UPDATE SET saldo=cuentas.saldo+EXCLUDED.saldo WHERE NOT cuentas.bloqueada RETURNING saldo")) { p.setLong(1,id); p.setBigDecimal(2,monto); try(ResultSet rs=p.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException("La cuenta está bloqueada"); detalle="Cliente "+id+", ajuste "+monto.toPlainString()+", saldo resultante "+rs.getBigDecimal(1).toPlainString()+", motivo: "+motivo; } }
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO movimientos_cliente(cliente_id,tipo,detalle) VALUES (?,'AJUSTE',?)")) { p.setLong(1,id); p.setString(2,detalle+" UYU"); p.executeUpdate(); }
                } else if(a.equals("crear")||a.equals("editar")||a.equals("eliminar")) {
                    String tipo=campo(r,"tipo"); if(!tipo.equals("prestamos")&&!tipo.equals("dpf")) throw new IllegalArgumentException();
                    if(a.equals("crear")) { long id=numero(r,"cliente"); cliente(c,id); BigDecimal monto=dinero(r,"monto",true); String desc=texto(r,"detalle",500); try(PreparedStatement p=c.prepareStatement("INSERT INTO "+tipo+"(cliente_id,monto,detalle,direccion,categoria,fecha_operativa,fecha_valor,garantia) VALUES (?,?,?,?,?,?,?,?) RETURNING id")) { p.setLong(1,id); p.setBigDecimal(2,monto); p.setString(3,desc); guardarCampos(p,4,r); try(ResultSet rs=p.executeQuery()) { rs.next(); long producto=rs.getLong(1); BigDecimal saldo=aplicarProducto(c,id,tipo,monto); String movimiento=(tipo.equals("dpf")?"Constitución de DPF: -":"Desembolso de préstamo: +")+monto.toPlainString()+" UYU; saldo: "+saldo.toPlainString()+" UYU"; movimientoProducto(c,id,movimiento); detalle=tipo+" "+producto+", cliente "+id+", "+movimiento+", detalle: "+desc; } } }
                    else { long id=numero(r,"id"); String sql=a.equals("editar")?"UPDATE "+tipo+" SET monto=?,detalle=?,direccion=?,categoria=?,fecha_operativa=?,fecha_valor=?,garantia=? WHERE id=? AND activo RETURNING cliente_id,monto,detalle":"UPDATE "+tipo+" SET activo=FALSE WHERE id=? AND activo RETURNING cliente_id,monto,detalle"; try(PreparedStatement p=c.prepareStatement(sql)) { int i=1; if(a.equals("editar")) { p.setBigDecimal(i++,dinero(r,"monto",true)); p.setString(i++,texto(r,"detalle",500)); i=guardarCampos(p,i,r); } p.setLong(i,id); try(ResultSet rs=p.executeQuery()) { if(!rs.next()) throw new IllegalArgumentException(); detalle=tipo+" "+id+", cliente "+rs.getLong(1)+", monto "+rs.getBigDecimal(2)+", detalle: "+rs.getString(3); } } }
                } else throw new IllegalArgumentException();
                asiento(c,actor,a,detalle); c.commit(); s.sendRedirect(r.getContextPath()+"/operaciones?mensaje=ok");
            } catch(IllegalArgumentException|SQLException ex) { c.rollback(); getServletContext().log("Operación rechazada",ex); s.sendRedirect(r.getContextPath()+"/operaciones?mensaje=invalido"); }
        } catch(Exception ex) { getServletContext().log("Error al procesar operación",ex); s.sendError(500); }
    }
}
