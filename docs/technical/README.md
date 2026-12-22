# Documentación técnica

## Tecnología

- Java 17, según la propiedad `java.version` de `pom.xml`.
- Spring Boot para configurar y ejecutar la aplicación.
- Spring MVC y Thymeleaf para las rutas web y vistas.
- Spring Data JPA para persistencia.
- H2 en memoria para el entorno actual.
- Maven Wrapper para compilar, verificar y ejecutar sin depender de una instalación global de Maven.

Las dependencias y plugins se declaran en `pom.xml`. Al añadir una dependencia, documentar brevemente su propósito y por qué se necesita.

## Arquitectura

El código Java se organiza por responsabilidades:

- `domain`: entidades y reglas propias del dominio.
- `repository`: consultas y acceso a persistencia.
- `service`: reglas de negocio y coordinación de operaciones.
- `web`: controladores, formularios y DTOs.

Las vistas Thymeleaf están en `src/main/resources/templates/`. El CSS compartido está en `src/main/resources/static/css/styles.css` y el JavaScript en `src/main/resources/static/js/`.

## Configuración de datos
```bash
./mvnw spring-boot:run
```
# Gestión de usuarios

## Estado actual

Está implementado el registro básico de usuarios como inquilino o propietario.
Está implementado el inicio de sesión para un usuario ya creado.
Está implementada la funcionalidad de publicar propiedades solo en el caso de estar registrado como propietario.
Está implementada la funcionalidad de poder ver la lista de propiedades publicadas por el usuario en caso de ser propietario.

## Modelo

La entidad `User` se guarda en la tabla `users` e incluye nombre, apellidos,
email, teléfono, contraseña y tipo de usuario. Los tipos posibles son
`INQUILINO` y `PROPIETARIO`.
El servicio elimina los espacios exteriores del nombre, los apellidos y el teléfono, y normaliza el email a minúsculas. También valida el formato básico del email y el teléfono. La contraseña debe tener al menos 8 caracteres y se guarda codificada con BCrypt.

El email es único. Al registrar, se eliminan espacios al principio y al final
y se convierte a minúsculas antes de comprobar si ya existe.

## Flujo de registro

| Ruta | Comportamiento |
| --- | --- |
| `GET /registro` | Muestra el formulario para solicitar el enlace de confirmación. |
| `POST /registro` | Normaliza el correo, valida su formato con Apache Commons Validator y, si procede, guarda una solicitud pendiente y envía el mensaje. La respuesta pública es genérica para evitar revelar si ya existe una cuenta con ese correo. |
| `GET /registro/confirmar` | Si el enlace es válido, muestra el formulario para completar el alta. Abrir la página no consume el enlace. |
| `POST /registro/confirmar` | Valida el enlace y los datos del formulario, crea la cuenta, consume el token y redirige a `/login`. El alta y el consumo del token se realizan en la misma transacción. |

La tabla `pending_registrations` guarda el correo normalizado, el hash SHA-256 del token aleatorio, la fecha de solicitud y la caducidad. El token tiene un solo uso y caduca a los 30 minutos. El reenvío está limitado a una solicitud por minuto y sustituye el token anterior.

Spring Boot Mail envía los mensajes mediante `JavaMailSender`. La configuración local usa `127.0.0.1:1025` como servidor SMTP y `http://localhost:8080` como URL base de los enlaces. Las variables `NESTER_SMTP_HOST`, `NESTER_SMTP_PORT`, `NESTER_PUBLIC_URL` y `NESTER_MAIL_FROM` permiten ajustar esos valores.

## Capas

- `domain/PendingRegistration.java` y `repository/PendingRegistrationRepository.java` guardan las solicitudes pendientes y permiten consumir un token vigente.
- `service/RegistrationService.java` genera los enlaces, envía los correos y coordina la confirmación.
- `service/UserService.java` valida los datos, comprueba los duplicados y genera el hash BCrypt de la contraseña al crear la cuenta.
- `web/UserController.java` gestiona las rutas de registro y muestra el resultado del alta.
- `templates/registro.html`, `templates/confirmar-registro.html` y `templates/login.html` muestran la solicitud de enlace, el formulario de alta y el mensaje de confirmación.

## Base de datos

La configuración actual está en `src/main/resources/application.properties`:

