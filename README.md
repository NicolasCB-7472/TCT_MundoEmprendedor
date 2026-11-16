# MundoEmprendedor

Base inicial de desarrollo con Java 25, Servlets y JSP en Tomcat, y PostgreSQL, coordinados con Docker Compose.

## Iniciar

Con Docker Desktop iniciado, desde esta carpeta ejecutar:

```bash
docker compose up --build
```

Abrir http://localhost:8080. La luz del pie comprueba la conexión desde la aplicación mediante una consulta a PostgreSQL y se actualiza cada 30 segundos. Verde indica conexión; rojo, que no se pudo verificar.

Para detener los servicios: `docker compose down`. Los datos permanecen en el volumen `postgres_data`. La base se crea vacía: el modelo y las tablas se incorporarán en una etapa posterior.

Las credenciales predeterminadas de `compose.yaml` son solo para desarrollo local. Para cambiarlas antes del primer inicio, crear un archivo `.env` (no se comparte en el repositorio):

```dotenv
POSTGRES_DB=mundoemprendedor
POSTGRES_USER=mundo
POSTGRES_PASSWORD=una_clave_local
```

PostgreSQL aplica estas variables de inicialización solo cuando el volumen está vacío. Cambiarlas después no modifica automáticamente el usuario o la contraseña ya existentes. El puerto de la base no se publica en la computadora; la aplicación se conecta por la red interna de Compose.
