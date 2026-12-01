**MundoEmprendedor: estudio de factibilidad de integraciones**

**Índice**

1. Descripción
   1.1. Alcance y advertencias
2. Situación actual de la aplicación
3. Alternativas evaluadas
   3.1. Bantotal (core bancario)
   3.2. Personas Total, Garantías Total y Sucursales
   3.3. Cotizaciones del Banco Central del Uruguay
   3.4. Transferencias interbancarias y pagos instantáneos
   3.5. Procesadores de pago y billeteras
   3.6. Finanzas abiertas (Open Finance) del BCU
   3.7. Identidad digital (ID Uruguay)
4. Requisitos transversales
   4.1. Protección de datos personales
   4.2. Prevención de lavado de activos
   4.3. Seguridad técnica
5. Cuadro comparativo
6. Recomendación y orden sugerido
7. Fuentes

**1. Descripción**

Este documento evalúa, de forma general e hipotética, con qué sistemas externos del rubro financiero podría conectarse MundoEmprendedor (por ejemplo Bantotal u otras instituciones) y qué habría que cambiar para lograrlo.

**1.1. Alcance y advertencias**

- Es un estudio teórico: no incluye implementación en el código. Varias de las plataformas analizadas son cerradas y su acceso requiere contratos o convenios con instituciones habilitadas.
- La información proviene de fuentes públicas (listadas en la sección 7) y está actualizada a noviembre de 2026.
- El contexto es Uruguay. Las valoraciones de factibilidad son estimaciones generales y no reflejan la posición de las entidades mencionadas.

**2. Situación actual de la aplicación**

MundoEmprendedor es un prototipo que funciona como un sistema autónomo (ver [DOCUMENTACION.md](DOCUMENTACION.md)). Esta descripción sirve de base para estimar el alcance de cada integración:

- Es una aplicación Java con servlets y JSP, desplegada en Tomcat con Docker, con su propia base PostgreSQL accedida mediante JDBC.
- Maneja tres monedas: UYU, USD y eGC (una moneda interna del proyecto). Las cotizaciones las carga un funcionario.
- Los saldos, los movimientos entre clientes y los registros de préstamos y depósitos se administran dentro de la propia aplicación.
- El panel `/integraciones` ya contempla, de forma demostrativa, los sistemas que el estudio evalúa: Personas Total, Garantías Total, Transaccional Bantotal y Sucursales.

En un sistema real, estos datos se comparten con otras plataformas de la institución. Por eso, en cada alternativa se indica qué parte del manejo de datos quedaría en el sistema externo y cuál se mantendría en la aplicación.

**3. Alternativas evaluadas**

**3.1. Bantotal (core bancario)**

Bantotal es una plataforma de core bancario desarrollada con GeneXus y usada en varios países de América Latina; según fuentes públicas, es muy frecuente entre las instituciones bancarias uruguayas, incluido el BROU. Se describe como una plataforma con API para integrarse con otros sistemas.

- **Cómo se conectaría:** a través de las API que exponga la institución que la tiene instalada. Habitualmente la integración se hace con servicios web (SOAP o REST) detrás de un gestor de API.
- **Qué habría que cambiar:** pasar el registro de saldos y movimientos al core, que sería la fuente oficial, y consultarlo desde la aplicación; agregar una capa de acceso (un «conector») en Java que traduzca las operaciones de la aplicación a las del core; manejar errores, reintentos y operaciones que quedan a medias.
- **A tener en cuenta:** el acceso depende de un banco o de un contrato con el proveedor; no es una API abierta a cualquier desarrollador. Algunos módulos de gestión de API pueden requerir componentes adicionales.
- **Factibilidad:** baja para este proyecto, media-alta si existiera un convenio con una institución.

**3.2. Personas Total, Garantías Total y Sucursales**

Son los otros nombres del panel de integraciones. Se plantean como sistemas o módulos asociados al ecosistema Bantotal para el manejo de personas (clientes), garantías de los préstamos y sucursales. Lo siguiente describe un posible uso.

- **Personas:** el alta de clientes de MundoEmprendedor consultaría o crearía la persona en el sistema externo, además de registrarla como usuario de la aplicación.
- **Garantías:** las solicitudes de préstamo podrían asociar garantías, un dato que la versión actual no contempla.
- **Sucursales:** los funcionarios y cajeros quedarían vinculados a una sucursal, y las operaciones se registrarían por sucursal.
- **Qué habría que cambiar:** incorporar campos y tablas (sucursal, garantía, identificador externo de persona) y sincronizar o consultar esos datos con el sistema externo.
- **Factibilidad:** baja; dependería de un acceso formal a esos sistemas.

**3.3. Cotizaciones del Banco Central del Uruguay**

