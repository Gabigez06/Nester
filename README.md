# Plataforma de alquiler de viviendas

Proyecto desarrollado para el laboratorio de Ingeniería del Software II (curso 2026-27)

## Equipo

Empresa: Nester

Integrantes:
-Guillermo Risueño da Silva
-Adrian Calatayud García
-Pablo García Puebla
-Gabriel Moreno Navarro

Portavoz:
-Gabriel Gutiérrez Gonzalez

# Objetivo

Desarrollar una plataforma para la gestión de alquiler de viviendas siguiendo un proceso iterativo e incremental de ingeniería del software.

## Estado

Sprint 0 . Preparación y planificación
Sprint 1: inicia el 13/10 - Defensa Intermedia -> Desarrollar registros y log in
Sprint 2: inicia el 7/11  - Verificación y desarrollo del proyecto
Sprint 3: inicia el 21/12  - Mantenimiento y finalización del proyecto

## Normas

- No hacer push directo a Main.
- Todo cambio relevante tiene trabajo asociado.
- Todo cambio que afecte a Main llega por Pull Request.
- Toda Pull Request relevante debe ser revisada por otra persona.

## Sprint 0

- Creamos todos los .md convenientes como AI_USAGE, AGENTS, README; y añadimos los archivos convenientes a .gitignore.
- Instalamos maven con las dependencias de spring que vamos a usar y la version de java 17 para que sea compatible con el ordenador de todos los integrantes y usamos application.properties para configurar spring y la base de datos h2.
- Creamos las carpetas necesarias dentro de src y las de docs. En src tendremos el codigo del producto y en docs tendremos documentacion de como creamos el proyecto de src.

## Sprint 1

- Creamos a los "Usuarios" dentro de la base de datos y hacemos una forma de que se puedan registrar y loguear dentro de la web.
- Creamos una forma de que los Usuarios propietarios puedan subir inmuebles a la base de datos y puedan acceder a una lista donde estan todos sus inmuebles.

## Sprint 2

- Añadimos funcionalidad para que las propiedades registradas por los propietarios sean visibles para todos en el Home de la web.
- En el home se podrá hacer click en una propiedad para poder ver sus detalles y te dará la opción de reservar.
- Añadimos funcionalidad de búsqueda de alojamiento por destino y tipo de inmueble en el Home.
- Añadimos filtros avanzados de búsqueda: reserva inmediata, comodidades y política de cancelación.
- Añadimos la opción de ofertar viviendas completas o habitaciones individuales.
- Añadimos la política de cancelación al modelo de inmueble (`NO_REEMBOLSABLE`, `REEMBOLSABLE`, `REEMBOLSABLE_90_PER`).
- Añadimos la modalidad de reserva directa o por solicitud (`BookingMode.DIRECT`, `REQUEST`, `BOTH`).
- Añadimos funcionalidad de lista de deseos para usuarios registrados (solo inquilinos).
- Añadimos funcionalidad de alquilar una propiedad.
- añadimos sistema de notificaciones.
- añadimos botón de cerrar sesión.
- añadimos función de reserva inmediata.

## Sprint 3

