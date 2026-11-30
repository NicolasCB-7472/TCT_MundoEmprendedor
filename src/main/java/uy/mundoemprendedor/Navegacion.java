package uy.mundoemprendedor;

import java.io.PrintWriter;

final class Navegacion {
    static void mostrar(PrintWriter w, boolean banca, boolean operaciones, boolean admin, boolean auditor, String actual) {
        w.print("<nav class='navegacion' aria-label='Navegación principal'>");
        enlace(w, "acceso", "👤 Mi perfil", actual);
        if (banca) enlace(w, "banca", "🏦 Banca", actual);
        if (operaciones) enlace(w, "operaciones", "📋 Operaciones", actual);
        if (auditor) enlace(w, "auditoria", "🔍 Auditoría", actual);
        if (admin) enlace(w, "administracion", "🛡️ Administración", actual);
        if (admin) enlace(w, "integraciones", "🔗 Integraciones", actual);
        w.print("</nav>");
    }
    private static void enlace(PrintWriter w, String destino, String texto, String actual) {
        w.print("<a class='nav-" + destino + "' href='" + destino + "'" + (destino.equals(actual) ? " aria-current='page'" : "") + ">" + texto + "</a>");
    }
}