- Base H2 en memoria: `jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE`.
- `spring.jpa.hibernate.ddl-auto=update`.
- Consola H2 habilitada.

Los datos en memoria se pierden al cerrar la aplicación. La configuración actual no debe presentarse como configuración de producción.

La consola H2 se configura para desarrollo. No introducir credenciales reales ni datos personales en ejemplos o registros.

## Seguridad actual

`SecurityConfig` permite explícitamente las rutas públicas de inicio, registro, recuperación, recursos estáticos y detalle de notificaciones, además de la consola H2. Las rutas de propietario (`/propiedades/nueva`, `/propietario/**`) y de inquilino (`/alquileres/**`, `/inquilino/**`, `/lista-deseos/**`) requieren su rol correspondiente. Pagos, notificaciones y cierre de sesión requieren autenticación; las demás rutas también requieren autenticación (`anyRequest().authenticated()`).

Al describir la seguridad, distinguir estas reglas de Spring Security de las comprobaciones adicionales que realizan los controladores y servicios.
```sql
SELECT * FROM USERS;
```
Para conectarse a la consola, se usa la URL jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE, el usuario sa y una contraseña vacía. Al detener la aplicación, los datos en memoria se pierden.

# Gestión de inicio de sesión

Nester comprueba la contraseña mediante BCrypt y envía un código de seis cifras al correo guardado en la cuenta. El usuario completa el acceso en el navegador donde lo inició. La sesión se abre al validar el código y se guarda el usuario bajo `usuarioLogueado`.

| Ruta | Comportamiento |
| --- | --- |
| `GET /login` | Muestra el formulario de correo y contraseña. |
| `POST /login` | Comprueba las credenciales y envía el código. |
| `GET /login/verificar` | Muestra el formulario si hay un intento pendiente en el navegador. |
| `POST /login/verificar` | Comprueba el código, lo consume y abre la sesión si es válido. |
| `POST /login/reenviar` | Envía un código nuevo y sustituye el anterior. Se permite un envío por minuto por cuenta durante la verificación. |
| `POST /logout` | Invalida la sesión. |

El código caduca a los cinco minutos. Tras cinco intentos fallidos hay que volver a introducir el correo y la contraseña. El reenvío conserva los intentos restantes. El servicio `EmailLoginService` guarda un HMAC del código en la tabla `email_login_challenges` y mantiene la clave en la memoria del proceso. Por ello, tras reiniciar la aplicación la clave cambia y los desafíos de autenticación pendientes quedan invalidados; el usuario debe iniciar sesión de nuevo.

## Detalle de notificaciones

El enlace **Ver notificación en Nester** del correo abre `GET /notificaciones/{notificationId}`. Spring Security permite que esa petición llegue al controlador antes de iniciar sesión. Si el usuario aún no ha entrado, el controlador guarda el identificador de la notificación en la sesión y redirige a `/login`. Al validar el código de correo, se consume el identificador y se vuelve al detalle. Si no había una notificación pendiente, se vuelve al inicio.

El servicio busca la notificación por identificador y destinatario. El controlador devuelve un 404 si no existe o pertenece a otra cuenta. Cuando la encuentra, el servicio guarda el estado de lectura en la misma transacción y la vista muestra **Leída** con el contador de la cabecera actualizado. El listado y el formulario para marcar como leída requieren una sesión autenticada.

Desde el listado, cada notificación también se puede borrar mediante el botón con el icono de papelera. La vista pide confirmación antes de enviar el formulario `POST /notificaciones/{notificationId}/borrar`. El servicio busca la notificación por identificador y destinatario autenticado y elimina solo esa notificación; si no existe o pertenece a otra cuenta, no se borra.

Para comprobar el recorrido en local, crea una solicitud de alquiler con una cuenta de inquilino y abre el correo que recibe el propietario. Sigue el enlace en una ventana sin sesión, introduce las credenciales del propietario y verifica el código recibido en esa misma ventana. Comprueba que ves el mensaje de la solicitud, que figura como **Leída** y que ese estado se conserva al volver al listado.

## Recuperación de contraseña

