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

## Estado actual
El registro básico de usuarios como inquilino o propietario ya está implementado.
En esta iteración se ha implementado el **inicio de sesión (Login)**. Los permisos específicos según el tipo de usuario (que un Inquilino vea cosas distintas a un Propietario) siguen estando pendientes.

## Modelo
Se reutiliza la entidad `User`, que se guarda en la tabla `users` e incluye nombre, apellidos, email, teléfono, contraseña y tipo de usuario. Los tipos posibles son INQUILINO y PROPIETARIO.
Para el login, se utiliza el `email` (que es único) y la `password` (que está cifrada con BCrypt).

## Flujo de inicio de sesión
- **GET /login**: muestra el formulario de inicio de sesión.
- **POST /login**: recibe los datos (email y contraseña), comprueba si el email existe y valida la contraseña.
  - Si el login es correcto, se guarda el objeto `User` en la sesión (`HttpSession`) bajo la clave `usuarioLogueado` y se redirige a `/`.
  - Si hay un error (el email no existe o la contraseña no coincide), se vuelve a `/login` y se muestra el mensaje correspondiente de forma controlada.

## Capas
- `domain/User.java`: entidad y tipos de usuario.
- `repository/UserRepository.java`: persistencia y consultas por email (método `findByEmail`).
- `service/UserService.java`: lógica de inicio de sesión. Normaliza el email, busca al usuario, valida la contraseña usando el `PasswordEncoder` (BCrypt) y lanza una excepción controlada si falla.
- `web/UserController.java`: rutas web (`GET /login` y `POST /login`).
- `templates/login.html`: formulario de inicio de sesión (con protección CSRF usando `th:action`).
- `config/SecurityConfig.java`: configuración de seguridad y definición del bean `BCryptPasswordEncoder`.

## Base de datos
Se usa H2 en memoria. La consola está disponible en `/h2-console` mientras la aplicación está arrancada. Para consultar los usuarios (y verificar que el login busca correctamente):

`SELECT * FROM USERS;`

Para conectarse a la consola, se usa la URL `jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE`, el usuario `sa` y una contraseña vacía. Al detener la aplicación, los datos en memoria se pierden.

# Gestión de inmuebles

## Estado actual

Los usuarios con rol `PROPIETARIO` pueden publicar inmuebles y consultar el listado.

## Modelo y persistencia

La entidad `Property` contiene los datos del inmueble y una relación con el propietario (`User`). Los complementos se guardan en la tabla `property_complements`.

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