Es la alternativa más sencilla de incorporar. El BCU publica cotizaciones de monedas mediante servicios web (SOAP) y existen librerías y servicios de terceros que las ofrecen en formato más simple. En una implementación real se relevaría la documentación vigente del BCU.

- **Cómo se conectaría:** una tarea programada en Java consultaría el servicio y actualizaría las cotizaciones.
- **Qué habría que cambiar:** la carga manual de cotizaciones por parte del funcionario se complementaría con una carga automática. El USD pasaría a obtenerse automáticamente, con la opción de que el funcionario lo corrija; el eGC, al ser una moneda interna, seguiría cargándose manualmente. Habría que guardar la fecha de cada cotización y definir qué hacer si el servicio no responde.
- **Factibilidad:** alta. Es la integración con mejor relación esfuerzo/beneficio.

**3.4. Transferencias interbancarias y pagos instantáneos**

En Uruguay existen transferencias interbancarias, incluidas transferencias instantáneas disponibles todo el día, y el BCU avanza hacia pagos rápidos con QR y alias. El acceso se canaliza por bancos e instituciones habilitadas, no directamente por terceros.

- **Cómo se conectaría:** una institución habilitada actuaría de intermediaria, ya sea un banco con su servicio de pagos o un proveedor de servicios de pago registrado en el BCU.
- **Qué habría que cambiar:** las transferencias actuales se realizan entre clientes de la aplicación. Para llegar a otras entidades se agregarían cuentas bancarias externas como destino, estados intermedios (pendiente, acreditada, rechazada) y conciliación entre lo que informa la entidad y los registros de la aplicación.
- **A tener en cuenta:** existen topes por operación que pueden cambiar, y las operaciones reales exigen estar autorizado por el BCU.
- **Factibilidad:** baja de forma directa; media mediante un proveedor de pagos (ver 3.5).

**3.5. Procesadores de pago y billeteras**

Varias empresas ofrecen API para desarrolladores que operan en Uruguay: dLocal (con presencia en Montevideo y registrada en el BCU), Mercado Pago, EBANX y adquirentes como Totalnet. Permiten cobrar con tarjeta y billeteras y, en algunos casos, hacer pagos a terceros.

- **Cómo se conectaría:** mediante API REST con claves de acceso; normalmente tienen un entorno de pruebas (sandbox) gratuito, lo que permite una prueba de concepto sin dinero real.
- **Qué habría que cambiar:** los depósitos registrados por la aplicación pasarían a seguir un flujo de pago: crear el cobro, redirigir al cliente, recibir la confirmación (webhook) y recién entonces acreditar el saldo. Haría falta un endpoint público para recibir esas notificaciones y validar su firma.
- **A tener en cuenta:** comisiones por operación, alta como comercio, y revisión de cumplimiento del proveedor.
- **Factibilidad:** media-alta para una prueba en sandbox; media para producción.

**3.6. Finanzas abiertas (Open Finance) del BCU**

El BCU publicó en 2024 un marco conceptual sobre finanzas abiertas y, según fuentes públicas, en junio de 2026 remitió un anteproyecto de ley para crear un Sistema de Finanzas Abiertas, que incluiría el intercambio de datos con consentimiento y la iniciación de pagos mediante API. Todavía no es un sistema vigente.

- **Cómo se conectaría:** MundoEmprendedor se registraría como participante (por ejemplo, como tercero que consulta datos con consentimiento del cliente) y usaría las API estandarizadas que defina el BCU.
- **Qué habría que cambiar:** un módulo de consentimientos (qué datos autoriza el cliente, por cuánto tiempo y cómo revocarlo), autenticación más robusta y registro detallado de cada acceso.
- **Factibilidad:** hoy no es posible porque la normativa y las API no están disponibles. Es la opción con más potencial a mediano plazo y conviene seguirla.

**3.7. Identidad digital (ID Uruguay)**

AGESIC ofrece ID Uruguay, un mecanismo que reúne distintos métodos de identificación digital, como el usuario gub.uy, con distintos niveles de seguridad.

- **Cómo se conectaría:** mediante el mecanismo de inicio de sesión que AGESIC defina para los servicios que se adhieren, previo registro ante ese organismo.
- **Qué habría que cambiar:** además del correo y la contraseña, el registro de clientes permitiría ingresar con identidad digital, lo que ayudaría a verificar a la persona. Habría que guardar la relación entre el usuario local y el identificador de identidad.
- **A tener en cuenta:** la adhesión exige trámites y compromisos de uso de los datos.
- **Factibilidad:** media; la parte técnica es acotada, pero hay un trámite formal.

**4. Requisitos transversales**

Cualquier integración real que maneje datos o dinero de personas obliga a considerar lo siguiente.

**4.1. Protección de datos personales**