| Ruta | Comportamiento |
| --- | --- |
| `GET /recuperar-contrasena` | Muestra el formulario para solicitar el enlace. |
| `POST /recuperar-contrasena` | Programa la solicitud en segundo plano y muestra el mismo mensaje exista o no la cuenta. |
| `GET /restablecer-contrasena` | Comprueba el enlace y muestra el formulario de contraseña nueva. Abrir la página no consume el enlace. |
| `POST /restablecer-contrasena` | Valida las dos contraseñas, actualiza el hash BCrypt, consume el enlace y elimina cualquier código de inicio de sesión pendiente. Redirige a `/login` y envía un aviso por correo. |

`PasswordRecoveryController` gestiona las rutas y las vistas `recuperar-contrasena.html` y `restablecer-contrasena.html`. `PasswordRecoveryService` genera un token aleatorio y guarda solo su hash SHA-256 en `password_reset_requests`. El enlace caduca a los 20 minutos. Se puede solicitar uno nuevo tras esperar un minuto y el nuevo enlace sustituye al anterior. El cambio de contraseña, el consumo del enlace y la revocación del código pendiente se realizan en la misma transacción.

`AuthenticatedSessionConfig` invalida las sesiones anteriores cuando vuelven a hacer una petición. El correo usa la misma configuración SMTP que el registro. En local, Mailpit captura los mensajes. Los enlaces se construyen a partir de `NESTER_PUBLIC_URL`, que debe usar HTTPS en un despliegue público.

## Ayuda de acceso

`GET /login/ayuda` muestra el formulario enlazado desde el pie de página y la pantalla de verificación. `POST /login/ayuda` exige correo de contacto, asunto y descripción. El servicio comprueba el formato del correo con Apache Commons Validator. Si hay una verificación pendiente, el correo asociado se obtiene de la cuenta vinculada al intento.

`AccountSupportService` envía el mensaje al destinatario configurado en `NESTER_SUPPORT_EMAIL` mediante el mismo servidor SMTP del registro. La confirmación muestra una referencia. Durante la verificación, la sesión conserva esa referencia para evitar duplicados dentro del mismo intento. Si falla el envío, se muestra un error que permite reintentar. La cuenta conserva sus credenciales y su estado durante este proceso.

## Base de datos

H2 funciona en memoria y sus datos se pierden al detener la aplicación. La configuración de desarrollo permite consultar las tablas desde `/h2-console` con la URL `jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE`, el usuario `sa` y una contraseña vacía.

## Flujos web principales

- Inicio y catálogo público con búsqueda: `GET /`.
- Registro e inicio de sesión: `/registro` y `/login`.
- Publicación de inmuebles: `/propiedades/nueva`.
- Solicitud y reserva inmediata: `/alquileres/solicitar` y `/alquileres/reservar`.
- Consulta de periodos ocupados: `/api/propiedades/{propertyId}/fechas-ocupadas`.
- Pago simulado: `/pagos/{requestId}`.
- Gestión de solicitudes del propietario: `/propietario/solicitudes`.
- Inmuebles del propietario: `GET /propietario/propiedades`, muestra solo los inmuebles del propietario autenticado.

Cada `PropertyRoom` pertenece a un inmueble y tiene su propio nombre, capacidad y precio por noche. Las publicaciones nuevas ofrecen la vivienda completa o habitaciones individuales según el tipo seleccionado. Una reserva de vivienda completa en un inmueble anterior con oferta mixta ocupa todas sus habitaciones durante las fechas aprobadas.

## Búsqueda avanzada del catálogo (Issue #111)

`GET /` admite parámetros opcionales para filtrar el catálogo:

- `destino`: texto buscado en ciudad, país o título (con escape de comodines `%`, `_` y `!`).
- `type`: tipo de inmueble (`PISO`, `CASA`, `HABITACION`).
- `bookingMode`: `DIRECT`, `REQUEST` o `BOTH`.
- `politicaCancelacion`: `NO_REEMBOLSABLE`, `REEMBOLSABLE` o `REEMBOLSABLE_50_PER`.
- `complements`: comodidades exigidas (deben estar todas las seleccionadas).
- `checkIn` y `checkOut`: fechas ISO (`YYYY-MM-DD`).
- `minPrice` y `maxPrice`: rango de precio por noche.
- `guests`: número mínimo de huéspedes.

Reglas aplicadas en `PropertyService.buscarAlojamiento`:

- Si se envían ambas fechas se exige `checkOut > checkIn`; si solo llega una, se ignora el filtro de fechas.
- `minPrice` y `maxPrice` deben ser no negativos y, si coinciden ambos, `minPrice <= maxPrice`.
- `guests`, si se informa, debe ser al menos 1.
- En viviendas completas, la consulta excluye inmuebles con una solicitud o reserva en estado bloqueante que se solape con el rango solicitado.
- En ofertas solo por habitaciones, la consulta devuelve una sola ficha si al menos una misma habitación cumple los filtros de precio, capacidad y fechas. Un periodo bloqueante para la vivienda completa también impide reservar cualquiera de sus habitaciones.

En `home.html`, las fechas y los huéspedes se muestran en la barra principal y el rango de precio dentro de «Filtros avanzados». El bloque de filtros avanzados se abre automáticamente cuando hay algún filtro avanzado activo y todos los valores se conservan tras enviar el formulario. La búsqueda sigue siendo accesible sin iniciar sesión.

## Búsqueda básica de alojamiento (Issue #37)

`GET /` admite los parámetros opcionales `destino` y `type`. El filtro por `destino` se aplica sobre `city`, `country` y `title`, sin distinguir mayúsculas y con coincidencia parcial. Si un parámetro no se informa o está vacío, no se aplica. Si ambos faltan, se devuelven todos los inmuebles publicados. La búsqueda es accesible sin iniciar sesión.

## Filtros avanzados de búsqueda (Issue #38)

En la misma página, el panel «Filtros avanzados» añade `bookingMode`, `politicaCancelacion` y `complements`. El filtro de comodidades aplica intersección: solo devuelve inmuebles que tienen todas las comodidades seleccionadas. El filtro de `bookingMode = DIRECT` incluye `{DIRECT, BOTH}`; `REQUEST` incluye `{REQUEST, BOTH}`; si no se informa, se aceptan todos los modos.

`Property` incorpora el enum `PoliticaCancelacion` (`NO_REEMBOLSABLE`, `REEMBOLSABLE`, `REEMBOLSABLE_90_PER`) y el campo `politicaCancelacion` en la tabla `properties`. `publicar.html` incluye un selector de política de cancelación y `PropertyController.publicar` lo recibe y persiste.

## Lista de deseos (Issues #40, #49 y #92)

La entidad `Wishlist` se guarda en la tabla `wishlists` (1-a-1 con `User` y tabla intermedia `wishlist_properties`). Cada usuario tiene como máximo una lista, que se crea de forma perezosa la primera vez que la necesita.

Solo los usuarios con rol `INQUILINO` disponen de lista de deseos. `WishlistService` rechaza cualquier rol distinto con `IllegalArgumentException` (`requireInquilino`); `WishlistController` redirige a `/` si el rol no es `INQUILINO`; y las vistas (`cabecera.html`, `home.html`, `lista.html`) usan `esInquilino` para mostrar el enlace y los botones.

Rutas:

- `GET /lista-deseos`: muestra la lista del inquilino logueado.
- `POST /lista-deseos/{propertyId}/agregar` y `POST /lista-deseos/{propertyId}/quitar`: aceptan `origen` opcional (`deseos`, `lista`, otro o ausente) y redirigen a `/lista-deseos`, `/lista` o `/` respectivamente.

`Property` implementa `equals`/`hashCode` por `id` para que `Set<Property>` funcione con JPA.

## Habitaciones y reserva directa (Issues #33 y #35)

La entidad `PropertyRoom` pertenece a una `Property` y define nombre, capacidad y precio por noche. La publicación en `publicar.html` permite ofertar habitaciones individuales además de la vivienda completa. Las solicitudes y reservas pueden asociarse a una habitación o a la vivienda completa.

`Property.BookingMode` (`DIRECT`, `REQUEST`, `BOTH`) determina el flujo de reserva:

- `DIRECT`: reserva directa con pago en `POST /alquileres/reservar`.
- `REQUEST`: solicitud con aprobación del propietario en `POST /alquileres/solicitar`.
- `BOTH`: el inquilino elige entre solicitud y reserva directa.

Los conflictos de fechas se comprueban por habitación cuando se reserva una habitación concreta, y por vivienda completa cuando se reserva la vivienda completa.

## Gestión y navegación de propiedades

