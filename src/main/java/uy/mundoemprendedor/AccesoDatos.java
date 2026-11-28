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
            for (String tabla : new String[]{"prestamos", "dpf"}) {
                s.execute("ALTER TABLE " + tabla + " ADD COLUMN IF NOT EXISTS direccion VARCHAR(250), ADD COLUMN IF NOT EXISTS categoria VARCHAR(100), ADD COLUMN IF NOT EXISTS fecha_operativa DATE, ADD COLUMN IF NOT EXISTS fecha_valor DATE, ADD COLUMN IF NOT EXISTS garantia VARCHAR(250)");
            }
            s.execute("CREATE TABLE IF NOT EXISTS cuentas (cliente_id BIGINT PRIMARY KEY REFERENCES usuarios(id), saldo NUMERIC(16,2) NOT NULL DEFAULT 0)");
            s.execute("ALTER TABLE cuentas ADD COLUMN IF NOT EXISTS bloqueada BOOLEAN NOT NULL DEFAULT FALSE");
            s.execute("CREATE TABLE IF NOT EXISTS asientos (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, actor_id BIGINT NOT NULL REFERENCES usuarios(id), accion VARCHAR(50) NOT NULL, detalle TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS saldos_divisas (cliente_id BIGINT NOT NULL REFERENCES usuarios(id), moneda VARCHAR(3) NOT NULL CHECK(moneda IN ('USD','EGC')), saldo NUMERIC(16,2) NOT NULL DEFAULT 0, PRIMARY KEY(cliente_id,moneda))");
            s.execute("ALTER TABLE saldos_divisas ADD COLUMN IF NOT EXISTS bloqueada BOOLEAN NOT NULL DEFAULT FALSE");
            s.execute("CREATE TABLE IF NOT EXISTS movimientos_cliente (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, cliente_id BIGINT NOT NULL REFERENCES usuarios(id), tipo VARCHAR(40) NOT NULL, detalle TEXT NOT NULL)");
            s.execute("ALTER TABLE movimientos_cliente ADD COLUMN IF NOT EXISTS bloqueada BOOLEAN NOT NULL DEFAULT FALSE");
            s.execute("CREATE TABLE IF NOT EXISTS parametros_banca (id INTEGER PRIMARY KEY CHECK(id=1), umbral_dpf NUMERIC(16,2) NOT NULL CHECK(umbral_dpf BETWEEN 100 AND 50000), umbral_prestamo NUMERIC(16,2) NOT NULL CHECK(umbral_prestamo BETWEEN 1000 AND 50000), uyu_por_usd NUMERIC(16,6), uyu_por_egc NUMERIC(16,6))");
            s.execute("INSERT INTO parametros_banca(id,umbral_dpf,umbral_prestamo) VALUES (1,100,1000) ON CONFLICT DO NOTHING");
            s.execute("CREATE TABLE IF NOT EXISTS solicitudes_cliente (id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, cliente_id BIGINT NOT NULL REFERENCES usuarios(id), tipo VARCHAR(10) NOT NULL CHECK(tipo IN ('DPF','PRESTAMO')), monto NUMERIC(16,2) NOT NULL CHECK(monto > 0), detalle VARCHAR(500) NOT NULL, estado VARCHAR(15) NOT NULL CHECK(estado IN ('PENDIENTE','APROBADA','RECHAZADA')), fecha TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, decidido_por BIGINT REFERENCES usuarios(id), fecha_decision TIMESTAMPTZ)");
            s.execute("CREATE OR REPLACE FUNCTION inicializar_cliente_banca() RETURNS TRIGGER LANGUAGE plpgsql AS $$ BEGIN IF EXISTS (SELECT 1 FROM roles WHERE id=NEW.rol_id AND nombre='CLIENTE') THEN INSERT INTO cuentas(cliente_id,saldo) VALUES(NEW.usuario_id,0) ON CONFLICT DO NOTHING; INSERT INTO saldos_divisas(cliente_id,moneda,saldo) VALUES(NEW.usuario_id,'USD',0) ON CONFLICT DO NOTHING; INSERT INTO saldos_divisas(cliente_id,moneda,saldo) VALUES(NEW.usuario_id,'EGC',100) ON CONFLICT DO NOTHING; IF FOUND THEN INSERT INTO movimientos_cliente(cliente_id,tipo,detalle) VALUES(NEW.usuario_id,'BONIFICACION','Bonificación inicial: 100.00 eGC'); END IF; END IF; RETURN NEW; END $$");
            s.execute("DROP TRIGGER IF EXISTS iniciar_banca_cliente ON usuario_rol");
            s.execute("CREATE TRIGGER iniciar_banca_cliente AFTER INSERT ON usuario_rol FOR EACH ROW EXECUTE FUNCTION inicializar_cliente_banca()");
            for (String rol : new String[]{"ADMIN", "FUNCIONARIO", "AUDITOR", "CAJERO", "CLIENTE"}) {
                try (PreparedStatement p = c.prepareStatement("INSERT INTO roles(nombre) VALUES (?) ON CONFLICT DO NOTHING")) { p.setString(1, rol); p.executeUpdate(); }
            }
            s.execute("INSERT INTO cuentas(cliente_id,saldo) SELECT ur.usuario_id,0 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE r.nombre='CLIENTE' ON CONFLICT DO NOTHING");
            s.execute("INSERT INTO saldos_divisas(cliente_id,moneda,saldo) SELECT ur.usuario_id,'USD',0 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE r.nombre='CLIENTE' ON CONFLICT DO NOTHING");
            s.execute("WITH nuevos AS (INSERT INTO saldos_divisas(cliente_id,moneda,saldo) SELECT ur.usuario_id,'EGC',100 FROM usuario_rol ur JOIN roles r ON r.id=ur.rol_id WHERE r.nombre='CLIENTE' ON CONFLICT DO NOTHING RETURNING cliente_id) INSERT INTO movimientos_cliente(cliente_id,tipo,detalle) SELECT cliente_id,'BONIFICACION','Bonificación inicial: 100.00 eGC' FROM nuevos");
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