- Creamos una forma para que los propietarios consulten una lista con sus propios inmuebles publicados.
- Permitimos editar las propiedades propias, añadir imágenes y eliminar imágenes individuales. El propietario vuelve a su panel al publicar o editar; el catálogo público y la búsqueda se concentran en la portada, sin una ruta separada `/lista`.
- Mejoramos la encapsulación de las colecciones del dominio, la comparación de habitaciones y la normalización de los textos al publicar inmuebles. También redujimos la duplicación en la creación de solicitudes y reservas.
- Ampliamos la publicación de inmuebles con nuevos complementos e imágenes. Los inquilinos pueden consultar las imágenes en el inicio, el catálogo y su lista de deseos, y los propietarios en su panel.
- Permitimos ampliar las imágenes de las propiedades para verlas completas, conservando sus proporciones, desde el inicio, el catálogo, la lista de deseos y el panel del propietario.
- Corregimos la reserva directa: el botón tiene el estilo disponible, las solicitudes sin fechas muestran un error controlado y el flujo válido lleva al pago.
- Desde la lista de deseos, los inquilinos pueden consultar las opciones de alquiler y seguir el flujo de fechas, huéspedes y reserva disponible en el inicio.
- Ampliamos la búsqueda del catálogo con fechas de entrada/salida, rango de precio y número de huéspedes, excluyendo los inmuebles con solicitudes activas que se solapen con esas fechas y manteniendo los filtros existentes (destino, tipo, modalidad, política y comodidades) accesibles sin iniciar sesión.
- Invertimos el flujo de reserva para cobrar al enviar la solicitud: el inquilino paga antes de la decisión del propietario, se permite reintentar el pago sin duplicar la solicitud, la aprobación confirma sin segundo cobro y el rechazo o la cancelación de una reserva pagada devuelven el importe una sola vez.
- Aplicamos la política de cancelación anunciada en el pago y en los reembolsos parciales o totales.
- Mejoramos las reservas (#154): el calendario solo permite entradas desde pasado mañana; el propietario puede borrar inmuebles cuando no tienen solicitudes o todas están canceladas, y el filtro de cancelación muestra solo las políticas actuales.
- Restringimos la lista de deseos al rol de inquilino, de modo que un propietario no la ve ni puede acceder a ella (#92).
- Corregimos varios bugs en reservas, notificaciones, botones y presentación, y unificamos la rama de pulido con `desarrollo` (PR #98).

# Base tecnológica

## Spring Boot

La aplicación está desarrollada con Spring Boot y organizada en las capas `domain`, `repository`, `service` y `web`. Usa Thymeleaf para las vistas, Spring MVC para la capa web y Spring Data JPA para el acceso a datos. La clase de entrada es `NesterApplication`.

La base de datos configurada para el proyecto es H2. Sus dependencias están declaradas con alcance de ejecución (`runtime`).

## Maven

Maven gestiona las dependencias y la construcción del proyecto mediante el archivo `pom.xml`. El proyecto hereda la configuración de `spring-boot-starter-parent` y utiliza Java 17.

Se incluye el plugin de Spring Boot para ejecutar y empaquetar la aplicación. El repositorio también contiene el *Maven Wrapper* (`mvnw` y `mvnw.cmd`), que permite usar la versión de Maven configurada sin instalar Maven globalmente.

Para iniciar la aplicación:

```bash
./mvnw spring-boot:run
```
## Registro e inicio de sesión con Mailpit

Para crear una cuenta, Nester envía un enlace de confirmación al correo introducido en el registro. Para entrar en una cuenta, primero comprueba la contraseña y luego envía un código de seis cifras al correo de esa cuenta. El código caduca a los cinco minutos y se utiliza una sola vez.

### Demostración local

1. Con Docker Desktop abierto, inicia Mailpit en PowerShell.

   ```powershell
   docker run --rm --name nester-mailpit -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit
   ```

2. Desde la raíz del proyecto, inicia Nester en otra terminal.

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

3. En http://localhost:8080/registro, solicita el enlace con un correo ficticio como `ana@example.com`.
4. Abre http://localhost:8025, sigue el enlace del correo y completa el alta.
5. Introduce el correo y la contraseña en http://localhost:8080/login. Vuelve a Mailpit, abre el nuevo mensaje y escribe el código en la misma ventana de Nester donde solicitaste el acceso.
6. Comprueba que un código incorrecto deja el acceso pendiente y que el correcto abre la sesión.

Consulta la [documentación técnica](docs/technical/README.md#gestión-de-inicio-de-sesión) para ver las rutas, la caducidad y los límites.

### Recuperar la contraseña con Mailpit

1. Desde http://localhost:8080/login, pulsa **¿Olvidaste tu contraseña?** e introduce el correo de la cuenta que creaste durante la demo.
2. En http://localhost:8025, abre el mensaje de recuperación y pulsa el enlace. Caduca a los 20 minutos y se puede usar una sola vez.
3. Escribe dos veces la contraseña nueva. Mailpit recibirá un aviso del cambio.
4. Vuelve a iniciar sesión con la contraseña nueva y confirma el acceso con el código que llegue a Mailpit. Puedes comprobar que la contraseña anterior y el enlace usado quedan invalidados.

Nester muestra el mismo mensaje al solicitar el enlace, tanto si el correo tiene cuenta como si no. Consulta las [rutas y detalles de recuperación](docs/technical/README.md#recuperación-de-contraseña).

### Contactar con soporte

1. Pulsa **Contáctanos** en el pie de cualquier página. Durante la verificación también puedes abrir el formulario desde **¿Ya no tienes acceso a este correo?**.
2. Rellena **Correo de contacto**, **Asunto** y **Descripción**. Los tres campos son obligatorios. Puedes incluir la referencia de una reserva en la descripción.
3. Envía la solicitud. Si falta algún dato o el correo tiene un formato inválido, la página indica qué debes corregir.
4. En local, abre Mailpit en http://localhost:8025 y comprueba que la solicitud llega a `soporte@nester.test`. La pantalla muestra la referencia del caso.

El correo de soporte se configura con la variable `NESTER_SUPPORT_EMAIL`. El envío crea una solicitud de revisión. Recuperar el acceso requiere que soporte compruebe la identidad por un medio previamente verificado.

## Seguridad actual

`SecurityConfig` permite explícitamente las rutas públicas de inicio, registro, recuperación, recursos estáticos y detalle de notificaciones, además de la consola H2. Las rutas de propietario (`/propiedades/nueva`, `/propietario/**`) y de inquilino (`/alquileres/**`, `/inquilino/**`, `/lista-deseos/**`) requieren su rol correspondiente. Pagos, notificaciones y cierre de sesión requieren autenticación; las demás rutas también requieren autenticación (`anyRequest().authenticated()`).

Los controladores y servicios realizan comprobaciones adicionales de usuario y rol en los flujos que gestionan.

## Pruebas automatizadas de cuentas

[`AccountFlowTest`](src/test/java/es/uclm/Nester/web/AccountFlowTest.java) incluye 14 pruebas de integración para el registro, el inicio de sesión con código, la recuperación de contraseña y entradas vacías en ayuda, recuperación y restablecimiento. Comprueba la caducidad y el uso único de los enlaces, el límite de intentos del código, la invalidación de sesiones tras cambiar la contraseña y el reintento tras un fallo de correo.

[`PropertyServiceTest`](src/test/java/es/uclm/Nester/service/PropertyServiceTest.java) incluye 9 pruebas unitarias sobre publicación y búsqueda: rechazo de datos inválidos, escape de comodines `LIKE`, filtro de fechas, precios y huéspedes.

[`PaymentServiceIntegrationTest`](src/test/java/es/uclm/Nester/service/PaymentServiceIntegrationTest.java) y [`RentalRequestConcurrencyIntegrationTest`](src/test/java/es/uclm/Nester/service/RentalRequestConcurrencyIntegrationTest.java) cubren el cobro al solicitar, reintento tras pago fallido sin duplicar solicitud, aprobación sin segundo cobro, rechazo con reembolso único, reserva directa, política de cancelación y aprobaciones concurrentes.

Las pruebas usan JUnit, Spring MockMvc y H2 en memoria. El envío de correo está simulado, por lo que se pueden ejecutar sin Mailpit. Desde la raíz del proyecto, ejecuta la verificación y abre el informe de cobertura en PowerShell.

```powershell
.\mvnw.cmd clean verify
Invoke-Item .\target\site\jacoco\index.html
```

- `target/surefire-reports/` recoge las pruebas ejecutadas y sus resultados.
- `target/site/jacoco/index.html` permite consultar las instrucciones y ramas ejecutadas por paquete, clase y método.

En la ejecución del 22/12/2026 sobre la base actualizada, `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS` y Surefire registró 48 pruebas con cero fallos, errores u omisiones, incluyendo las correspondientes a las issues #111 y #131. Consulta el [plan de pruebas](docs/testing/TESTS_PLAN.md#10-verificación-y-relación-con-cobertura-y-calidad) para más detalles sobre la interpretación de la cobertura.

## Pruebas de interfaz con Selenium

[`SeleniumPageSmokeTest`](src/test/java/es/uclm/Nester/web/SeleniumPageSmokeTest.java) abre la aplicación con Chrome en modo headless y comprueba que las páginas de inicio de sesión, registro y recuperación muestran sus formularios y controles principales. Selenium Manager resuelve el driver y, si hace falta, el navegador; la primera ejecución puede necesitar acceso a Internet.

```powershell
.\mvnw.cmd -Dtest=SeleniumPageSmokeTest test
```
