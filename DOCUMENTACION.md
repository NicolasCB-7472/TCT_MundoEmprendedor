**MundoEmprendedor**

**Índice**

1. Descripción
2. Qué ofrece la aplicación
   2.1. Límites actuales
3. Cómo se usan las funciones principales
   3.1. Ingresar y solicitar una cuenta
   3.2. Registrar una operación
   3.3. Comprobar la conexión con la base de datos
   3.4. Funciones disponibles según el perfil
      3.4.1. Administrador
      3.4.2. Funcionario
      3.4.3. Cajero
      3.4.4. Cliente
      3.4.5. Auditor
      3.4.6. Funciones generales
4. Tecnologías y conceptos técnicos
   4.1. Java: las instrucciones del servidor
   4.2. Servlet: quien atiende una consulta
   4.3. La página: JSP, HTML, CSS y JavaScript
   4.4. PostgreSQL: el lugar donde se guardan los datos
   4.5. JDBC: el puente entre Java y la base de datos
   4.6. Maven y archivo WAR: preparar la aplicación
   4.7. Tomcat: el programa que muestra la aplicación en la web
   4.8. Docker y Docker Compose: poner las piezas en marcha
5. Estructura del proyecto
6. Requisitos para ejecutarla
7. Cuentas de prueba para desarrollo
8. Iniciar la aplicación
9. Configuración de PostgreSQL
10. Comprobación y diagnóstico
11. Resumen del diseño

**1. Descripción**

MundoEmprendedor es una aplicación web en desarrollo para acompañar proyectos y organizar algunas tareas de una futura plataforma financiera. Incluye una página de presentación, registro e inicio de sesión, administración de usuarios, banca para clientes, herramientas para funcionarios y cajeros, y consulta y control para auditores y administradores.

La aplicación crea y utiliza tablas para guardar usuarios, roles, publicaciones, préstamos, depósitos a plazo fijo, saldos y un historial de operaciones. Las funciones financieras todavía son básicas: los préstamos y depósitos son registros administrativos y los cambios de saldo hechos por el personal son ajustes manuales. Los clientes pueden operar en UYU, USD y eGC desde Banca, pero no se calculan intereses ni cuotas.

**2. Que ofrece la aplicacion**

- **Pantalla inicial ( portada):** una portada con el nombre, el mensaje principal y una descripción de la idea.
- **Registro de clientes:** una persona puede solicitar una cuenta; queda pendiente hasta que un administrador la habilite.
- **Inicio de sesión y perfil:** las personas habilitadas pueden ingresar y ver los roles asignados. También pueden cerrar sesión.
- **Administración de accesos:** un administrador puede habilitar o deshabilitar usuarios, asignarles roles y crear roles nuevos.
- **Administración bancaria:** un administrador consulta clientes, funcionarios, cuentas y movimientos, y puede bloquear usuarios, cuentas por moneda y transacciones para revisión.
- **Banca de clientes:** en `/banca`, el cliente consulta sus saldos en UYU, USD y eGC, deposita, transfiere a otro cliente por correo, convierte entre monedas, solicita préstamos y depósitos a plazo fijo y revisa su historial. El funcionario carga las cotizaciones y revisa las solicitudes pendientes.
- **Auditoría:** en `/auditoria`, el auditor consulta personas, cuentas y movimientos, y puede bloquear usuarios y cuentas o marcar movimientos para revisión.
- **Integraciones:** en `/integraciones`, el administrador ve un panel demostrativo de sistemas externos, sin conexión real.
- **Herramientas para funcionarios:** pueden registrar y administrar préstamos y depósitos a plazo fijo, y aplicar ajustes al saldo de clientes habilitados,crear cuentas de cliente o cajero, administrar publicaciones de la pizarra y consultar el historial de operaciones.
- **Navegación dentro de la página:** los enlaces llevan a la sección de propósito, al registro o al inicio de sesión.
- **Diseño adaptable:** la distribución cambia para verse correctamente en pantallas pequeñas.
- **Indicador de conexión:** muestra si la aplicación pudo realizar una consulta sencilla a PostgreSQL. La comprobación se hace al abrir la página y cada 30 segundos.
- **Respuesta de estado en formato JSON:** el endpoint `/salud-db` informa si la conexión está disponible.