La Ley 18.331 exige obtener consentimiento, informar para qué se usan los datos y aplicar medidas de seguridad; la supervisa la Unidad Reguladora y de Control de Datos Personales. Compartir datos de clientes con otros sistemas requiere una base legal clara y debe quedar registrado.

**4.2. Prevención de lavado de activos**

La Ley 19.574 incluye a las instituciones financieras entre los sujetos obligados, controlados por el BCU, y exige políticas de debida diligencia de clientes y el reporte de operaciones inusuales o sospechosas a la Unidad de Información y Análisis Financiero (UIAF) del BCU. Si MundoEmprendedor operara con dinero real, tendría que cumplir con estas obligaciones o apoyarse en una institución que ya las cumpla.

**4.3. Seguridad técnica**

- Guardar las claves de acceso a servicios externos fuera del código, como se hace hoy con las variables de entorno.
- Comunicación cifrada (HTTPS) en todas las conexiones.
- Validar las notificaciones recibidas y registrar cada operación externa en los asientos.
- Definir qué ocurre cuando el sistema externo no responde, para no dejar saldos inconsistentes.

**5. Cuadro comparativo**

| Alternativa | Esfuerzo | Acceso | Factibilidad |
|---|---|---|---|
| Cotizaciones del BCU | Bajo | Público | Alta |
| Procesadores de pago (sandbox) | Medio | Registro con el proveedor | Media-alta |
| Identidad digital (ID Uruguay) | Medio | Trámite ante AGESIC | Media |
| Transferencias interbancarias | Alto | Entidad habilitada | Baja (media vía proveedor) |
| Bantotal | Alto | Convenio con una institución | Baja |
| Personas, Garantías y Sucursales | Alto | Acceso formal a esos sistemas | Baja |
| Finanzas abiertas del BCU | Alto | Aún no vigente | No disponible hoy |

**6. Recomendación y orden sugerido**

1. **Primero:** incorporar las cotizaciones del BCU. Es un servicio público, de bajo esfuerzo, que complementa la carga manual.
2. **Después:** una prueba de concepto con un procesador de pago en sandbox para los depósitos, sin mover dinero real.
3. **Luego:** evaluar la identidad digital para fortalecer el registro de clientes.
4. **A largo plazo:** seguir la evolución de las finanzas abiertas y, si se consiguiera un convenio con una institución, estudiar la conexión con Bantotal y sus módulos asociados.

Para cualquier salida a producción con dinero real harían falta autorización del BCU o el respaldo de una entidad habilitada, además de cumplir con lo indicado en la sección 4.

**7. Fuentes**

- [Bantotal: plataforma de GeneXus](https://www.genexus.com/en/company/success-stories/bantotal-the-platform-for-financial-institutions)
- [El Observador: Bantotal, la plataforma bancaria líder en América Latina](https://www.elobservador.com.uy/nota/bantotal-la-plataforma-bancaria-que-es-lider-en-america-latina-20239255011)
- [BCU: Hacia un ecosistema de finanzas abiertas](https://www.bcu.gub.uy/NOVA-BCU/SiteAssets/Towards%20an%20Open%20Finance%20Ecosystem.pdf)
- [Ferrere: Finanzas abiertas en Uruguay](https://ferrere.com/en/news/finanzas-abiertas-en-uruguay-bcu-impulsa-un-nuevo-marco-para-compartir-datos-e-iniciar-pagos/)
- [Ejemplo de servicios web de cotizaciones del BCU (tercero)](https://ideasoft-tech.atlassian.net/wiki/x/LgCYVw)
- [BROU: Sistema de Pagos Interbancarios](https://www.brou.com.uy/clientes-empresa/empresas/servicios/banca-por-internet/sistema-de-pagos-interbancarios)
- [Ámbito: transferencias instantáneas](https://www.ambito.com/uruguay/las-transferencias-instantaneas-baten-record-mientras-el-efectivo-y-los-cheques-pierden-terreno-n6260972)
- [dLocal: métodos de pago en Uruguay](https://docs.dlocal.com/docs/uruguay)
- [EBANX: Uruguay](https://docs.ebanx.com/docs/pay-in/processing/payment-methods/country-specific/uruguay/uruguay-country-overview)
- [BCU: Registro de instituciones del sistema de pagos](https://www.bcu.gub.uy/Sistema-de-Pagos/Paginas/Registro-de-Instituciones.aspx)
- [AGESIC: ID Uruguay (presentación ante la UIT)](https://www.itu.int/en/ITU-D/Regulatory-Market/Documents/Events2025/IPEC/Presentations/Sesion1/S1-2_MaximilianoManeiro-Agesic.pdf)
- [Ley 18.331 de protección de datos personales](https://impo.com.uy/bases/leyes/18331-2008)
- [Ley 19.574 contra el lavado de activos](https://impo.com.uy/bases/leyes/19574-2017)