- `GET /` muestra el catálogo público y los filtros. La ruta `/lista` y su plantilla se retiraron.
- `GET /propiedades/nueva` y `POST /propiedades/nueva` permiten publicar a propietarios. Tras publicar, la aplicación redirige a `/propietario/propiedades`.
- `GET /propietario/propiedades` muestra las propiedades del propietario autenticado y ofrece las acciones de crear y editar.
- `GET` y `POST /propietario/propiedades/{propertyId}/editar` cargan y actualizan una propiedad propia. Tanto el controlador como el servicio comprueban el rol y la pertenencia de la propiedad.
- `POST /propietario/propiedades/{propertyId}/borrar` permite borrar una propiedad propia si no tiene solicitudes o todas están canceladas. El borrado elimina sus solicitudes canceladas, pagos, notificaciones, imágenes guardadas y referencias en listas de deseos.
- El formulario de publicación y edición vuelve a `/propietario/propiedades`. Las solicitudes de alquiler y los cambios de lista de deseos iniciados desde la portada vuelven a `/` cuando no hay un pago pendiente.
- Al crear una solicitud de alquiler, `RentalRequestService` comprueba los conflictos y construye la solicitud con su requisito de aprobación. Las solicitudes que requieren aprobación se notifican al propietario; el periodo de pago empieza cuando este las aprueba. Las reservas directas inician el pago al crearse.
- La fecha de entrada debe ser como mínimo pasado mañana. El calendario de reservas de la portada y de la lista de deseos desactiva las fechas anteriores.

En edición, el propietario puede marcar imágenes concretas para eliminarlas y añadir otras. Las imágenes no seleccionadas se conservan; el total final debe ser como máximo cinco. Solo se aceptan rutas que ya pertenecen a la propiedad. Los archivos nuevos se eliminan si falla la actualización y los archivos retirados se borran después de guardar.

### Publicación según el tipo de alojamiento (issue #144)

- **Habitación** abre «Alquilar habitaciones» y deshabilita el precio de vivienda completa. El propietario puede ofertar entre una habitación y el total declarado. Cada una requiere nombre, capacidad y precio positivo por noche. El inmueble se guarda con `pricePerNight` vacío en H2 y las tarifas quedan en sus habitaciones.
- **Casa** y **Piso** exigen un precio positivo por noche para la vivienda completa. El formulario deshabilita los campos de habitación al cambiar a estos tipos, de modo que quedan fuera del envío. El código postal se guarda como texto compuesto por dígitos, incluidos los ceros iniciales.
- En el catálogo y en la lista de deseos, cada inmueble publicado solo por habitaciones ocupa una ficha con el precio de la habitación más barata precedido de «Desde». Para ver el calendario y reservar hay que elegir una habitación. El servidor calcula el total con su tarifa y la duración de la estancia.
- Las ofertas mixtas anteriores se conservan al editar sin cambiar el tipo Casa o Piso. Al guardar una edición de tipo Habitación se aplican las reglas de oferta por habitaciones. La edición conserva el identificador de las habitaciones que mantienen su nombre y rechaza retirar una habitación con solicitudes o reservas asociadas.

La cabecera compartida ordena primero las acciones del rol, después el cierre de sesión y al final las notificaciones. El botón de cierre de sesión comparte tipografía y tamaño con los enlaces. Los estilos de formulario solo se aplican al contenido de `main`; los avisos de éxito, error y estado se centran. El botón para publicar desde «Mis propiedades» también queda centrado.

## Flujo y capas

Consultar los controladores para el comportamiento vigente. Actualizar esta lista si cambian rutas o permisos.

## Ejecución

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
.\mvnw.cmd verify
```

Linux o macOS:

```bash
./mvnw spring-boot:run
./mvnw test
./mvnw verify
```

La aplicación local se inicia normalmente en `http://localhost:8080`.

## Documentación relacionada

- `../testing/TESTS_PLAN.md`: casos y estado de pruebas.
- `../QUALITY_PLAN.md`: objetivos de calidad y deuda priorizada.

## Sesion 7

Hemos añadido JaCoCo al pom.xml
Hemos añadido en el AGENTS.md la skill para que el asistente de IA entienda que hacer con el JaCoCo.

# Mantenimiento de reservas, pagos e inmuebles