**2.1. Límites actuales**

La aplicación no procesa pagos con dinero real, no calcula intereses, vencimientos o cuotas, y no tiene recuperación o cambio de contraseña. Las cotizaciones se ingresan manualmente y no representan valores reales. Los préstamos y depósitos a plazo fijo se registran en UYU. Las integraciones externas son solo demostrativas. Los roles nuevos no reciben permisos automáticamente; las funciones disponibles dependen de los roles que el sistema reconoce.

Las tablas necesarias se crean cuando se inicia la aplicación y se conservan los datos existentes. La base puede empezar sin usuarios; para crear cuentas de prueba existe una opción de desarrollo descrita más adelante.

**3. Cómo se usan las funciones principales**

**3.1. Ingresar y solicitar una cuenta**

1. Una persona puede solicitar una cuenta de cliente desde el enlace «Quiero ser cliente» de la portada.
2. La cuenta queda pendiente hasta que un administrador la habilite y le asigne un rol.
3. Cuando tiene acceso habilitado y un rol asignado, la persona puede iniciar sesión desde `/acceso`.
4. Los usuarios con rol de funcionario o cajero habilitado pueden entrar a `/operaciones`. Algunas herramientas, como administrar la pizarra o crear usuarios, están disponibles solo para funcionarios.

**3.2. Registrar una operación**

En `/operaciones`, los funcionarios y cajeros pueden agregar, editar y dar de baja registros de préstamos y depósitos a plazo fijo. Estos registros guardan un cliente, un monto y una descripción; por sí solos no mueven dinero.

También pueden sumar o restar un importe del saldo de un cliente, indicando el motivo. Cada acción se guarda en el historial con quién la realizó y sus detalles. El funcionario puede consultar ese historial.

**3.3. Comprobar la conexión con la base de datos**

1. El navegador carga la página principal.
2. El código de la página consulta `/salud-db`.
3. El servidor Java intenta conectarse a PostgreSQL usando la configuración del entorno.
4. El servidor ejecuta `SELECT 1`, una consulta mínima que comprueba que la base responde.
5. La página muestra el resultado: conectada o no disponible. Si la consulta falla, el detalle se escribe en el registro del servidor.

**3.4. Funciones disponibles según el perfil**

La aplicación reconoce los perfiles Administrador, Funcionario, Cajero, Cliente y Auditor. El perfil determina qué herramientas aparecen y qué acciones se permiten. Las funciones descritas como no disponibles todavía no se pueden realizar desde la aplicación.

**3.4.1. Administrador**

Desde su perfil, el administrador puede crear roles, asignarlos a usuarios y habilitar o deshabilitar usuarios. En `/administracion` también consulta clientes, cajeros, funcionarios, cuentas en UYU/USD/eGC y movimientos de clientes, y puede bloquear o desbloquear usuarios y cuentas. Bloquear una cuenta impide nuevas operaciones con esa moneda. Puede bloquear un movimiento para revisión, pero esa marca no revierte operaciones ya ejecutadas. Los cambios de acceso quedan en `auditoria_acceso` y los de cuentas y movimientos en `asientos`. En `/banca` configura los umbrales de autoaprobación (de 100 a 50.000 UYU para depósitos y de 1.000 a 50.000 UYU para préstamos) y en `/integraciones` ve un panel demostrativo sin conexión real. Crear un rol nuevo no configura permisos ni agrega funciones automáticamente.

**3.4.2. Funcionario**

En `/operaciones`, el funcionario puede crear cuentas habilitadas de cliente o cajero, administrar las publicaciones de la pizarra (crear, editar y retirar), gestionar registros de préstamos y depósitos a plazo fijo, ajustar saldos de clientes habilitados y consultar el historial de operaciones hechas por funcionarios y cajeros.

