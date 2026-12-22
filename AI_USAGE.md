# Registo de uso de IA

Este documento recoge los usos relevantes de inteligencia artificial realizados durante el proyecto.

## Principios

-La IA puede proponer, pero el equipo decide.
-Todo cambio debe ser comprendido y revisado.
-Las propuestas deben verificarse mediante las herramientas correspondientes.
-No se integrará código generado por IA sin revisión humana.

## Hito 1 - Desarrollo funcional

## Implementación de Lista de Inmuebles (Issue #50)

- **Tarea delegada:** Implementación de la vista HTML y la conexión con la base de datos para consultar y mostrar la lista de alojamientos publicados (modelo, repositorio, servicio, controlador y vista).
- **Herramienta utilizada:** Asistente de IA (Gemini).
- **Qué se revisó y adaptó:** Se integró la nueva ruta (`/lista`) en el `HomeController` manteniendo intacta la ruta raíz anterior. Se adaptó el modelo `Property` para asegurar la inclusión de los constructores requeridos por Hibernate (vacío y con parámetros) resolviendo errores de duplicidad. Se separó correctamente el `PropertyRepository` en su propia interfaz y se configuró la tabla en Thymeleaf para mostrar la descripción, ubicación, tipo y propietario.
- **Verificación:** Revisión exhaustiva del código generado, corrección de estructura de archivos y prueba manual de la compilación local.

## Implementación de Registro de Usuarios (Issue #29)
- **Tarea delegada:** Implementación del flujo de registro.
- **Herramienta utilizada:** Codex.
- **Qué se revisó y adaptó:** Se revisó que todos los datos necesarios de los usuarios se pida, que se encripte la contraseña, que no se pueda dejar datos vacios/espacios en las casillas y que todos los datos sean válidos.
- **Verificación:** Prueba de diferentes datos que se almacenen en la base de datos.

## Implementación de Inicio de Sesión (Issue #44)

- **Tarea delegada:** Implementación del flujo de inicio de sesión (Controlador, Servicio y vista).
- **Herramienta utilizada:** Asistente de IA (Deepseek).
- **Qué se revisó y adaptó:** Se adaptó el código al estilo del equipo (uso de `PasswordEncoder` inyectado, `IllegalArgumentException` y `RedirectAttributes`). Se solucionó un error 403 (CSRF) añadiendo `th:action` en el formulario.
- **Verificación:** Prueba manual en local y `.\mvnw.cmd clean verify` (BUILD SUCCESS).

## Implementación de Registrar Inmuebles (Issue #52)

- **Tarea delegada:** Implementación del flujo para publicar inmuebles como propietario (modelo, servicio, controlador y vista).
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se adaptaron el modelo `Property`, la asociación con el propietario, la comprobación de su rol y el formulario de publicación integrado con el listado.
- **Verificación:** Revisión del código y prueba manual local del formulario y la publicación.

## Implementación de Función Pago (Issue #24)

- **Tarea delegada:** Implementación del flujo de pago de las solicitudes de alquiler (aprobación del propietario y confirmación o fallo del pago)
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se incorporaron los estados de pago y reserva, el plazo de tres días para pagar y la caducidad automática de solicitudes vencidas. Se añadió una pasarela simulada unificada para tarjeta y PayPal, con resultados aprobados y fallidos.
- **Verificación:** Revisión del código generado y prueba manual en local.

## Implementación de Función de Reserva Inmediata (Issue #23)

- **Tarea delegada:** Implementación del flujo de reserva inmediata para propiedades en las que el propietario habilite esta opción.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se añadió la opción de reserva inmediata al modelo `Property` y al formulario de publicación. Se incorporaron validaciones para que solo un inquilino pueda reservar propiedades habilitadas, con fechas disponibles y dentro de la capacidad permitida. La reserva se guarda como pendiente de pago y se muestra en «Mis reservas», manteniendo el flujo existente de solicitudes con aprobación del propietario. No se modificó el procesamiento del pago.
- **Verificación:** Revisión del código, las rutas y las validaciones. Queda pendiente la prueba manual local del flujo completo.

