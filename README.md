# APQRS – Sistema de gestión residencial (Spring Boot)

Migración del proyecto APQRS (Servlets + JSP + JDBC) a **Spring Boot 3 + Spring Security + Spring Data JPA + Thymeleaf**.

## Requisitos
- JDK 17 o superior
- MySQL 8 / MariaDB (puerto 3307 por defecto; se cambia con `DB_URL`)
- IntelliJ IDEA (Community o Ultimate) con el plugin Lombok (viene incluido)

## Puesta en marcha (IntelliJ IDEA)
1. **File → Open** y elige el archivo `pom.xml` → *Open as Project*. Espera a que Maven descargue las dependencias.
2. **Settings → Build, Execution, Deployment → Compiler → Annotation Processors** → marca *Enable annotation processing* (necesario para Lombok).
3. En una base nueva ejecuta, en este orden: `sql/01_BD.sql`, `sql/02_seguridad_bd.sql` (cambia antes las claves de ejemplo) y `sql/03_migracion_citas_residente.sql`. Si actualizas una base existente, revisa y ejecuta una sola vez la migración correspondiente antes de desplegar.
4. **Run → Edit Configurations → ApqrsApplication → Environment variables** y escribe:
   `DB_PASSWORD=la_clave_de_apqrs_app` (opcional: `DB_USER`, `DB_URL`, `MAIL_USER`, `MAIL_PASSWORD`).
5. Ejecuta `ApqrsApplication` y abre http://localhost:8080

Usuarios de prueba (de `01_BD.sql`): `admin@apqrs.local` / `Admin123*` y `carlos.ramirez@apqrs.local` / `Residente123*`.
En el primer inicio de sesión cada contraseña antigua se re-guarda automáticamente con BCrypt.

**Solo para desarrollo local:** las cuentas anteriores son datos de demostración. No importes las claves de ejemplo a producción; crea una contraseña administrativa nueva y elimina o reemplaza las cuentas de prueba. Las solicitudes públicas de residentes quedan pendientes hasta que administración las apruebe.

### Actualizar la base MySQL de Railway

Antes de desplegar una versión que gestione aprobaciones, respalda la base de datos Railway y ejecuta `sql/migracion_aprobacion_registros.sql` una sola vez desde un cliente conectado a la base. La migración agrega el estado de cuenta (las cuentas existentes permanecen activas) y restricciones únicas para correo y documento. Primero ejecuta las consultas de duplicados que aparecen al inicio del archivo y corrige cualquier resultado. No despliegues el código nuevo hasta que la migración termine correctamente.

## Configurar el correo (recuperar contraseña y bienvenidas)
El sistema envía el código de recuperación **al correo de la cuenta que lo solicita**. Para que salga necesita una cuenta que haga el envío (por ejemplo, tu Gmail):

1. En tu cuenta de Google activa la **verificación en 2 pasos** (myaccount.google.com/security).
2. Crea una **contraseña de aplicación** en myaccount.google.com/apppasswords (nombre: APQRS). Google te da 16 letras: cópialas **sin espacios**. Tu contraseña normal de Gmail NO funciona.
3. Copia `application-local.properties.example` como `application-local.properties` (junto al `pom.xml`) y escribe `MAIL_USER` (tu Gmail) y `MAIL_PASSWORD` (las 16 letras). Ese archivo no se sube a Git.
4. Reinicia. En la consola debe aparecer: `Correo configurado: se enviará desde tucuenta@gmail.com`.
5. Para recibir el código en TU Gmail, la cuenta que lo solicita debe tener ese correo. Regístrate en `/registro` con tu Gmail (también recibirás el correo de bienvenida) o cambia el de un usuario: `UPDATE Usuario SET correo='tugmail@gmail.com' WHERE idUsuario=2;`