Los registros de préstamos y depósitos son administrativos: permiten guardar y actualizar un monto y una descripción, pero no representan un desembolso o depósito real. En `/banca`, el funcionario también define las cotizaciones del USD y del eGC en UYU y aprueba o rechaza las solicitudes de clientes que superan el umbral de autoaprobación.

**3.4.3. Cajero**

En `/operaciones`, el cajero puede crear, consultar, editar y dar de baja registros administrativos de préstamos y depósitos a plazo fijo de clientes habilitados. También puede sumar o restar importes del saldo, indicando un motivo. Cada acción se registra en el historial, aunque la consulta de ese historial está disponible para el funcionario.

**3.4.4. Cliente**

Desde la portada, una persona puede solicitar el registro como cliente; la cuenta queda pendiente hasta que un administrador la habilite. Una vez habilitado, el cliente accede a `/banca`, donde puede:

- consultar sus saldos en UYU, USD y eGC;
- depositar efectivo en UYU o USD, y depositar eGC;
- transferir a otro cliente indicando su correo;
- convertir entre monedas, una vez que un funcionario haya cargado las cotizaciones;
- solicitar préstamos y depósitos a plazo fijo, expresados en UYU;
- consultar y filtrar su historial de movimientos y solicitudes.

Las transferencias y conversiones requieren saldo suficiente. Cada cliente recibe una única bonificación inicial de 100 eGC. Las solicitudes iguales o inferiores al umbral que fija el administrador se aprueban automáticamente (valores iniciales: 100 UYU para depósitos y 1.000 UYU para préstamos); las superiores quedan pendientes de revisión por un funcionario. Aprobar una solicitud crea el registro administrativo habitual, sin alterar el saldo.

**3.4.5. Auditor**

El auditor habilitado accede a `/auditoria` para consultar clientes, cajeros y funcionarios, sus cuentas por moneda y los movimientos de clientes. Puede bloquear o desbloquear usuarios y cuentas y marcar movimientos para revisión. La marca de un movimiento ya ejecutado no cancela ni revierte sus efectos. Los usuarios pendientes de registro deben ser habilitados por un administrador. Los cambios de acceso quedan en `auditoria_acceso` y los de cuentas y movimientos en `asientos`.

**3.4.6. Funciones generales**

Todos los perfiles pueden iniciar sesión cuando el usuario está habilitado y tiene al menos un rol asignado, y pueden cerrar sesión. La barra de navegación muestra solo los accesos permitidos para el perfil. La aplicación permite marcar movimientos como bloqueados para revisión; no revierte los saldos ni cancela operaciones históricas.

**4. Tecnologías y conceptos técnicos**

Esta sección describe la función de cada tecnología dentro del proyecto y cómo se relacionan sus componentes.

**4.1. Java: las instrucciones del servidor**

Java es el lenguaje en que están escritas algunas instrucciones que funcionan detrás de la página. En este proyecto, esas instrucciones comprueban si la aplicación puede comunicarse con la base de datos.

**4.2. Servlet: quien atiende una consulta**

Un servlet es una parte del servidor que recibe una petición y devuelve una respuesta. Por ejemplo, cuando la página pregunta si la base de datos está disponible, `SaludDbServlet` recibe esa pregunta y responde con el resultado en `/salud-db`.

**4.3. La página: JSP, HTML, CSS y JavaScript**

Estos nombres corresponden a distintas tareas necesarias para mostrar y actualizar la página:

- **JSP** permite que el servidor entregue la página al navegador. `index.jsp` es el archivo que contiene la portada.
- **HTML** ordena lo que aparece, como los títulos, textos y enlaces.
- **CSS** define cómo se ve: colores, letras y distribución. También ayuda a que se acomode a pantallas pequeñas. En este proyecto, está en `estilos.css`.
- **JavaScript** permite que la página vuelva a preguntar cada cierto tiempo si la base de datos responde y actualice el indicador que se ve en pantalla.

**4.4. PostgreSQL: el lugar donde se guardan los datos**

