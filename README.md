# MundoEmprendedor

Base inicial de desarrollo con Java 25, Servlets y JSP en Tomcat, y PostgreSQL, coordinados con Docker Compose.

## Iniciar

Con Docker Desktop iniciado, desde esta carpeta ejecutar:

```bash
docker compose up --build
```

Abrir http://localhost:8080. La luz del pie comprueba la conexión desde la aplicación mediante una consulta a PostgreSQL y se actualiza cada 30 segundos. Verde indica conexión; rojo, que no se pudo verificar.

Para detener los servicios: `docker compose down`. Los datos permanecen en el volumen `postgres_data`. Al iniciar la aplicación se crean las tablas necesarias para gestionar el acceso.

Las credenciales predeterminadas de `compose.yaml` son solo para desarrollo local. Para cambiarlas antes del primer inicio, crear un archivo `.env` (no se comparte en el repositorio):

```dotenv
POSTGRES_DB=mundoemprendedor
POSTGRES_USER=mundo
POSTGRES_PASSWORD=una_clave_local
```

PostgreSQL aplica estas variables de inicialización solo cuando el volumen está vacío. Cambiarlas después no modifica automáticamente el usuario o la contraseña ya existentes. El puerto de la base no se publica en la computadora; la aplicación se conecta por la red interna de Compose.

## Acceso y administración de usuarios

La aplicación crea las tablas de usuarios, roles y auditoría al iniciarse, sin borrar datos existentes. Para cargar cuentas de desarrollo, crear o editar el archivo `.env` antes de iniciar Compose:

```dotenv
DEV_SEED=true
DEV_PASSWORD=una_clave_local_larga
DEV_EMAIL_DOMAIN=ejemplo.local
```

La contraseña debe tener al menos 12 caracteres. En el primer inicio con esta opción se crean, si no existen, las cuentas `admin@ejemplo.local`, `funcionario@ejemplo.local`, `auditor@ejemplo.local`, `cajero@ejemplo.local` y `cliente@ejemplo.local`, todas con la contraseña configurada y su rol correspondiente. El dominio puede cambiarse con `DEV_EMAIL_DOMAIN`. Estos datos son exclusivamente para desarrollo; no usar esta opción en producción. Cambiar la contraseña configurada después de crear las cuentas no modifica sus contraseñas existentes. Las cuentas existentes no se alteran durante la carga inicial.

Entrar desde «Iniciar sesión». El administrador puede crear roles, asignarlos a usuarios y habilitarlos o deshabilitarlos. Un rol creado no concede permisos por sí mismo: sus permisos deben programarse cuando se implementen las funciones correspondientes. Desde la página principal una persona puede registrarse como cliente. Su cuenta recibe el rol CLIENTE y queda pendiente de habilitación; un administrador debe habilitarla antes de que pueda iniciar sesión. El usuario deshabilitado pierde el acceso en su siguiente solicitud. Los cambios de roles y habilitación quedan registrados en la tabla de auditoría.

Desde `/auditoria`, el auditor puede consultar clientes, cajeros, funcionarios, cuentas en UYU/USD/eGC y movimientos de clientes. Puede bloquear o desbloquear usuarios y cuentas; una cuenta bloqueada no permite nuevas operaciones con esa moneda. Las solicitudes de registro pendientes solo se habilitan desde la administración de usuarios. También puede marcar movimientos para revisión y quitar esa marca; esta acción no cancela ni revierte operaciones ya ejecutadas. Los cambios de acceso se registran en `auditoria_acceso` y los de cuentas y movimientos en `asientos`. El administrador conserva estas herramientas en `/administracion`.

Las páginas y direcciones disponibles están documentadas en [PAGES.md](PAGES.md).

Para instrucciones de inicio, parada y despliegue local, consultá [DEPLOY.md](DEPLOY.md).

## Operaciones de funcionario y cajero

Desde el perfil, los usuarios habilitados con rol FUNCIONARIO o CAJERO pueden ingresar a `/operaciones`. El funcionario puede crear cuentas habilitadas de cliente o cajero y administrar las publicaciones de la pizarra. Ambos roles pueden crear, consultar, editar y dar de baja registros de préstamos y depósitos a plazo fijo (DPF), así como ajustar el saldo de clientes habilitados. El funcionario puede consultar el historial de asientos de ambos roles.

Los préstamos y DPF son registros administrativos de monto y detalle en UYU: no generan movimientos de dinero ni calculan intereses, vencimientos o cuotas. Las bajas son lógicas y los registros permanecen en la base. Cada ajuste indica un importe con signo y un motivo; se admite saldo negativo. Los saldos anteriores sin moneda se interpretan como UYU. Los asientos registran el actor y el resultado de cada operación, en la misma transacción.

Las cuentas creadas por funcionarios quedan habilitadas inmediatamente y reciben una contraseña inicial ingresada por el funcionario. No hay recuperación ni cambio de contraseña implementados todavía.

## Banca de clientes

Desde el perfil, el cliente habilitado puede acceder a `/banca`, consultar sus saldos en UYU, USD y eGC, depositar efectivo en UYU o USD, depositar eGC, transferir a otro cliente por correo y convertir entre monedas. Las transferencias y conversiones requieren saldo suficiente. El cliente recibe una única bonificación inicial de 100 eGC, también aplicada una vez a clientes ya existentes. El historial permite filtrar movimientos y solicitudes; los ajustes nuevos del funcionario y cajero también aparecen allí. Los movimientos anteriores a esta funcionalidad no se reconstruyen.

Las solicitudes de DPF y préstamos se expresan en UYU. El administrador configura en Banca los umbrales de autoaprobación: de 100 a 50.000 UYU para DPF y de 1.000 a 50.000 UYU para préstamos. Las solicitudes iguales o inferiores al umbral se aprueban automáticamente; las superiores quedan pendientes para que un funcionario las apruebe o rechace. Se pueden solicitar montos por encima de 50.000 UYU, que requieren aprobación. La aprobación crea el registro administrativo habitual, sin alterar el saldo. Los valores iniciales son 100 y 1.000 UYU respectivamente.

Un funcionario configura cuántos UYU vale un USD y un eGC antes de poder convertir. La conversión usa esas cotizaciones para calcular equivalencias, redondea a dos decimales y registra las tasas utilizadas. Las cotizaciones se ingresan manualmente y no representan necesariamente valores reales. El historial de decisiones y movimientos es individual para cada cliente.