Problemas frecuentes:
- `535 Username and Password not accepted` → usaste la contraseña normal o la de aplicación tiene espacios.
- `Could not connect to SMTP host` → antivirus, firewall o red bloqueando el puerto 587 (prueba con otra red, p. ej. los datos del celular, o permite Java en el firewall).
- Sin correo, para solo probar el flujo: `RECUPERACION_CODIGO_EN_CONSOLA=true` en `application-local.properties`; el código aparece en la consola. **No lo uses en producción.**

## Flujo de citas
- **Administrador:** define su disponibilidad (días laborales, horario y duración del cupo) en *Control de Citas → Configurar Disponibilidad*. Consulta la agenda, marca asistencia y, en casos excepcionales, cancela una cita.
- **Residente:** en *Mis citas → Agendar cita* elige un día disponible y un horario libre; queda confirmada al instante. Puede vincularla a una de sus PQRS, reprogramarla o cancelarla hasta 2 horas antes.
- Cada acción del residente deja un registro en el seguimiento y una notificación para administración.

## Diseño y responsive
- `static/css/app.css` es la hoja común de todas las pantallas internas: variables de color, menú lateral, encabezado, efectos hover, animaciones y adaptación a celular/tablet. Se carga siempre al final.
- `templates/fragments/layout.html` contiene el menú lateral (`sidebar`, `sidebarAdmin`, `sidebarResidente`) y el encabezado (`header`, `headerAdmin`, `headerResidente`). Para agregar una opción al menú, edita solo ese archivo.
- En pantallas de hasta 1024 px el menú pasa a ser un cajón con botón de hamburguesa; en celulares las tarjetas y tablas se reacomodan.

## Pantallas grandes (monitores, TV)
- Todas las medidas de los estilos están en `rem`, y `app.css` calcula el tamaño base según el ancho de la pantalla: 16 px hasta ~1366 px (como un portátil), ≈18 px a 1920 px, ≈21 px a 2560 px y ≈26 px a 3840 px. Así toda la interfaz crece de forma proporcional.
- El contenido ya no tiene un ancho máximo fijo: ocupa todo el espacio disponible junto al menú.
- Al escribir CSS nuevo usa `rem` (1rem = 16 px en portátil) en lugar de `px` para que también escale. Los bordes finos de 1 px y las reglas `@media` se dejan en `px`.

## Vista en celular
- El calendario cabe en la pantalla: en celulares cada día muestra solo el número de cupos o citas.
- Las tablas (Usuarios, Próximas citas, PQRS recientes) se convierten en tarjetas en pantallas de hasta 640 px. Para que una tabla nueva se vea así, agrega `data-label="Nombre de la columna"` a cada `<td>` y la clase `usuarios-table` o `pqrs-table`.
- En el menú, el botón **Cerrar sesión** queda fijo al pie y siempre visible.
- En Mis PQRS, Mis citas y Gestión PQRS, al tocar un elemento la pantalla baja al detalle y hay un botón **Volver a la lista**.

## Campana de notificaciones
- **Administrador:** cada notificación se puede pulsar; se marca como leída y lleva a la pantalla relacionada (la agenda del día de la cita, Gestión PQRS o Usuarios). También hay **Marcar todas como leídas**.
- **Residente:** la campana aparece en todas sus pantallas y muestra avisos calculados en el momento (cita cancelada por administración, cita en las próximas 48 horas y PQRS respondidas en los últimos 7 días). No se guardan en la base de datos, por eso desaparecen solos.

## Estructura
```
com.apqrs
 ├─ model/        Entidades JPA (una por tabla)
 ├─ repository/   Interfaces JpaRepository (reemplazan los DAO)
 ├─ service/      Lógica de negocio (@Service)
 ├─ security/     Login, roles, BCrypt, bloqueo por intentos
 ├─ web/          Controladores MVC (reemplazan los Servlets)
 │   └─ form/     Formularios con validación (@Valid)
 └─ config/       SecurityConfig
resources/templates   Páginas Thymeleaf (reemplazan los JSP)
resources/static/css  Hojas de estilo
```
Pruebas: `mvn test` (no necesitan base de datos).