PostgreSQL es un programa para guardar y consultar información. En este proyecto guarda usuarios, roles y datos de las funciones disponibles. Al iniciar, la aplicación prepara las tablas necesarias sin borrar los datos ya guardados. También comprueba periódicamente que puede comunicarse con la base.

**4.5. JDBC: el puente entre Java y la base de datos**

JDBC es una herramienta que permite que un programa escrito en Java se comunique con una base de datos. El controlador incluido en el proyecto traduce esa comunicación para PostgreSQL. La aplicación la usa para hacer una consulta mínima y confirmar que la base responde.

**4.6. Maven y archivo WAR: preparar la aplicación**

Maven organiza las dependencias y prepara la aplicación para ejecutarla. Como resultado, crea un archivo WAR, un paquete con los archivos de la aplicación que Tomcat puede ejecutar.

**4.7. Tomcat: el programa que muestra la aplicación en la web**

Tomcat recibe la aplicación preparada en el archivo WAR y la pone en funcionamiento. Luego permite abrir la página desde el navegador, en este caso usando el puerto 8080.

**4.8. Docker y Docker Compose: poner las piezas en marcha**

Docker permite ejecutar programas en espacios separados llamados contenedores. Cada contenedor incluye lo necesario para que un componente funcione. En este proyecto hay dos: uno para la aplicación y otro para la base de datos.

Docker Compose es la herramienta que inicia y coordina esos contenedores. Se ocupa de poner primero en marcha la base de datos y luego la aplicación. Cuando ambos están funcionando, se puede abrir la web en `http://localhost:8080`.

**5. Estructura del proyecto**

| Archivo o carpeta | Para qué sirve |
|---|---|
| `src/main/java/uy/mundoemprendedor/SaludDbServlet.java` | Endpoint que prueba la conexión con PostgreSQL y responde con JSON. |
| `src/main/java/uy/mundoemprendedor/InicioAplicacion.java` | Prepara las tablas y los roles necesarios cuando se inicia la aplicación. |
| `src/main/java/uy/mundoemprendedor/AccesoDatos.java` | Abre la conexión a la base de datos y prepara las tablas y contraseñas. |
| `src/main/java/uy/mundoemprendedor/AccesoServlet.java` | Atiende el inicio y cierre de sesión y las tareas de administración de usuarios y roles. |
| `src/main/java/uy/mundoemprendedor/RegistroServlet.java` | Recibe las solicitudes de registro de nuevos clientes. |
| `src/main/java/uy/mundoemprendedor/OperacionesServlet.java` | Atiende las herramientas de funcionario y cajero. |
| `src/main/java/uy/mundoemprendedor/AdministracionServlet.java` | Atiende `/administracion` y `/auditoria`: consulta de personas, cuentas y movimientos, y gestión de bloqueos. |
| `src/main/java/uy/mundoemprendedor/BancaServlet.java` | Atiende la banca de clientes: saldos, depósitos, transferencias, conversiones y solicitudes. |
| `src/main/java/uy/mundoemprendedor/IntegracionesServlet.java` | Muestra al administrador el panel demostrativo de integraciones. |
| `src/main/java/uy/mundoemprendedor/Navegacion.java` | Construye la barra de navegación según los roles del usuario. |
| `src/main/webapp/index.jsp` | Página principal y comprobación periódica del estado de la base de datos. |
| `src/main/webapp/estilos.css` | Apariencia visual y reglas para adaptar la página a pantallas pequeñas. |
| `pom.xml` | Configuración de Maven, dependencias Java y empaquetado WAR. |
| `Dockerfile` | Define cómo compilar la aplicación y crear la imagen que la ejecuta en Tomcat. |
| `compose.yaml` | Define los servicios de la aplicación y PostgreSQL, sus variables, red y volumen. |
| `README.md` | Instrucciones de inicio y explicación de las cuentas y funciones disponibles. |
| `PAGES.md` | Lista las direcciones de la aplicación y quién puede acceder a cada una. |
| `DEPLOY.md` | Explica cómo iniciar, detener y volver a desplegar la aplicación localmente. |
| `.dockerignore` | Indica qué archivos se excluyen del contexto de construcción de Docker. |
| `.gitignore` | Indica qué archivos locales o generados no debe seguir Git. |

