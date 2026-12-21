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

Se usa H2 en memoria. La consola está disponible en `/h2-console` mientras
la aplicación está arrancada. Para consultar los usuarios:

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

El código caduca a los cinco minutos. Tras cinco intentos fallidos hay que volver a introducir el correo y la contraseña. El reenvío conserva los intentos restantes. El servicio `EmailLoginService` guarda un HMAC del código en la tabla `email_login_challenges` y mantiene la clave en la memoria del proceso.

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

`GET /login/ayuda` muestra el formulario solo cuando el navegador tiene un inicio de sesión pendiente tras comprobar la contraseña. `POST /login/ayuda` valida el correo de contacto y la descripción, y admite una referencia de reserva opcional. El correo anterior se obtiene de la cuenta vinculada al intento de inicio de sesión.

`AccountSupportService` envía el mensaje al destinatario configurado en `NESTER_SUPPORT_EMAIL` mediante el mismo servidor SMTP del registro. Se guarda la referencia del envío en la sesión para evitar duplicados dentro del mismo intento. Si falla el envío, se muestra un error que permite reintentar. La cuenta conserva sus credenciales y su estado durante este proceso.

## Base de datos

H2 funciona en memoria y sus datos se pierden al detener la aplicación. La configuración de desarrollo permite consultar las tablas desde `/h2-console` con la URL `jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE`, el usuario `sa` y una contraseña vacía.

# Gestión de inmuebles

## Estado actual

Los usuarios con rol `PROPIETARIO` pueden publicar inmuebles y consultar el listado.

## Modelo y persistencia

La entidad `Property` contiene los datos del inmueble y una relación con el propietario (`User`). Los complementos se guardan en la tabla `property_complements`.

Una vivienda también puede incluir habitaciones ofertables de forma independiente. Cada `PropertyRoom` pertenece a una vivienda y define su nombre, capacidad y precio por noche. Las solicitudes se asocian a una habitación concreta o a la vivienda completa; una reserva de vivienda completa ocupa todas sus habitaciones durante las fechas aprobadas.

## Flujo y capas

- `GET /propiedades/nueva`: muestra el formulario a propietarios.
- `POST /propiedades/nueva`: guarda el inmueble asociado al propietario de la sesión y redirige al listado.
- `GET /lista`: muestra los inmuebles publicados.
- `domain/Property.java`: entidad del inmueble.
- `repository/PropertyRepository.java`: acceso a los datos.
- `service/PropertyService.java`: publicación y consulta de inmuebles.
- `web/PropertyController.java`: formulario y publicación.
- `templates/publicar.html`: formulario de publicación.
- `templates/lista.html`: listado de inmuebles.

# Búsqueda de alojamiento

## Estado actual

Está implementada la búsqueda de alojamientos desde la página de inicio. Cualquier usuario, registrado o no, puede filtrar los inmuebles publicados por destino y tipo de inmueble. Los filtros avanzados (comodidades, política de cancelación, reserva inmediata) y la búsqueda por fechas quedan pendientes y se abordan en issues posteriores.

## Modelo

Se reutiliza la entidad `Property`, que contiene título, país, ciudad, código postal, dirección, tipo (`PISO`, `CASA`, `HABITACION`), habitaciones, camas, baños, capacidad de huéspedes, complementos, descripción, precio por noche y propietario.

La búsqueda por destino se aplica sobre `city`, `country` y `title`, sin distinguir mayúsculas de minúsculas y con coincidencia parcial. El filtro por tipo se aplica sobre `PropertyType` cuando se selecciona un tipo concreto.

## Flujo de búsqueda

- `GET /`: muestra el formulario de búsqueda y el listado de resultados.
  - Parámetros opcionales: `destino` y `type`.
  - Si `destino` está vacío o solo tiene espacios, se trata como `null`.
  - Si `type` no se selecciona, no se filtra por tipo.
  - Si ambos están vacíos, se devuelven todos los inmuebles publicados.
