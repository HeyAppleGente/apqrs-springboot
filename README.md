# APQRS – Sistema de gestión residencial (Spring Boot)

Migración del proyecto APQRS (Servlets + JSP + JDBC) a **Spring Boot 3 + Spring Security + Spring Data JPA + Thymeleaf**.

## Requisitos
- JDK 17 o superior
- MySQL 8 / MariaDB (puerto 3307 por defecto; se cambia con `DB_URL`)
- IntelliJ IDEA (Community o Ultimate) con el plugin Lombok (viene incluido)

## Puesta en marcha (IntelliJ IDEA)
1. **File → Open** y elige el archivo `pom.xml` → *Open as Project*. Espera a que Maven descargue las dependencias.
2. **Settings → Build, Execution, Deployment → Compiler → Annotation Processors** → marca *Enable annotation processing* (necesario para Lombok).
3. En MySQL ejecuta, en este orden: `sql/01_BD.sql`, `sql/02_seguridad_bd.sql` (cambia antes las claves de ejemplo) y `sql/03_migracion_citas_residente.sql`.
4. **Run → Edit Configurations → ApqrsApplication → Environment variables** y escribe:
   `DB_PASSWORD=la_clave_de_apqrs_app` (opcional: `DB_USER`, `DB_URL`, `MAIL_USER`, `MAIL_PASSWORD`).
5. Ejecuta `ApqrsApplication` y abre http://localhost:8080

Usuarios de prueba (de `01_BD.sql`): `admin@apqrs.local` / `Admin123*` y `carlos.ramirez@apqrs.local` / `Residente123*`.
En el primer inicio de sesión cada contraseña antigua se re-guarda automáticamente con BCrypt.

## Flujo de citas
- **Administrador:** define su disponibilidad (días laborales, horario y duración del cupo) en *Control de Citas → Configurar Disponibilidad*. Consulta la agenda, marca asistencia y, en casos excepcionales, cancela una cita.
- **Residente:** en *Mis citas → Agendar cita* elige un día disponible y un horario libre; queda confirmada al instante. Puede vincularla a una de sus PQRS, reprogramarla o cancelarla hasta 2 horas antes.
- Cada acción del residente deja un registro en el seguimiento y una notificación para administración.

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