**6. Requisitos para ejecutarla**

- Docker Desktop instalado y en ejecución.
- Acceso al puerto local 8080.

Al ejecutar el proyecto con Docker Compose, Java, Maven y PostgreSQL funcionan dentro de los contenedores definidos para la aplicación.

**7. Cuentas de prueba para desarrollo**

De forma opcional, se pueden crear cuentas de prueba al iniciar por primera vez con una base vacía. Para activarlo, agregar estas opciones al archivo `.env` antes de iniciar la aplicación:

```dotenv
DEV_SEED=true
DEV_PASSWORD=una_clave_local_larga
DEV_EMAIL_DOMAIN=ejemplo.local
```

La contraseña debe tener al menos 12 caracteres. Se crean cuentas de administrador, funcionario, auditor, cajero y cliente con direcciones como `admin@ejemplo.local`; todas usan la contraseña elegida. El dominio se puede cambiar. Esta opción es solo para desarrollo. Si las cuentas ya existen, cambiar la contraseña en `.env` no cambia sus contraseñas guardadas.

**8. Iniciar la aplicación**

Desde la carpeta del proyecto, ejecutar:

```bash
docker compose up --build
```

La opción `--build` pide a Docker que construya la imagen de la aplicación. Cuando los servicios estén listos, abrir [http://localhost:8080](http://localhost:8080).

Para detener los servicios, usar:

```bash
docker compose down
```

Los datos de PostgreSQL se guardan en el volumen de Docker `postgres_data`, por lo que detener los servicios no los elimina.

**9. Configuración de PostgreSQL**

Compose usa estos valores predeterminados para desarrollo local:

- Base de datos: `mundoemprendedor`
- Usuario: `mundo`
- Contraseña: `mundo_local`

Se pueden cambiar antes del primer inicio creando un archivo local llamado `.env` en la carpeta del proyecto:

```dotenv
POSTGRES_DB=mundoemprendedor
POSTGRES_USER=mundo
POSTGRES_PASSWORD=una_clave_local
```

El servicio de la aplicación recibe los datos de conexión mediante `DB_URL`, `DB_USER` y `DB_PASSWORD`. La URL usa el nombre de servicio `db`, que Docker Compose resuelve dentro de su red.

PostgreSQL aplica las variables de inicialización cuando crea por primera vez el contenido del volumen. Si se cambian después, el usuario y la contraseña ya guardados no se actualizan por sí solos. El puerto de PostgreSQL no se publica en la computadora; la conexión se realiza dentro de la red de Compose.

Las credenciales predeterminadas son para desarrollo local, no para un despliegue público.

**10. Comprobación y diagnóstico**

- **La página no abre:** verificar que Docker Desktop esté activo y que el puerto 8080 esté libre.
- **El indicador muestra que la base no está disponible:** revisar que el servicio `db` esté iniciado y saludable, y que las variables de conexión coincidan con las usadas al crear el volumen.
- **No se puede iniciar sesión:** verificar que la cuenta esté habilitada y tenga un rol asignado. Las cuentas creadas mediante el registro público necesitan que un administrador las habilite.
- **No aparece una herramienta esperada:** revisar el rol de la cuenta. La administración de usuarios y la pizarra requieren el rol FUNCIONARIO; las operaciones generales están disponibles para FUNCIONARIO o CAJERO.
- **Se necesita más detalle del error:** revisar los registros con `docker compose logs app` y `docker compose logs db`.
- **La web tarda en reflejar el estado:** la página comprueba la conexión al cargarse y luego cada 30 segundos. También se puede recargar la página para iniciar una comprobación nueva.

**11. Resumen del diseño**

El navegador presenta la interfaz y envía las solicitudes. El servidor Java gestiona el acceso y las operaciones, y PostgreSQL conserva la información. Docker Compose mantiene la aplicación y la base de datos funcionando como servicios separados. El proyecto sigue en desarrollo y sus funciones actuales no reemplazan un sistema bancario completo.