## Implementación de Búsqueda de alojamiento (Issue #37)

- **Tarea delegada:** Implementación de la búsqueda de alojamiento por destino y tipo en `GET /`: normalización de `destino` en `PropertyService`, consulta JPQL con filtros opcionales en `PropertyRepository` y formulario en `home.html`.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:** Se revisó que la JPQL mantuviera el filtro case-insensitive sobre `city`, `country` y `title`, que combinara correctamente con `type` y que devolviera todos los inmuebles cuando ambos son `null`. Se normalizó `destino` en `PropertyService` antes de llamar al repositorio. Se adaptó `home.html` para conservar los valores buscados y mostrar el enlace a publicar cuando el usuario es propietario. Se acotó el alcance: los filtros avanzados quedaron para #38 y las fechas/huéspedes para el panel de reserva.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); prueba manual de búsqueda por destino, por tipo, combinación de ambos y búsqueda sin sesión.

## Implementación de Lista de deseos (Issue #40)

- **Tarea delegada:** Implementación de la entidad `Wishlist`, repositorio, servicio, controlador y vista `lista-deseos.html`, más el enlace «Lista de deseos» en la cabecera para usuarios logueados.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:** Se revisó que la relación 1-a-1 con `User` (`user_id` único) y `@ManyToMany` con `Property` en tabla intermedia `wishlist_properties` encajara con el diagrama (`usuario 1 — 1 listaDeseos`). Se eligió creación perezosa de la lista para no modificar `UserService` ni `DemoDataLoader`. Se mantuvo el estilo del equipo (`IllegalArgumentException`, comprobación manual de sesión con `usuarioLogueado`, `RedirectAttributes`). Se acotó el alcance: añadir/quitar inmuebles quedó para #49.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); Hibernate crea `wishlists` y `wishlist_properties` con `unique(user_id)`; prueba manual sin sesión (redirige a `/login`), con sesión (lista vacía con mensaje controlado) y comprobación en H2 console.

## Implementación de Añadir/quitar a la lista de deseos (Issue #49)

- **Tarea delegada:** Implementación de `addProperty`/`removeProperty` en `Wishlist`, `WishlistService` con `PropertyRepository`, endpoints `POST /lista-deseos/{id}/agregar` y `POST /lista-deseos/{id}/quitar` con parámetro `origen`, `idsEnListaDeseos` en `HomeController` y botones contextuales en `home.html`, `lista.html` y `lista-deseos.html`. Añadido `equals`/`hashCode` basados en `id` en `Property`.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:** Se revisó que `Property.equals`/`hashCode` fuera correcto con Hibernate (`id != null`, `hashCode` por clase). Se decidió reutilizar el patrón de `origen` de `RentalRequestController` para las redirecciones. Se comprobó que `HomeController` no rompía la búsqueda de #37 y que la autorización seguía siendo manual en el controlador (`usuarioLogueado`), coherente con `SecurityConfig`. Se delimitaron los botones a usuarios logueados (`hayUsuarioLogueado` del `NotificationModelAdvice`).
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); prueba manual con perfil `dev`: añadir/quitar desde `/`, `/lista` y `/lista-deseos`; comprobación de `WISHLIST_PROPERTIES` en H2 console; sin sesión no aparecen botones.

## Implementación de Lista de deseos solo para inquilinos (Issue #92)

