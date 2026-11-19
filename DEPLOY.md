# Despliegue de MundoEmprendedor

Esta guía describe el uso de Docker Compose para ejecutar el proyecto en un equipo de desarrollo. Se requiere Docker Desktop iniciado y el complemento Docker Compose disponible.

## 1. Preparar la configuración

Desde la carpeta raíz del proyecto, crear un archivo `.env` local. Por ejemplo:

```dotenv
POSTGRES_DB=mundoemprendedor
POSTGRES_USER=mundo
POSTGRES_PASSWORD=mundo_local
DEV_SEED=true
DEV_PASSWORD=una_clave_local_larga
DEV_EMAIL_DOMAIN=ejemplo.local
```

La contraseña de las cuentas de prueba debe tener al menos 12 caracteres. El archivo `.env` queda fuera de Git. Las credenciales y cuentas de ejemplo son solo para desarrollo. Consultá el [README](README.md) para conocer las cuentas y cómo se crean.

PostgreSQL usa las credenciales de inicialización únicamente al crear un volumen nuevo. Cambiar `POSTGRES_PASSWORD` después no cambia la contraseña almacenada en una base existente. Del mismo modo, cambiar `DEV_PASSWORD` no modifica las cuentas de prueba ya creadas.

## 2. Iniciar y desplegar localmente

Construir la imagen e iniciar los servicios en segundo plano:

```bash
docker compose up --build -d
```

Abrir [http://localhost:8080](http://localhost:8080); el acceso está en [http://localhost:8080/acceso](http://localhost:8080/acceso). La aplicación espera a que la base esté disponible y crea las tablas de acceso si aún no existen.

Para volver a desplegar cambios del código, ejecutar nuevamente `docker compose up --build -d` desde la carpeta del proyecto. Los datos de PostgreSQL permanecen en el volumen `postgres_data`.

## 3. Consultar el estado y los registros

```bash
docker compose ps
docker compose logs -f app
docker compose logs -f db
```

Para dejar de seguir los registros, presionar `Ctrl+C`. El endpoint [http://localhost:8080/salud-db](http://localhost:8080/salud-db) informa si la aplicación puede consultar la base de datos.

## 4. Detener y volver a iniciar

Para detener los contenedores sin eliminarlos:

```bash
docker compose stop
```

Para iniciarlos nuevamente:

```bash
docker compose start
```

Para detener y retirar los contenedores y la red, conservando el volumen con los datos:

```bash
docker compose down
```

Después de `down`, usar `docker compose up -d` para volver a iniciarlos. La opción `--build` permite reconstruir la aplicación si hubo cambios.

## Uso fuera del entorno local

La configuración actual está orientada al desarrollo y no constituye por sí sola un despliegue de producción. Antes de publicar el sistema se necesitan, entre otras cosas, credenciales seguras, HTTPS, copias de seguridad, gestión de secretos y una revisión de seguridad; no habilites las cuentas de prueba en ese entorno.