- **Flujo de solicitudes y reservas (3.1 y 3.2).** `POST /alquileres/solicitar` deja las solicitudes que requieren aprobación en `SOLICITADA`, avisa al propietario y vuelve a la portada. Al aprobar, el propietario inicia el plazo de pago y se notifica al inquilino. El inquilino dispone de hasta tres días desde la aprobación y el plazo vence 24 horas antes de la entrada si ese límite llega antes. Si el límite ya pasó, no se puede aprobar la solicitud. `POST /alquileres/reservar` y las solicitudes sin aprobación inician el pago al crearse y llevan a `/pagos/{id}`. El pago completado confirma la reserva.
- **Consultas sin uso (3.3 y 3.4).** Se retiran `getPendingRequestsForOwner`, su consulta de repositorio y la sobrecarga `getOccupiedPeriods(Long)`. El panel del propietario usa `getRequestsForOwner` y la consulta de disponibilidad acepta un identificador de habitación opcional.
- **Transición de estado (3.5).** `RentalRequestService` usa `RentalRequest.startPaymentPeriod()` al crear una reserva inmediata o al aprobar una solicitud. La operación exige el estado `SOLICITADA`, fija el vencimiento como el menor entre tres días desde el inicio del pago y 24 horas antes de la entrada, y cambia el estado a `PENDIENTE_PAGO`. `PaymentService.pay` confirma la reserva al completar el pago.
- **Persistencia de pagos (3.6).** `PaymentService.pay` guarda una vez el resultado de cada intento procesado por la pasarela simulada. Si el pago se aprueba, JPA persiste en la misma transacción la confirmación de la reserva. Si falla, la solicitud permanece pendiente de pago y se puede reintentar dentro del plazo.
- **Colección de habitaciones (3.7 y 3.8).** `getRooms()` devuelve una vista de solo lectura y las altas y bajas se realizan con `addRoom` y `removeRoom`. JPA gestiona la eliminación de huérfanos sobre la colección original.
- **Datos de ejemplo (3.9).** `DemoDataLoader` declara `BookingMode.BOTH` explícitamente, el mismo modo que antes expresaba con `true`. El constructor con booleano sigue disponible por compatibilidad.

## Comprobaciones de regresión

- Desde la portada, usar «Reservar directamente» y comprobar que el pago conserva la vivienda o habitación seleccionada y que se puede continuar desde «Mis reservas».
- Enviar una solicitud para un inmueble `REQUEST` y comprobar que el propietario recibe la notificación sin que el inquilino pase por el pago. Aprobarla y comprobar que el inquilino recibe el enlace de pago; al pagar, la reserva queda confirmada. Rechazar otra solicitud y comprobar que no se requiere un reembolso. Consultar también las fechas ocupadas de la vivienda completa y de una habitación.
- Simular un pago fallido y reintentarlo con un pago aprobado. Comprobar que se conserva un solo registro de pago, que la reserva permanece pendiente de pago tras el fallo y que, tras aprobarse el pago, queda confirmada.
- Añadir y retirar una habitación sin reservas asociadas. Comprobar que la publicación muestra las habitaciones restantes y que JPA elimina la habitación retirada.

## Encapsulación del dominio y refactorización de servicios 

`Property.getComplements()` y `Wishlist.getProperties()` devuelven vistas de solo lectura de sus colecciones. El controlador de favoritos accede a las propiedades mediante `WishlistService`, que carga la colección dentro de una transacción.

`PropertyRoom.equals()` y `hashCode()` se basan en el identificador de persistencia, para que `removeRoom` pueda retirar una habitación obtenida desde la base de datos. Al publicar una propiedad, `PropertyService` elimina los espacios exteriores del título, país, ciudad, código postal, dirección y descripción antes de validar y guardar el inmueble.

`RentalRequestService` comparte la validación de usuario, propiedad, habitación, fechas, capacidad y conflictos, además del cálculo del precio y la creación de `RentalRequest`. Se conservan las diferencias funcionales entre una solicitud de alquiler y una reserva inmediata.

La prueba de `PropertyRoom` comprueba la eliminación de una habitación recuperada de la base de datos. Las pruebas de `PropertyService` comprueban el rechazo de datos inválidos y el recorte de espacios en los campos de texto.

## Información e imágenes de las propiedades 

El enum `Property.Complement` incluye calefacción, cocina, televisión, parking, piscina, jacuzzi, ascensor y balcón, además de los complementos existentes. El formulario y las vistas muestran etiquetas legibles para cada complemento.