- La búsqueda es accesible sin iniciar sesión. Las acciones de reserva que se muestran en cada resultado redirigen a `/login` si el usuario no ha iniciado sesión.

## Capas

- `domain/Property.java`: entidad del inmueble y enumerados `PropertyType` y `Complement`.
- `repository/PropertyRepository.java`: consulta `buscarAlojamiento(destino, type)` con filtros opcionales.
- `service/PropertyService.java`: normaliza `destino` y delega en el repositorio.
- `web/HomeController.java`: rutas `GET /` (búsqueda) y `GET /lista` (listado completo).
- `templates/home.html`: formulario de búsqueda y tarjetas de resultados.
- `templates/lista.html`: listado en tabla de todos los inmuebles.
- `static/css/styles.css`: estilos del buscador y de las tarjetas.
- `static/js/calendario-alquiler.js`: selección de fechas y cálculo de precio en el panel de alquiler de cada resultado.

## Sesion 7
Hemos añadido JaCoCo al pom.xml
Hemos añadido en el AGENTS.md la skill para que el asistente de IA entienda que hacer con el JaCoCo.

# Mantenimiento de reservas, pagos e inmuebles

- **Flujo de reserva directa (3.1 y 3.2).** En `/lista`, el botón «Ir al pago» para inmuebles `DIRECT` envía el formulario a `POST /alquileres/solicitar`. El servicio deja la reserva en `PENDIENTE_PAGO` y el controlador redirige a `/pagos/{id}`. En la portada, «Reservar directamente» usa `POST /alquileres/reservar` y lleva a «Mis reservas». Se conservan las dos rutas.
- **Consultas sin uso (3.3 y 3.4).** Se retiran `getPendingRequestsForOwner`, su consulta de repositorio y la sobrecarga `getOccupiedPeriods(Long)`. El panel del propietario usa `getRequestsForOwner` y la consulta de disponibilidad acepta un identificador de habitación opcional.
- **Transición de estado (3.5).** La aprobación por el propietario y las dos rutas de reserva directa usan `RentalRequest.startPaymentPeriod()`. La operación exige el estado `SOLICITADA`, fija el plazo de tres días y cambia el estado a `PENDIENTE_PAGO`.
- **Persistencia de pagos (3.6).** `PaymentService.pay` guarda una vez el resultado de cada intento procesado por la pasarela simulada. Si el pago se aprueba, JPA persiste también la confirmación de la solicitud en la misma transacción. Si falla, la solicitud permanece pendiente de pago y se puede reintentar dentro del plazo.
- **Colección de habitaciones (3.7 y 3.8).** `getRooms()` devuelve una vista de solo lectura y las altas y bajas se realizan con `addRoom` y `removeRoom`. JPA gestiona la eliminación de huérfanos sobre la colección original.
- **Datos de ejemplo (3.9).** `DemoDataLoader` declara `BookingMode.BOTH` explícitamente, el mismo modo que antes expresaba con `true`. El constructor con booleano sigue disponible por compatibilidad.

## Comprobaciones de regresión

- Desde `/lista`, usar «Ir al pago» con un inmueble `DIRECT` y comprobar que la reserva pendiente conserva la habitación seleccionada. Desde la portada, usar «Reservar directamente» y comprobar el acceso al pago en «Mis reservas».
- Enviar una solicitud para un inmueble `REQUEST`, aprobarla como propietario y comprobar el plazo de pago. Consultar las fechas ocupadas de la vivienda completa y de una habitación.
- Simular un pago fallido y reintentarlo con un pago aprobado. Comprobar que se conserva un solo registro de pago, que la reserva sigue pendiente tras el fallo y que se confirma al aprobarse.
- Añadir y retirar una habitación sin reservas asociadas. Comprobar que la publicación muestra las habitaciones restantes y que JPA elimina la habitación retirada.