- **Tarea delegada:** Restringir la lista de deseos al rol `INQUILINO` en el servicio, los controladores y las vistas, manteniendo el flujo existente para inquilinos.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:** Se añadió `requireInquilino` en `WishlistService` (`getOrCreateForUser`, `addProperty`, `removeProperty`) y un corte por rol en `WishlistController` (los tres métodos redirigen a `/` si el rol no es `INQUILINO`). En `HomeController`, `getWishedIdsFromSession` devuelve `Set.of()` para no inquilinos, sin tocar los filtros de #38 ya presentes. En las vistas, el enlace «Lista de deseos» en `cabecera.html` y los dos formularios de wishlist en `home.html` y `lista.html` pasan de `hayUsuarioLogueado` a `esInquilino` (ya expuesto por `NotificationModelAdvice`). No se modifican `Wishlist`, `WishlistRepository`, `Property` ni `User`.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS). Prueba manual con perfil `dev`: propietario no ve enlace ni botones, `/lista-deseos`, `POST /agregar` y `POST /quitar` redirigen a `/`; inquilino mantiene el flujo de añadir/quitar desde `/`, `/lista` y `/lista-deseos`.

## Implementación de Filtros avanzados de búsqueda (Issue #38)

- **Tarea delegada:** Añadir al modelo `Property` el campo `politicaCancelacion` (enum `NO_REEMBOLSABLE`, `REEMBOLSABLE`, `REEMBOLSABLE_90_PER`) y extender la búsqueda con filtros opcionales por reserva inmediata (`bookingMode`), comodidades (`complements`) y política de cancelación.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:** Se revisó la consulta JPQL resultante (`PropertyRepository.buscarAlojamiento`) para garantizar que los filtros opcionales son combinables y que la intersección de comodidades se calcula con una subconsulta con `COUNT`, manteniendo el comportamiento cuando no se selecciona ninguna comodidad (`complementCount = 0`). Se revisó el mapeo de `BookingMode` en `PropertyService` (`DIRECT` → `{DIRECT, BOTH}`; `REQUEST` → `{REQUEST, BOTH}`; `null` → todos). Se añadió el panel de filtros a `home.html` sin romper el formulario de búsqueda existente y se conservaron los valores buscados en el formulario tras la búsqueda. Se pulió después la presentación de los filtros (rama `caracteristica/38-filtros-avanzados`) sin cambios de lógica.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); Hibernate crea `properties.politica_cancelacion` y `properties.booking_mode`; prueba manual de búsqueda con cada filtro y combinaciones; `publicar.html` incluye el selector de política de cancelación y `PropertyController.publicar` lo lee y persiste.

## Implementación de Viviendas completas y habitaciones individuales (Issue #33)

- **Tarea delegada:** Modelar habitaciones ofertables por separado, con nombre, capacidad y precio por noche, y asociar las solicitudes a la vivienda completa o a una habitación concreta.
- **Herramienta utilizada:** Asistente de IA (equipo, PR #78).
- **Qué se revisó y adaptó:** Se validó que no se ofertaran más habitaciones que las declaradas como `bedrooms`, que los nombres no se repitieran dentro del inmueble y que la suma de capacidades no superara la capacidad total. Se integró `PropertyRoom` en el formulario de publicación, la vista y el calendario de disponibilidad (`/api/propiedades/{id}/fechas-ocupadas?roomId=…`). Se comprobó que los conflictos de fechas distinguen entre vivienda completa y habitación.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); pruebas manuales de publicación con habitaciones y reserva por habitación.

## Implementación de Ofertar reservas directas o por solicitudes de reserva (Issue #35)

- **Tarea delegada:** Añadir `BookingMode` (`DIRECT`, `REQUEST`, `BOTH`) al modelo `Property` y adaptar la publicación, la búsqueda y el flujo de reserva.
- **Herramienta utilizada:** Asistente de IA (equipo, PR de #35).
- **Qué se revisó y adaptó:** Se sustituyó el booleano de reserva inmediata por un enum con tres modos, manteniendo compatibilidad con el constructor antiguo (`true` → `BOTH`, `false` → `REQUEST`). Se reflejó el modo en los botones de `home.html` y `lista.html` y en el filtro `bookingMode` de la búsqueda. Se documentó que la reserva directa sigue pasando por `PENDIENTE_PAGO` antes de confirmar.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); pruebas manuales de publicación con cada modo y reserva directa frente a solicitud.

## Pulido de detalles y corrección de bugs (Issue #85 / PR #98)

