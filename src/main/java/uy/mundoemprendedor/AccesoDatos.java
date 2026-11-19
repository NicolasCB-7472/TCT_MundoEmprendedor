package uy.mundoemprendedor;

import java.sql.*;
import java.util.Properties;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class AccesoDatos {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERACIONES = 310000;
    static Connection conectar() throws Exception {
        Class.forName("org.postgresql.Driver");
        Properties p = new Properties();
        p.setProperty("user", System.getenv("DB_USER"));
        p.setProperty("password", System.getenv("DB_PASSWORD"));
        return DriverManager.getConnection(System.getenv("DB_URL"), p);
    }
    static String hash(String clave) throws Exception {
        byte[] sal = new byte[16]; RANDOM.nextBytes(sal);
        return ITERACIONES + ":" + Base64.getEncoder().encodeToString(sal) + ":" + Base64.getEncoder().encodeToString(derivar(clave, sal, ITERACIONES));
    }
    static boolean verificar(String clave, String guardada) throws Exception {
        String[] partes = guardada.split(":");
        return MessageDigest.isEqual(Base64.getDecoder().decode(partes[2]), derivar(clave, Base64.getDecoder().decode(partes[1]), Integer.parseInt(partes[0])));
    }
    private static byte[] derivar(String clave, byte[] sal, int iteraciones) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    static void iniciar() throws Exception {
        try (Connection c = conectar(); Statement s = c.createStatement()) {
            c.setAutoCommit(false);
            s.execute("CREATE TABLE IF NOT EXISTS usuarios (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, nombre VARCHAR(100) NOT NULL, correo VARCHAR(254) NOT NULL UNIQUE, clave_hash TEXT NOT NULL, habilitado BOOLEAN NOT NULL DEFAULT FALSE)");
            s.execute("ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS pendiente BOOLEAN NOT NULL DEFAULT FALSE");
            s.execute("CREATE TABLE IF NOT EXISTS roles (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, nombre VARCHAR(50) NOT NULL UNIQUE)");
            s.execute("CREATE TABLE IF NOT EXISTS usuario_rol (usuario_id BIGINT NOT NULL REFERENCES usuarios(id), rol_id BIGINT NOT NULL REFERENCES roles(id), PRIMARY KEY(usuario_id, rol_id))");
            s.execute("CREATE TABLE IF NOT EXISTS auditoria_acceso (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, actor_id BIGINT REFERENCES usuarios(id), accion VARCHAR(50) NOT NULL, detalle TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS pizarra (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, titulo VARCHAR(150) NOT NULL, contenido TEXT NOT NULL, activa BOOLEAN NOT NULL DEFAULT TRUE)");
            s.execute("CREATE TABLE IF NOT EXISTS prestamos (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, cliente_id BIGINT NOT NULL REFERENCES usuarios(id), monto NUMERIC(16,2) NOT NULL CHECK (monto > 0), detalle VARCHAR(500) NOT NULL, activo BOOLEAN NOT NULL DEFAULT TRUE)");
            s.execute("CREATE TABLE IF NOT EXISTS dpf (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, cliente_id BIGINT NOT NULL REFERENCES usuarios(id), monto NUMERIC(16,2) NOT NULL CHECK (monto > 0), detalle VARCHAR(500) NOT NULL, activo BOOLEAN NOT NULL DEFAULT TRUE)");
            s.execute("CREATE TABLE IF NOT EXISTS cuentas (cliente_id BIGINT PRIMARY KEY REFERENCES usuarios(id), saldo NUMERIC(16,2) NOT NULL DEFAULT 0)");
            s.execute("CREATE TABLE IF NOT EXISTS asientos (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, actor_id BIGINT NOT NULL REFERENCES usuarios(id), accion VARCHAR(50) NOT NULL, detalle TEXT NOT NULL)");
            for (String rol : new String[]{"ADMIN", "FUNCIONARIO", "AUDITOR", "CAJERO", "CLIENTE"}) {
                try (PreparedStatement p = c.prepareStatement("INSERT INTO roles(nombre) VALUES (?) ON CONFLICT DO NOTHING")) { p.setString(1, rol); p.executeUpdate(); }
            }
            String clave = System.getenv("DEV_PASSWORD");
            if ("true".equalsIgnoreCase(System.getenv("DEV_SEED")) && clave != null && clave.length() >= 12) {
                String dominio = System.getenv().getOrDefault("DEV_EMAIL_DOMAIN", "ejemplo.local");
                for (String rol : new String[]{"ADMIN", "FUNCIONARIO", "AUDITOR", "CAJERO", "CLIENTE"}) {
                    String correo = rol.toLowerCase(java.util.Locale.ROOT) + "@" + dominio.toLowerCase(java.util.Locale.ROOT);
                    int creado;
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO usuarios(nombre, correo, clave_hash, habilitado) VALUES (?, ?, ?, TRUE) ON CONFLICT (correo) DO NOTHING")) {
                        p.setString(1, rol); p.setString(2, correo); p.setString(3, hash(clave)); creado = p.executeUpdate();
                    }
                    if (creado == 1) try (PreparedStatement p = c.prepareStatement("INSERT INTO usuario_rol(usuario_id, rol_id) SELECT u.id, r.id FROM usuarios u, roles r WHERE u.correo = ? AND r.nombre = ? ON CONFLICT DO NOTHING")) { p.setString(1, correo); p.setString(2, rol); p.executeUpdate(); }
                }
            }
            c.commit();
        }
    }
}