El formulario `POST /propiedades/nueva` permite subir hasta cinco imágenes JPG, PNG o WebP de hasta 5 MB cada una. Los archivos se guardan en `uploads/properties` con nombres generados por la aplicación. La propiedad conserva las rutas ordenadas en la colección JPA `property_images` y se sirven mediante `/uploads/**`. La carpeta local de subidas está excluida de Git. Se puede cambiar su ubicación con `NESTER_UPLOAD_DIR`.

Las propiedades muestran una miniatura y una galería en la portada, la lista de deseos y el panel del propietario.

## Cobro al solicitar una reserva y reembolso al rechazarla 

El pago se realiza al enviar la solicitud o la reserva directa, antes de la decisión del propietario:

- `RentalRequest` incorpora el atributo `requiresApproval` para distinguir solicitudes con aprobación (`REQUEST` o `BOTH` por solicitud) de reservas directas (`DIRECT` o `BOTH` por reserva inmediata).
- Al crear la solicitud se pasa a `PENDIENTE_PAGO` con un plazo de tres días.
- Si el pago falla, la solicitud sigue en `PENDIENTE_PAGO` y puede reintentarse en `/pagos/{requestId}` sin duplicar el registro.
- Si el pago se completa y `requiresApproval` es verdadero, la solicitud pasa a `SOLICITADA` y se notifica al propietario.
- Si la reserva es directa (`requiresApproval = false`), pasa directamente a `CONFIRMADA`.
- Al aprobar una `SOLICITADA` pagada, se confirma (`CONFIRMADA`) sin realizar un segundo cobro.
- Al rechazar una `SOLICITADA` pagada, la solicitud pasa a `RECHAZADA`, el pago a `REEMBOLSADO` una única vez y se notifica al inquilino (rechazo y reembolso).
- Las fechas se consideran bloqueadas en estados `PENDIENTE_PAGO`, `SOLICITADA` y `CONFIRMADA`.

## Política de cancelación y reembolsos 

La página de pago muestra la política del inmueble antes de confirmar el pago.
Las publicaciones nuevas pueden elegir devolución total (100 %), parcial (50 %)
o no reembolsable (0 %). Se adopta el 50 % de la política parcial que aparece
en el diagrama del enunciado. Las propiedades existentes con la política del
90 % conservan su valor y su cálculo de reembolso, pero esa política ya no se
ofrece en el filtro del catálogo.

Cuando el inquilino cancela una reserva confirmada antes del día de entrada,
`RentalRequestService` calcula la devolución sobre el importe del pago completado
y redondea a céntimos con `HALF_UP`. Si el resultado es positivo, el pago se
marca como `REEMBOLSADO`, conserva el importe original y guarda por separado
el importe devuelto en `refunded_amount`. La notificación al inquilino indica
ese importe. Con una devolución de cero euros, la reserva se cancela y el
pago sigue completado. El propietario recibe el aviso de cancelación en ambos
casos. Los reembolsos históricos sin importe registrado se interpretan como
totales, que era el comportamiento anterior.

Para comprobarlo, publica un inmueble con política parcial, realiza un pago
simulado y cancela desde «Mis reservas». Antes de pagar debe aparecer «Reembolsable
al 50 %». Un pago de 100,01 € debe generar un reembolso simulado de 50,01 €.
`PaymentServiceIntegrationTest` comprueba la pantalla de pago, los casos de
100 %, 50 %, 0 % y 90 %, y el rechazo de una segunda cancelación.

Verificación del 22/12/2026 sobre la base `a6f182b` con los cambios de esta
issue. `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`. Surefire
registró 48 pruebas, con 0 fallos, 0 errores y 0 omitidas.

## Vista ampliada de imágenes 

Las imágenes de portada y de galería se pueden abrir en un visor compartido desde el inicio, el catálogo, la lista de deseos y el panel del propietario. El visor conserva las proporciones de la imagen para mostrarla completa y se puede cerrar con el botón, con `Esc` o haciendo clic fuera de ella.

## Limitaciones del entorno

- H2 en memoria: los datos se pierden al detener la aplicación.
- Imágenes locales en `uploads/properties`, excluidas de Git.
- Pasarela de pago simulada con datos ficticios; no se almacenan tarjetas ni credenciales reales.
- La clave HMAC del código de inicio de sesión reside en memoria del proceso.

## Corrección de la reserva directa (Issue #140)

