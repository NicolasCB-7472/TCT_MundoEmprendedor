# Direcciones de MundoEmprendedor

Con la aplicación iniciada mediante Docker Compose, la dirección base es [http://localhost:8080](http://localhost:8080).

| Dirección | Acceso | Descripción |
|---|---|---|
| [ / ](http://localhost:8080/) | Público | Página principal del proyecto. |
| [ /#proposito ](http://localhost:8080/#proposito) | Público | Sección de propósito dentro de la página principal. |
| [ /registro ](http://localhost:8080/registro) | Público | Registro de clientes; la cuenta queda pendiente hasta que un administrador la habilite. |
| [ /acceso ](http://localhost:8080/acceso) | Público para iniciar sesión; usuarios habilitados con al menos un rol para acceder a su espacio | Formulario de inicio de sesión y, tras ingresar, espacio del usuario con sus roles. El panel de creación y asignación de roles y habilitación de usuarios aparece únicamente para administradores. |
| [ /salud-db ](http://localhost:8080/salud-db) | Público | Devuelve el estado de la conexión con la base de datos en formato JSON. |

| [ /operaciones ](http://localhost:8080/operaciones) | Funcionario o cajero habilitado | Gestión de préstamos, DPF y ajustes; el funcionario también gestiona usuarios y pizarra y consulta los asientos. |
| [ /banca ](http://localhost:8080/banca) | Cliente, funcionario o administrador habilitado | Saldos, solicitudes, depósitos, transferencias, conversiones e historial del cliente; fiscalización para administrador y cotizaciones y revisión de solicitudes para funcionario. |
| [ /administracion ](http://localhost:8080/administracion) | Administrador habilitado | Consulta clientes, cajeros, funcionarios, cuentas y movimientos; permite bloquear usuarios, cuentas por moneda y marcar transacciones para revisión. |
| [ /auditoria ](http://localhost:8080/auditoria) | Auditor o administrador habilitado | Consulta clientes, cajeros, funcionarios, cuentas y movimientos; permite bloquear usuarios y cuentas y marcar movimientos para revisión. |

Para configurar las cuentas de desarrollo y conocer cómo iniciar la aplicación, consultá el [README](README.md).