- **Tarea delegada:** Corregir un conjunto de bugs detectados en reservas, notificaciones, botones y presentación, y fusionar la rama con `desarrollo` resolviendo conflictos.
- **Herramienta utilizada:** Asistente de IA (DeepSeek) durante la resolución de conflictos y revisión.
- **Qué se revisó y adaptó:** Resolución de conflictos en `PropertyRepository` (se conservó la versión de `desarrollo` con los filtros de #38), `PaymentService` (notificación al propietario tras pago correcto), `RentalRequestService` (cancelación de `SOLICITADA` además de `PENDIENTE_PAGO` y `CONFIRMADA`), `styles.css` (reglas de UI combinadas con filtros y wishlist, eliminación de duplicados), `lista.html` (tarjetas + formularios de wishlist con `esInquilino`), `mis-reservas.html` (botón de cancelar incluye `CONFIRMADA`, limpieza de `APROBADA` deprecated). Se rechazaron cambios de la PR que contradecían #38 o dejaban HTML roto.
- **Verificación:** `.\mvnw.cmd clean verify` (BUILD SUCCESS); revisión manual de la PR y del tablero.

## Detalle de notificaciones (Issue #108)

- **Tarea** Diagnosticar por qué se pierde el enlace al iniciar sesión y guardar el estado de lectura al abrir el detalle.
- **Herramienta** Codex.
- **Revisión** El usuario aprobó la propuesta antes de editar. Se comprobó que el controlador ya resolvía la sesión y que `verifyLogin` ya devolvía al inicio cuando no había una notificación pendiente. Se ajustó la regla de acceso para que el controlador pueda guardar el identificador y se limitó la lectura al destinatario.
- **Verificación** Dos pruebas reprodujeron los defectos antes del cambio. Después, `.\mvnw.cmd clean verify` terminó con 17 pruebas correctas. [Plan de pruebas](docs/testing/TESTS_PLAN.md#9-ejecución-reproducible-del-conjunto-de-pruebas).
- **Evidencia en navegador** Con cuentas ficticias y un servidor SMTP local, Edge abrió el enlace del correo, completó la verificación y mostró el detalle como **Leída**. La captura y los informes de esa ejecución se pueden consultar en [el commit de la #108](https://github.com/Gabigez06/Nester/tree/882efb024cf8e98b8a2d2cbfa942984532b0a358/src/test/evidencias).

## Implementación del Panel «Mis propiedades» del propietario (Issue #109)

- **Tarea delegada:** Implementación de un panel donde cada propietario pueda consultar sus inmuebles publicados.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se añadió la consulta de inmuebles por propietario, la validación del rol, la ruta protegida `/propietario/propiedades` y una vista con el estilo de las tarjetas de inmuebles. Se actualizó el enlace «Mis propiedades» del inicio. `/lista` se mantiene como catálogo público.
- **Verificación:** `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS` y 14 pruebas aprobadas. Queda pendiente comprobar manualmente el acceso de propietario e inquilino.

## Hito 3 - Refactorización del dominio y los servicios (Issue #116)

- **Tarea delegada:** Mejorar la encapsulación de las colecciones del dominio, corregir la comparación de habitaciones, normalizar los textos de los inmuebles publicados y reducir la duplicación en la creación de solicitudes y reservas.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se hicieron de solo lectura las colecciones expuestas por `Property` y `Wishlist`. El controlador de favoritos obtiene las propiedades mediante un método transaccional del servicio. `PropertyRoom` compara las habitaciones por identificador y `PropertyService.publish` recorta los espacios exteriores de los campos de texto. Se extrajo a `RentalRequestService` la lógica compartida de validación, cálculo del precio y creación de solicitudes, conservando las diferencias entre solicitudes y reservas inmediatas.
- **Verificación:** Se añadieron pruebas para la eliminación de habitaciones y la normalización de textos. `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`.

## Contacto con soporte (Issue #104)

Codex preparó el enlace del pie de página, actualizó el formulario y sus validaciones y documentó el flujo de soporte en el README.

## Calendario y panel de reserva (Issue #110)

- **Tarea delegada:** Corrección del calendario y del panel de reserva en las páginas de inicio y catálogo.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se limitó el renderizado del panel a usuarios con perfil de inquilino. En `calendario-alquiler.js` se protegió el listener del botón, se añadieron valores por defecto para precio y capacidad, se validaron los datos de la habitación seleccionada y se pasó el cálculo de noches a fechas UTC. En `payment-method-fields.js` se actualizaron todos los inputs de cada grupo.
- **Verificación:** `git diff --check` terminó correctamente. No se pudo completar `.\mvnw.cmd clean verify`: el wrapper falló al invocar PowerShell y Maven instalado no pudo descargar dependencias porque el entorno denegó el acceso a Maven Central. Queda pendiente la comprobación manual en navegador.

## Ampliación de información e imágenes de las propiedades (Issue #103)

- **Tarea delegada:** Añadir complementos a los inmuebles y permitir que los propietarios suban imágenes al publicarlos.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se añadieron calefacción, cocina, televisión, parking, piscina, jacuzzi, ascensor y balcón al enum de complementos, con etiquetas legibles en el formulario y las vistas. Se incorporó la subida de hasta cinco imágenes JPG, PNG o WebP por propiedad, el almacenamiento local de los archivos y la persistencia ordenada de sus rutas. Las imágenes se muestran en las vistas de inicio, catálogo, lista de deseos y panel del propietario.
- **Verificación:** Pasaron `PropertyImageStorageServiceTest` y `PropertyImagePersistenceTest`. `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`. Se probó manualmente la publicación y visualización local de inmuebles con imágenes.

## Borrado de notificaciones (Issue #105)

- **Tarea:** Añadir el borrado individual de notificaciones con confirmación.
- **Herramienta:** Codex.
- **Revisión:** Se añadió un botón de papelera con etiqueta accesible y confirmación. El servicio busca la notificación por identificador y destinatario para impedir que una cuenta borre notificaciones de otra. Se documentó la ruta de borrado y se añadieron sus estilos.
- **Verificación:** `git diff --check` terminó correctamente. No se añadieron ni ejecutaron pruebas, de acuerdo con la decisión de verificación del Hito 2.

## Concurrencia y solicitudes por habitación (Issue #112)

- **Tarea:** Evitar que aprobaciones concurrentes acepten solicitudes incompatibles, distinguir solicitudes duplicadas por habitación, retirar métodos de repositorio sin uso y marcar consultas de lectura como `readOnly`.
- **Herramienta utilizada:** Codex.
- **Qué se revisó y adaptó:** Se añadió un bloqueo pesimista sobre el inmueble antes de comprobar conflictos al aprobar. El control de duplicados ahora incluye el identificador de habitación. Se retiraron métodos de `RentalRequestRepository` sin llamadas y se añadieron transacciones de solo lectura a las consultas indicadas. Se incorporaron pruebas de integración con H2 para aprobaciones concurrentes y solicitudes en habitaciones distintas.
- **Verificación:** `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`: 30 pruebas, 0 fallos, 0 errores y 0 omitidas. Las pruebas nuevas de habitaciones distintas y aprobaciones concurrentes pasaron con H2.

## Validación de entradas y documentación de seguridad

- **Tarea:** Evitar errores al recibir valores nulos o vacíos en soporte, recuperación de contraseñas y actualización de credenciales; reflejar en la documentación la configuración de seguridad y el ciclo de vida de la clave HMAC.
- **Herramienta utilizada:** Codex.
- **Qué se revisó y adaptó:** Se añadieron validaciones antes de recortar cadenas, se protege la actualización del hash de contraseña, se incorporaron comprobaciones con MockMvc y de dominio, y se actualizaron README.md y docs/technical/README.md. La referencia de soporte se genera internamente y no es una entrada de sendRequest.
- **Verificación:** `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`: 30 pruebas, 0 fallos, 0 errores y 0 omitidas. `AccountFlowTest` ejecutó 14 pruebas y `UserTest` cubrió hash nulo, vacío y en blanco.

## Ampliación de imágenes de propiedades (Issue #141)

- **Tarea delegada:** Permitir ampliar las imágenes de las propiedades para consultarlas completas.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se incorporó un visor compartido para las imágenes de portada y galería en el inicio, el catálogo, la lista de deseos y el panel del propietario. El visor conserva las proporciones de cada imagen y permite cerrarlo con el botón, con `Esc` o haciendo clic fuera.
- **Verificación:** `git diff --check` terminó correctamente. Queda pendiente la prueba manual en el navegador; no se ha ejecutado `clean verify`.

## Búsqueda avanzada del catálogo (Issue #111)

- **Tarea delegada:** Ampliar la búsqueda de alojamientos con fechas de entrada/salida, rango de precio y número de huéspedes, excluyendo inmuebles con solicitudes activas solapadas.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:**
  - Se ampliaron `HomeController.home`, `PropertyService.buscarAlojamiento` y `PropertyRepository.buscarAlojamiento` con los parámetros opcionales `checkIn`, `checkOut`, `minPrice`, `maxPrice` y `guests`.
  - Se añadieron validaciones de rango de fechas (`checkOut > checkIn` cuando llegan ambas; si falta una se ignora el filtro), precios no negativos (`minPrice <= maxPrice`) y `guests >= 1`.
  - Se incorporó un `NOT EXISTS` en la consulta JPQL contra `RentalRequest` para excluir inmuebles con solicitudes en estados bloqueantes que se solapen con las fechas.
  - Se mantuvieron el escape de comodines `LIKE`, el filtrado por `bookingMode` y el filtro por complementos.
  - En `home.html` se colocaron fechas y huéspedes en la barra principal de búsqueda y el rango de precios dentro de «Filtros avanzados», conservando los valores tras buscar y abriendo los filtros avanzados automáticamente cuando hay alguno activo.
  - Se ajustó `styles.css` para el rango de fechas, huéspedes, ancho del buscador y punto de ruptura responsive a 960 px.
  - Se añadieron 6 pruebas en `PropertyServiceTest`.
- **Verificación:** `.\mvnw.cmd clean verify` → `BUILD SUCCESS` y prueba manual con perfil `dev` de búsqueda combinada, conservación de filtros y error ante fechas inválidas.

## Cobro al solicitar una reserva y reembolso al rechazarla (Issue #131)

- **Tarea delegada:** Invertir el flujo de pago para cobrar al enviar la solicitud y reembolsar si el propietario rechaza la reserva.
- **Herramienta utilizada:** Asistente de IA (DeepSeek).
- **Qué se revisó y adaptó:**
  - Se añadió `requiresApproval` en `RentalRequest` para distinguir solicitudes con aprobación (`REQUEST` o `BOTH` por solicitud) de reservas directas (`DIRECT` o `BOTH` por reserva inmediata).
  - Las solicitudes nacen en `PENDIENTE_PAGO`; tras un pago correcto, las que requieren aprobación pasan a `SOLICITADA` y avisan al propietario; las directas pasan a `CONFIRMADA`.
  - El pago fallido mantiene la solicitud en `PENDIENTE_PAGO` y permite reintentar en `/pagos/{requestId}` sin duplicar la solicitud.
  - Aprobar una `SOLICITADA` pagada confirma (`CONFIRMADA`) sin segundo cobro; rechazarla pasa a `RECHAZADA`, reembolsa una única vez (`REEMBOLSADO`) y notifica al inquilino.
  - Se actualizaron `PaymentService`, `RentalRequestService`, `UserNotificationService`, `PaymentController`, `pago.html`, `RentalRequestRepository` y las pruebas de integración de pagos y concurrencia.
- **Verificación:** `.\mvnw.cmd clean verify` → `BUILD SUCCESS` (46 pruebas en la ejecución inicial de la rama, ampliadas a 48 con los cambios posteriores del equipo; 0 fallos, 0 errores).

## Edición de inmuebles del propietario

- **Tarea delegada:** Revisar y actualizar el flujo para que un propietario pueda editar sus inmuebles publicados.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se conectaron el formulario de publicación y el controlador para cargar los datos actuales, modificar los detalles y habitaciones, y añadir o eliminar imágenes. Se mantuvieron las comprobaciones de acceso y se ajustó el servicio para validar los cambios sin aplicar restricciones de publicación nueva a inmuebles ya existentes.
- **Verificación:** No se ha ejecutado una verificación durante esta revisión.

## Corrección de la reserva directa (Issue #140)

- **Tarea delegada:** Corregir el estilo y el envío de la reserva directa, controlar las solicitudes sin fechas y conservar las restricciones de acceso.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se limitaron al contenido principal los estilos de formularios de pago, se corrigió la opacidad del botón de reserva directa y se hicieron opcionales las fechas en el controlador para aplicar la validación del servicio. Se retiró un bloque duplicado del servicio y se añadieron pruebas de integración para fechas ausentes, reserva permitida y acceso de propietario.
- **Verificación:** `.\mvnw.cmd "-Dtest=PaymentServiceIntegrationTest" test` terminó con `BUILD SUCCESS`. Queda pendiente la comprobación visual manual en el navegador.

## Flujo de solicitudes y rediseño del pago (Issue #149)

- **Tarea:** Enviar las solicitudes de alquiler al propietario antes del pago y remodelar la página de pago.
- **Herramienta utilizada:** Codex.
- **Qué se revisó y adaptó:** Las solicitudes que requieren aprobación se guardan y notifican al propietario. Al aprobarlas, se inicia el plazo de pago y se notifica al inquilino; el pago completado confirma la reserva. Se impide aprobar cuando ya venció el límite de pago. También se remodeló el formulario, se retiraron los avisos sobre la simulación y se añadió el formato de tarjeta en grupos de cuatro dígitos.
- **Verificación:** `git diff --check` terminó correctamente. No se añadieron ni ejecutaron pruebas, de acuerdo con la decisión de verificación vigente.

## Reserva desde la lista de deseos (Issue #146)

- **Tarea delegada:** Permitir que los inquilinos consulten y utilicen las opciones de alquiler desde su lista de deseos.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** Se incorporó en `lista-deseos.html` el botón de alquiler y el panel compartido de selección de habitación, fechas y huéspedes. Se conservó la opción de quitar propiedades y se actualizó el controlador para mantener el origen de la lista de deseos al volver de solicitudes o errores. Las reservas directas válidas siguen al pago. Se añadió una prueba de integración para comprobar que la lista muestra las opciones de reserva.
- **Verificación:** `git diff --check` terminó correctamente. Queda pendiente ejecutar `PaymentServiceIntegrationTest` tras añadir la prueba y hacer la comprobación manual en el navegador.

## Mejora de reservas (Issue #154)

- **Tarea:** Alinear el calendario con la antelación mínima de reserva, permitir borrar inmuebles sin solicitudes no canceladas y retirar del buscador una política de cancelación que ya no se ofrece.
- **Herramienta utilizada:** Asistente de IA (Codex).
- **Qué se revisó y adaptó:** El calendario compartido de la portada y la lista de deseos desactiva fechas anteriores a pasado mañana, conforme a la validación de `RentalRequestService`. El propietario puede borrar su inmueble si no tiene solicitudes o todas están canceladas; se eliminan las solicitudes canceladas y sus pagos y notificaciones, las imágenes guardadas y las referencias de listas de deseos. Las solicitudes en otros estados bloquean el borrado. El filtro muestra las políticas de 0 %, 50 % y 100 %; se conserva el 90 % para datos existentes y cálculos de reembolso, pero ya no se ofrece como opción.
- **Verificación:** `git diff --check` terminó correctamente. No se añadieron ni ejecutaron pruebas, de acuerdo con la decisión de verificación vigente.