En la página de pago, los estilos del formulario se limitan al contenido principal para no alterar el formulario de cierre de sesión de la cabecera. El botón de reserva directa conserva el estilo habilitado mientras se puede utilizar.

El controlador acepta fechas ausentes para que `RentalRequestService` pueda validar la petición y devolver un error controlado. Se retiró un bloque duplicado de validación que había quedado en el servicio. Se mantienen las validaciones de fecha, disponibilidad, modo de reserva y rol del usuario.

`PaymentServiceIntegrationTest` comprueba el rechazo controlado cuando faltan fechas, la redirección al pago con fechas válidas y el bloqueo del propietario.

## Reserva desde la lista de deseos (Issue #146)

Las tarjetas de la lista de deseos ofrecen las opciones de alquiler según el modo de reserva del inmueble. El inquilino puede elegir vivienda completa o habitación, seleccionar fechas y huéspedes y consultar el precio, igual que desde el inicio. Se conserva la opción de quitar el inmueble de la lista.

Los formularios indican el origen `deseos`. Las solicitudes y los errores vuelven a la lista de deseos; una reserva directa válida continúa a la página de pago. Se mantienen las restricciones de acceso para inquilinos.

## Mejora de reservas (Issue #154)

La entrada de una reserva debe ser como mínimo pasado mañana. `RentalRequestService`
aplica la validación y `calendario-alquiler.js`, compartido por la portada y la
lista de deseos, desactiva en el calendario las fechas anteriores.

Desde «Mis propiedades», el propietario puede borrar un inmueble mediante
`POST /propietario/propiedades/{propertyId}/borrar` si le pertenece y no tiene
solicitudes o todas están canceladas. Las solicitudes en cualquier otro estado
bloquean el borrado. Al borrar se eliminan las solicitudes canceladas y sus
pagos y notificaciones, las imágenes guardadas y las referencias en listas de
deseos. Las acciones de edición y borrado aparecen juntas.

El filtro de cancelación ofrece las políticas actuales: 0 %, 50 % y 100 %. La
política del 90 % se conserva para inmuebles antiguos y sus reembolsos, pero no
se ofrece en el buscador.

## Pulido de detalles y corrección de bugs (Issue #85 / PR #98)

Conjunto de correcciones aplicadas en la rama `caracteristica/85-pulir-detalles` y fusionadas con `desarrollo` en la PR #98, con conflictos resueltos manualmente:

- **Reserva directa con habitación (#2.1).** `RentalRequestController.reserveImmediately` recibe `roomId` y `RentalRequestService.reserveImmediately` lo usa para capacidad, precio y comprobación de conflictos por habitación.
- **Reserva directa en `/lista` (#2.2, #2.3).** La lista muestra el botón correcto según `bookingMode` (`DIRECT` / `REQUEST` / `BOTH`) y permite la reserva directa cuando corresponde. El texto de `BOTH` es coherente con `home.html`.
- **Solicitudes visibles y cancelables (#2.5, #2.6).** `getUpcomingReservationsForTenant` incluye `SOLICITADA` además de `PENDIENTE_PAGO` y `CONFIRMADA`. `cancelRental` permite cancelar también solicitudes `SOLICITADA`. `RentalRequest.cancelBeforePayment()` acepta `SOLICITADA` y `PENDIENTE_PAGO`.
- **Notificación al propietario (#2.7).** `PaymentService.pay` notifica al propietario cuando el pago se completa. Se evita la doble notificación que aparecía por llamar a la vez a `notifyOfConfirmation` y `notifyOwnerOfConfirmedReservation`.
- **Conflictos por habitación (#2.8).** `hasConflictingRequest` filtra por `roomId` en ambos flujos (solicitud y reserva directa).
- **Redirección tras reserva directa (#2.9).** Si la reserva queda pendiente de pago, se redirige a `/pagos/{id}`.
- **Presentación (#2.4).** `publicar.html` usa el fragmento común de cabecera en lugar de una cabecera inline. `lista.html` se convierte a tarjetas desplegables con los mismos estilos que la portada. `mis-reservas.html` se limpia de estados `APROBADA` deprecated.
- **Estilos.** `styles.css` combina las reglas nuevas (tarjetas de lista, tarjetas de mis reservas, botón de reserva directa habilitado) con las de filtros y wishlist; se eliminan duplicados.
