# TEST_PLAN — Plan de Pruebas del Proyecto

> **Ingeniería del Software II · Laboratorio 2026-2027**  
> Este documento recoge la estrategia global de pruebas del proyecto y se actualiza progresivamente durante las sesiones S6–S8 y el resto del desarrollo.
>
> **Es un único documento para todo el proyecto.** No debe duplicarse por cada issue, historia de usuario o prueba. Los casos y pruebas relevantes se registran de forma resumida en las tablas y solo se documentan con mayor detalle cuando exista una decisión, carencia, defecto o evidencia especialmente significativa.
>
> El objetivo no es maximizar el número de tests ni alcanzar un porcentaje aislado de cobertura, sino comprobar comportamientos relevantes mediante pruebas comprensibles, reproducibles y capaces de detectar defectos.

---

## 1. Identificación

- **Equipo / empresa:** Nester  
- **Repositorio:** https://github.com/Gabigez06/Nester  
- **Versión del documento:** 0.1  
- **Responsable de mantener el plan:**  
- **Sprint / iteración actual:** Hito 3 — mantenimiento de calidad (S9)  
- **Última actualización:** 22/12/2026  

---

## 2. Estrategia general de pruebas

### Objetivo

> Indicar brevemente qué pretende conseguir el equipo con las pruebas automatizadas y qué comportamientos considera prioritario proteger.

### Prioridades actuales

- Flujos funcionales críticos.
- Reglas de negocio relevantes.
- Validaciones y errores controlados.
- Persistencia y consultas significativas.
- Comportamientos propensos a fallo.
- Funcionalidades modificadas o susceptibles de regresión.

### Tipos de prueba utilizados

| Tipo | Cuándo se utiliza | Ejemplos en el proyecto |
|---|---|---|
| Unitaria | Para comprobar una clase, método o regla de negocio de forma aislada | `PropertyServiceTest.shouldRejectNullProperty` |
| Integración | Para comprobar la colaboración entre varios componentes o con persistencia | `PaymentServiceIntegrationTest` |
| Web / controlador | Para comprobar rutas, formularios o respuestas cuando aporte valor | `AccountFlowTest` |
| Navegador | Para comprobar páginas renderizadas con un navegador real | `SeleniumPageSmokeTest.loginPageRendersItsMainControlsAndNavigation` |

> El equipo no tiene que utilizar todos los tipos de prueba en todas las funcionalidades. Debe seleccionar el nivel de prueba adecuado al comportamiento que quiere proteger.

---

## 3. Funcionalidades y comportamientos prioritarios

> Registrar aquí los principales flujos o comportamientos que el equipo considera relevantes para probar. No es necesario incluir todas las issues del proyecto.

| ID | Funcionalidad / comportamiento | Issue o requisito relacionado | Motivo de prioridad | Estado de pruebas |
|---|---|---|---|---|
| FP-01 | Registro, inicio de sesión y recuperación de cuentas | #29, #44, #108 | Flujo crítico de acceso y seguridad | Cubierto |
| FP-02 | Publicación de inmuebles e imágenes | #52, #103 | Funcionalidad principal del propietario | Cubierto |
| FP-03 | Búsqueda avanzada del catálogo (fechas, precio, huéspedes) | #111 | Funcionalidad principal de búsqueda y disponibilidad | Cubierto |
| FP-04 | Cobro al solicitar, aprobación/rechazo y reembolsos | #131, #132 | Flujo crítico de reservas y pagos | Cubierto |
| FP-05 | Aprobaciones concurrentes y solicitudes por habitación | #112 | Integridad de disponibilidad | Cubierto |

---

## 4. Catálogo de casos de prueba

> Los casos se diseñan primero en lenguaje natural. Después, cuando proceda, se automatizan con JUnit.

| ID | Funcionalidad | Criterio protegido | Tipo de caso | Entrada / situación | Resultado esperado | Prioridad |
|---|---|---|---|---|---|---|
| CP-01 | Arranque de la aplicación | El contexto Spring se carga | Válido | Ejecutar `NesterApplicationTests.contextLoads` | El contexto se inicia sin error | Alta |
| CP-02 | Publicación de inmuebles | Rechazar campos en blanco y números no positivos | Inválido | Llamar a `publish` con campos vacíos o valores ≤ 0 | Lanza `IllegalArgumentException` y no guarda | Alta |
| CP-03 | Búsqueda del catálogo | Escapar comodines `%`, `_` y `!` en destino | Límite | Buscar con `"  10%_!  "` | El repositorio recibe `"10!%!_!!"` | Alta |
| CP-04 | Publicar inmueble | Rechazar un inmueble nulo | Inválido | Llamar a `publish(null)` | Lanza `IllegalArgumentException` y no se guarda en el repositorio | Alta |
| CP-05 | Detalle de notificaciones (#108) | Abrir el detalle con sesión | Regresión | El destinatario abre el enlace de una notificación sin leer | Muestra el mensaje, guarda el estado de lectura y actualiza el contador | Alta |
| CP-06 | Detalle de notificaciones (#108) | Volver al detalle tras iniciar sesión | Regresión | El destinatario abre el enlace sin sesión, introduce sus credenciales y verifica el código | Redirige a la notificación pendiente, consume el identificador y muestra el detalle como leído | Alta |
| CP-07 | Detalle de notificaciones (#108) | Restringir el detalle al destinatario | Inválido | Otra cuenta autenticada abre el enlace | Devuelve 404 y la notificación sigue sin leer | Alta |
| CP-08 | Formularios de acceso | Las páginas de login, registro y recuperación renderizan sus controles principales | Regresión | Abrir las tres rutas en Chrome headless | Se muestran encabezados, campos y enlaces esperados | Alta |
| CP-09 | Reserva directa (#140, #146) | Las fechas ausentes generan un error controlado y vuelven al origen | Inválido | Enviar `POST /alquileres/reservar` desde deseos sin entrada ni salida | Redirige a `/lista-deseos` y muestra el error; no devuelve 400 | Alta |
| CP-10 | Reserva directa (#140, #146) | Un inquilino puede reservar desde deseos con fechas válidas | Válido | Enviar la reserva de una propiedad `DIRECT` con fechas libres y `origen=deseos` | Redirige a la página de pago | Alta |
| CP-09 | Búsqueda avanzada (#111) | Rechazar rango de fechas inválido (`checkOut <= checkIn`) | Inválido | `buscarAlojamiento` con fechas invertidas o iguales | Lanza `IllegalArgumentException` sin consultar el repositorio | Alta |
| CP-10 | Búsqueda avanzada (#111) | Ignorar filtro de fechas si solo llega una fecha | Límite | `buscarAlojamiento` con una sola fecha | El repositorio recibe fechas nulas | Media |
| CP-11 | Búsqueda avanzada (#111) | Pasar precios, huéspedes y fechas al repositorio | Válido | `buscarAlojamiento` con todos los filtros | El repositorio recibe los valores | Alta |
| CP-12 | Búsqueda avanzada (#111) | Rechazar precios negativos o rango invertido | Inválido | `minPrice < 0`, `maxPrice < 0` o `minPrice > maxPrice` | Lanza `IllegalArgumentException` | Media |
| CP-13 | Búsqueda avanzada (#111) | Rechazar huéspedes no positivos | Inválido | `guests = 0` o negativo | Lanza `IllegalArgumentException` | Media |
| CP-14 | Pago al solicitar reserva (#131) | Pago correcto deja `SOLICITADA` y avisa al propietario | Válido | `approvedPaymentLeavesRequestPendingDecisionAndNotifiesOwner` | Implementada | Alta |
| CP-15 | Pago fallido y reintento (#131) | No duplica solicitud y permite reintento | Válido / Error | `failedPaymentCanBeRetriedWithoutDuplicatingRequest` | Implementada | Alta |
| CP-16 | Aprobación tras pago (#131) | Confirma sin segundo cobro y notifica al inquilino | Válido | `approvePaidRequestConfirmsWithoutSecondPaymentAndNotifiesTenant` | Implementada | Alta |
| CP-17 | Rechazo tras pago (#131) | Reembolsa una vez y notifica al inquilino | Válido / Límite | `rejectPaidRequestRefundsOnceAndNotifiesTenant` | Implementada | Alta |
| CP-18 | Reserva directa (#131) | Confirma directamente tras pago correcto | Válido | `directReservationApprovedPaymentConfirmsAndNotifiesEachRecipientOnce` | Implementada | Alta |
| CP-19 | Concurrencia de aprobación (#112/#131) | No se aprueban dos solicitudes solapadas | Límite | `concurrentApprovalsCannotBothApproveOverlappingRequests` | Implementada | Alta |
| CP-20 | Solicitudes por habitación (#112) | Permitir solicitudes en habitaciones distintas del mismo inmueble | Válido | `tenantCanRequestDifferentRoomsForTheSameDates` | Implementada | Media |
| CP-21 | Reserva directa (#140) | Las fechas ausentes generan un error controlado | Inválido | Enviar `POST /alquileres/reservar` sin entrada ni salida | Redirige al inicio y muestra el error; no devuelve 400 | Alta |
| CP-22 | Reserva directa (#140) | Un inquilino puede reservar con fechas válidas | Válido | Enviar la reserva de una propiedad `DIRECT` con fechas libres | Redirige a la página de pago | Alta |
| CP-23 | Reserva directa (#140) | El propietario no puede reservar | Inválido | El propietario envía `POST /alquileres/reservar` | Devuelve 403 | Alta |
| CP-24 | Lista de deseos (#146) | Una propiedad guardada muestra las opciones de reserva | Regresión | Abrir la lista de deseos con una propiedad `BOTH` guardada | Se muestran el botón de opciones, el formulario y el calendario | Alta |
| CP-25 | Publicación por tipo (#144) | Seleccionar el precio y los campos aplicables | Regresión | Cambiar entre Habitación, Casa y Piso después de rellenar los campos | Se oculta el precio general para Habitación y se excluyen del envío las habitaciones para Casa o Piso | Alta |
| CP-26 | Publicación por tipo (#144) | Validar oferta y código postal | Límite | Con tres dormitorios, enviar una, tres, cero o cuatro habitaciones. Probar campos incompletos y un código postal con letras | Se aceptan una y tres habitaciones, se rechazan cero, cuatro y los datos incompletos, y el código postal conserva ceros iniciales | Alta |
| CP-27 | Búsqueda y reserva por habitación (#144) | Aplicar disponibilidad, capacidad y tarifa de la habitación elegida | Regresión | Buscar un inmueble con una habitación ocupada y otra compatible. Reservar por habitación y por vivienda completa | El inmueble elegible aparece en una ficha. Reservar por habitación requiere seleccionarla y usa su tarifa; la vivienda completa usa el precio general | Alta |

La comprobación local de la #144 ejercitó estos tres casos en Chrome sin interfaz y con Spring MVC y H2, incluida la edición de una habitación con reservas asociadas. `mvn -B clean verify` compiló y ejecutó 60 pruebas. Surefire registró 4 fallos y 2 errores en pagos y concurrencia. Los mismos seis resultados se reprodujeron al ejecutar esas dos clases de prueba sobre el commit base `7ba0c5e`, antes de aplicar la #144.

### Convención

- **Válido:** comprueba comportamiento esperado con datos correctos.
- **Inválido:** comprueba que una entrada o situación incorrecta se trata de forma controlada.
- **Límite:** comprueba valores frontera o casos especialmente sensibles.
- **Regresión:** protege un comportamiento ante cambios futuros.

### Casos de edición de propiedades (issue #137)

| ID | Funcionalidad | Criterio protegido | Tipo de caso | Entrada / situación | Resultado esperado | Prioridad |
|---|---|---|---|---|---|---|
| CP-09 | Edición de propiedad | Actualizar datos y gestionar imágenes individuales | Válido | Editar una propiedad propia, retirar una imagen y añadir otra | Se guardan los cambios y se conservan las imágenes no seleccionadas | Alta |
| CP-10 | Edición de propiedad | No retirar imágenes de otra propiedad | Inválido | Enviar una ruta que no pertenece a la propiedad | Se rechaza la actualización | Alta |
| CP-11 | Edición de propiedad | Respetar el máximo de cinco imágenes | Límite | Añadir una imagen cuando ya hay cinco y no se retira ninguna | Se rechaza la actualización y se conservan las anteriores | Alta |
| CP-12 | Edición de propiedad | Restringir la edición al propietario | Inválido | Intentar modificar una propiedad de otro propietario | Se rechaza la actualización | Alta |
| CP-13 | Edición de propiedad | Rechazar una propiedad inexistente | Inválido | Intentar editar un identificador inexistente | Se rechaza la actualización | Alta |

### Casos web de reservas (issue #133)

| ID | Criterio protegido | Tipo de caso | Entrada / situación | Resultado esperado | Prioridad |
|---|---|---|---|---|---|
| CP-28 | Rechazar fechas ocupadas y permitir la entrada el día de salida | Límite | Solicitar fechas solapadas y después entrar el día en que sale otra reserva | El solape se rechaza; la reserva contigua llega al pago | Alta |
| CP-29 | Exigir una habitación libre del inmueble y aplicar su precio | Inválido / Válido | Reservar sin habitación, con una de otro inmueble, con una ocupada y con una libre | Solo se acepta la habitación libre del inmueble, con su tarifa | Alta |
| CP-30 | Validar fechas, capacidad, duplicados y modo de reserva | Inválido | Enviar estancias no válidas, demasiados huéspedes, una solicitud repetida o una reserva directa no permitida | Se muestra el error y no se guarda la solicitud | Alta |
| CP-31 | Cancelar solo los pagos caducados y liberar sus fechas | Límite | Ejecutar la caducidad antes y después del vencimiento | Solo se cancela el pago vencido, se avisa al inquilino y las fechas quedan libres | Alta |
| CP-32 | Aprobar una sola vez y solo por el propietario | Válido / Inválido | Aprobar una solicitud pagada desde otra cuenta, desde la propietaria y de nuevo | Solo la primera aprobación de la cuenta propietaria confirma la reserva | Alta |
| CP-33 | Reembolsar al rechazar una solicitud pagada | Válido | El propietario rechaza la solicitud | Queda `RECHAZADA` y el pago `REEMBOLSADO` por el importe total | Alta |
| CP-34 | Cancelar solo desde la cuenta que reservó | Inválido / Válido | Cancelar desde otra cuenta y desde la propia | Solo la cuenta que reservó puede cancelar | Alta |

---

## 5. Particiones de equivalencia y valores límite

> Utilizar esta sección únicamente en los comportamientos donde estas técnicas aporten valor. No es necesario rellenarla para cada prueba.

### Particiones de equivalencia

| Dato / condición | Partición válida | Partición inválida | Casos asociados |
|---|---|---|---|
| Fechas de búsqueda (`checkIn`, `checkOut`) | Ambas presentes y `checkOut > checkIn` | Ambas presentes y `checkOut <= checkIn` | CP-09, CP-11 |
| Precios (`minPrice`, `maxPrice`) | No negativos y `minPrice <= maxPrice` | Negativos o `minPrice > maxPrice` | CP-11, CP-12 |
| Huéspedes (`guests`) | Entero ≥ 1 | 0 o negativo | CP-13 |

### Valores límite

| Dato / condición | Valores límite relevantes | Comportamiento esperado | Casos asociados |
|---|---|---|---|
| Fechas | `checkIn == checkOut`, `checkOut = checkIn + 1`, solo una fecha | Rechazo si iguales o invertidas; ignorar si falta una | CP-09, CP-10 |
| Huéspedes | `guests = 0`, `guests = 1` | Rechazo en 0; aceptación en 1 | CP-13 |

---

## 6. Pruebas automatizadas implementadas

> Relacionar los casos diseñados con las pruebas JUnit existentes. Una prueba puede cubrir uno o varios casos relacionados si está justificado.

| ID caso | Clase / método JUnit | Tipo | Comportamiento protegido | Estado |
|---|---|---|---|---|
| CP-01 | `NesterApplicationTests.contextLoads` | Integración | Arranque del contexto Spring | Implementada |
| CP-03 | `PropertyServiceTest.shouldEscapeLikeWildcardsInDestination` | Unitaria | Escape de comodines `LIKE` | Implementada |
| CP-04 | `PropertyServiceTest.shouldRejectNullProperty` | Unitaria | Rechaza `null` y no interactúa con el repositorio | Implementada |
| CP-05 | `AccountFlowTest.authenticatedRecipientOpensNotificationAndMarksItAsRead` | Integración web | Detalle visible, contador actualizado y lectura guardada en H2 | Implementada |
| CP-06 | `AccountFlowTest.anonymousRecipientReturnsToNotificationAfterVerifyingLogin` | Integración web | Redirección a login, verificación del código, retorno al detalle y lectura guardada | Implementada |
| CP-07 | `AccountFlowTest.anotherAccountCannotOpenOrMarkNotificationAsRead` | Integración web | 404 y ausencia de cambios en una notificación ajena | Implementada |
| CP-08 | `SeleniumPageSmokeTest` | Selenium / navegador | Comprueba los formularios HTML renderizados en navegador real | Implementada |
| CP-09 | `PropertyServiceTest.buscarAlojamientoShouldRejectCheckOutNotAfterCheckIn` | Unitaria | Rechaza `checkOut <= checkIn` | Implementada |
| CP-10 | `PropertyServiceTest.buscarAlojamientoShouldIgnoreDateFilterWhenOnlyOneDatePresent` | Unitaria | Ignora filtro si falta una fecha | Implementada |
| CP-11 | `PropertyServiceTest.buscarAlojamientoShouldPassPriceGuestAndDateFilters` | Unitaria | Pasa precios, huéspedes y fechas al repositorio | Implementada |
| CP-12 | `PropertyServiceTest.buscarAlojamientoShouldRejectNegativePrices` y `buscarAlojamientoShouldRejectMinPriceGreaterThanMax` | Unitaria | Rechaza precios inválidos | Implementada |
| CP-13 | `PropertyServiceTest.buscarAlojamientoShouldRejectNonPositiveGuests` | Unitaria | Rechaza `guests <= 0` | Implementada |
| CP-14..CP-18 | `PaymentServiceIntegrationTest` | Integración | Flujo completo pago al solicitar, reintento, aprobación, rechazo/reembolso y reserva directa | Implementada |
| CP-19 | `RentalRequestConcurrencyIntegrationTest.concurrentApprovalsCannotBothApproveOverlappingRequests` | Integración / concurrencia | Evita doble aprobación solapada | Implementada |
| CP-20 | `RentalRequestConcurrencyIntegrationTest.tenantCanRequestDifferentRoomsForTheSameDates` | Integración | Solicitudes en habitaciones distintas del mismo inmueble | Implementada |
| CP-09 | `PaymentServiceIntegrationTest.directReservationWithoutDatesRedirectsWithValidationError` | Integración web | Controla el envío sin fechas y redirige con un error | Implementada |
| CP-10 | `PaymentServiceIntegrationTest.directReservationWithValidDatesRedirectsToPayment` | Integración web | Un inquilino con fechas válidas llega al pago | Implementada |
| CP-11 | `PaymentServiceIntegrationTest.ownerCannotUseDirectReservationEndpoint` | Integración web | Impide que un propietario use la ruta de reserva directa | Implementada |
| CP-12 | `PaymentServiceIntegrationTest.wishlistShowsBookingOptionsForSavedProperty` | Integración web | Comprueba que una propiedad guardada muestra las opciones de reserva y carga el calendario | Implementada |

### Criterios de diseño

Las pruebas implementadas deberían, cuando resulte aplicable:

- seguir una estructura comprensible **Arrange – Act – Assert**;
- tener nombres descriptivos;
- utilizar datos de prueba claros;
- contener aserciones significativas;
- comprobar un objetivo entendible;
- fallar cuando se rompe el comportamiento protegido;
- evitar dependencias innecesarias de detalles internos;
- ser repetibles desde Maven.

### Pruebas de servicio de edición de propiedades

| ID caso | Clase / método JUnit | Tipo | Comportamiento protegido | Estado |
|---|---|---|---|---|
| CP-09 | `PropertyServiceTest.shouldUpdatePropertyAndManageImagesIndividually` | Unitaria | Actualiza datos y habitaciones, retira y añade imágenes y conserva las restantes | Implementada |
| CP-10 | `PropertyServiceTest.shouldRejectRemovingAnImageThatDoesNotBelongToProperty` | Unitaria | Rechaza una ruta que no pertenece a la propiedad | Implementada |
| CP-11 | `PropertyServiceTest.shouldRejectImageChangesThatExceedMaximumCount` | Unitaria | Rechaza superar las cinco imágenes | Implementada |
| CP-12 | `PropertyServiceTest.shouldRejectUpdateWhenPropertyBelongsToAnotherOwner` | Unitaria | Impide modificar una propiedad de otro propietario | Implementada |
| CP-13 | `PropertyServiceTest.shouldRejectUpdateWhenPropertyDoesNotExist` | Unitaria | Rechaza editar una propiedad inexistente | Implementada |

Estas pruebas cubren reglas del servicio. No cubren todavía las rutas web, las redirecciones ni el renderizado del formulario de edición.

### Pruebas web de reservas (issue #133)

| ID caso | Clase / método JUnit | Tipo | Estado |
|---|---|---|---|
| CP-28 | `ReservationFlowIntegrationTest.occupiedDatesAreRejectedButTheCheckoutDayIsAvailable` | Integración web | Implementada |
| CP-29 | `ReservationFlowIntegrationTest.roomBookingRequiresAFreeRoomOfThatPropertyAndUsesItsPrice` | Integración web | Implementada |
| CP-30 | `ReservationFlowIntegrationTest.invalidStaysAndDisallowedDirectReservationsAreRejected` | Integración web | Implementada |
| CP-31 | `ReservationFlowIntegrationTest.onlyExpiredPaymentsAreCancelledAndTheirDatesReleased` | Integración web | Implementada |
| CP-32 | `ReservationFlowIntegrationTest.ownerApprovesAPaidRequestOnlyOnceAndOtherOwnersCannotManageIt` | Integración web | Implementada |
| CP-33 | `ReservationFlowIntegrationTest.rejectingAPaidRequestRefundsTheTenant` | Integración web | Implementada |
| CP-34 | `ReservationFlowIntegrationTest.onlyTheTenantCanCancelAReservation` | Integración web | Implementada |

---

## 7. Revisión de calidad de las pruebas

> Esta sección sirve para revisar el conjunto de pruebas, no para crear una ficha por cada test.

### Checklist general

- [x] Las pruebas están relacionadas con requisitos, criterios o comportamientos relevantes.
- [x] Existen casos válidos, inválidos y límite cuando corresponda.
- [x] Las aserciones comprueban resultados significativos.
- [x] Las pruebas pueden fallar ante defectos reales relacionados con el comportamiento protegido.
- [x] No existen pruebas vacías o que siempre pasen.
- [x] No se mezclan demasiados objetivos no relacionados en una misma prueba.
- [x] Se han detectado y corregido pruebas frágiles cuando ha sido necesario.
- [x] El equipo comprende qué protege cada prueba relevante.
- [x] Las pruebas pueden ejecutarse de forma reproducible con Maven.

### Pruebas frágiles, débiles o poco significativas detectadas

| Prueba | Problema detectado | Decisión | Estado |
|---|---|---|---|
|  |  | Modificar / Dividir / Eliminar / Mantener justificada | Pendiente / Resuelto |

---

## 8. Defecto deliberado — Evidencia S6

> Durante S6 el equipo debe introducir de forma controlada al menos un defecto para comprobar si una prueba es capaz de detectarlo.

- **Prueba seleccionada:** `PropertyServiceTest.shouldRejectNullProperty`.
- **Comportamiento protegido:** `publish(null)` lanza `IllegalArgumentException` y no interactúa con el repositorio.
- **Defecto introducido:** se quitó temporalmente la validación de `null` en `PropertyService.publish()`.
- **Resultado esperado:** la prueba falla al recibir `NullPointerException` en vez de `IllegalArgumentException`.
- **¿La prueba falló?:** Sí; detectó el defecto.
- **Corrección realizada:** se restauró la validación de `null`.
- **Resultado después de corregir:** `BUILD SUCCESS`; 1 prueba ejecutada, 0 fallos.

### Evidencia de ejecución

```powershell
.\mvnw.cmd "-Dtest=PropertyServiceTest#shouldRejectNullProperty" test
.\mvnw.cmd test
.\mvnw.cmd verify
```

- **Resultado antes del defecto:**  BUILD SUCCESS; 1 prueba ejecutada, 0 fallos.
- **Resultado con el defecto:**  BUILD FAILURE; 1 fallo. Se esperaba IllegalArgumentException, pero se recibió NullPointerException.
- **Resultado tras la corrección:**  BUILD SUCCESS; 1 prueba ejecutada, 0 fallos

> La finalidad no es romper el proyecto sin motivo, sino demostrar que la prueba puede detectar el defecto que afirma proteger.

---

## 9. Ejecución reproducible del conjunto de pruebas

### Comandos de referencia

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

### Estado actual

- [x] El conjunto de pruebas puede ejecutarse desde Maven.
- [x] El build completo finaliza correctamente.
- [x] Los fallos existentes están identificados y documentados.
- [x] No se han deshabilitado ni eliminado pruebas para obtener un build verde.

### Ejecución anterior (21/12/2026)

- **Fecha:** 22/12/2026.
- **Resultado:** `.\mvnw.cmd clean verify` terminó con `BUILD SUCCESS`. Surefire registró 48 pruebas, con 0 fallos, 0 errores y 0 omitidas.
- **Desglose relevante:** 14 de `AccountFlowTest`, 9 de `PropertyServiceTest` (incluye #111), 6 de `PaymentTest`, 5 de `PaymentServiceIntegrationTest` (incluye #131 y #132), 3 de `PropertyImageStorageServiceTest`, 2 de `RentalRequestConcurrencyIntegrationTest` (#112/#131), 2 de `SeleniumPageSmokeTest`, 1 de `UserNotificationServiceTest`, 1 de `PropertyRoomTest`, 1 de `PropertyImagePersistenceTest`, 1 de `UserTest` y 1 de `NesterApplicationTests`.
- **Regresión del issue #108:** Antes de la corrección, CP-05 detectó que el contador seguía en uno y CP-06 que la sesión no conservaba el identificador pendiente. Tras la corrección, los tres casos pasaron. El caso de inicio de sesión existente sigue comprobando el retorno a `/` cuando no hay una notificación pendiente.
- **Cobertura:** JaCoCo registró 46 de 46 instrucciones y 2 de 2 ramas ejecutadas en `showNotification`, y 12 de 12 instrucciones en `openForRecipient`. Las aserciones de MockMvc y H2 comprueban el contenido, la redirección y el estado guardado.
- **Evidencias del issue #108:** La captura del detalle y los informes de esa ejecución se pueden consultar en [el commit de la #108](https://github.com/Gabigez06/Nester/tree/882efb024cf8e98b8a2d2cbfa942984532b0a358/src/test/evidencias). Los informes nuevos se generan en `target/surefire-reports/` y `target/site/jacoco/`.
- **Selenium (característica 123):** `mvn.cmd clean verify` terminó con `BUILD SUCCESS`: 34 pruebas, 0 fallos, 0 errores y 0 omitidas. Las dos pruebas de `SeleniumPageSmokeTest` abrieron Chrome headless mediante Selenium Manager y comprobaron login, registro y recuperación.

---

## 10. Verificación y relación con cobertura y calidad

> Esta sección se completa progresivamente durante S7 y S8.
>
> **Importante:** la cobertura y Sonar aportan evidencias complementarias, pero no sustituyen el diseño de buenos casos de prueba. El **Hito 2** se cierra en **S7** con pruebas y verificación automatizada; Sonar pertenece a la dimensión de **Calidad** y prepara información para el mantenimiento posterior.

### Verificación de la issue #133 (22/12/2026)

- Rama `caracteristicas/133-documentar-sonarqube`, sobre `7ae6e2c` con los cambios de esta entrega.
- La suite se ejecutó con `mvn -B clean verify` en dos partes independientes: 134 pruebas, 0 fallos, 0 errores y 0 omitidas.
- Antes de esta entrega fallaban 3 de 127 pruebas. Dos esperaban `**/login` y ahora comprueban la ruta exacta `/login`. La de borrado de inmuebles conservaba entidades obsoletas en el contexto de persistencia y ahora lo recarga.
- JaCoCo, uniendo ambas partes: 2001 de 2280 líneas y 641 de 911 ramas (82,8 % combinado; antes, 77,9 %). Son datos del código completo, no de código nuevo.
- Pendiente: confirmar en Sonar el objetivo del 75 % en código nuevo con el mismo periodo y Quality Gate.

### Ejecución anterior con fallos (22/12/2026)

- Comando: `mvn --% -Dmaven.repo.local=C:\Users\adria\.m2\repository clean verify`. Se uso Maven instalado porque `mvnw.cmd` fallo al evaluar `icm` en PowerShell.
- Compilacion correcta; Surefire ejecuto 56 pruebas: 2 fallos, 8 errores y 0 omitidas. Resultado: `BUILD FAILURE`.
- Las 14 pruebas de `PropertyServiceTest` pasaron, incluidas las de edicion e imagenes individuales.
- `RentalRequestConcurrencyIntegrationTest.tenantCanRequestDifferentRoomsForTheSameDates` esperaba `PENDIENTE_PAGO` y obtuvo `SOLICITADA`.
- `PaymentServiceIntegrationTest.paymentPageShowsTheCancellationPolicyBeforePayment` esperaba el boton `Pagar`, ausente en la respuesta. Otros 8 errores de esa clase fallaron al ejecutar `pay` con `Esta solicitud ya esta pagada.`
- Detalle: `target/surefire-reports/`.

### 10.1 Verificación — S7 · Maven y Surefire

> Registrar aquí la evidencia mínima de que el conjunto de pruebas puede ejecutarse de forma reproducible fuera del IDE.

- **Fecha de verificación:** 22/12/2026
- **Rama / commit verificado:** `desarrollo` (`a6f182b` con los cambios de #132 y #139; incluye #111 y #131)
- **Comandos ejecutados:**

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

- **Resultado de `test`:** `BUILD SUCCESS`
- **Resultado de `verify`:** `BUILD SUCCESS`
- **Número de tests ejecutados:** 48
- **Fallos o errores relevantes:** ninguno
- **Informe Surefire revisado:** `target/surefire-reports/`
- **Evidencia / enlace:** informes generados por Maven y pruebas de `PropertyServiceTest`, `PaymentServiceIntegrationTest` y `RentalRequestConcurrencyIntegrationTest`.

### 10.2 Cobertura — S7 · JaCoCo

- **Informe generado:** `target/site/jacoco/index.html`  
- **Cobertura observada de forma global:** informe generado en `verify`; no se fija un objetivo porcentual aislado.  
- **Clase / paquete / comportamiento revisado:** `PropertyService`, `PaymentService`, `RentalRequestService`, controladores de pago y solicitudes.  
- **Zonas importantes con cobertura insuficiente:**
  - No se ha priorizado cobertura exhaustiva de plantillas/JS.
  - Consultas JPA y ramas de presentación se cubren mediante pruebas de integración clave.

- **Ramas o casos relevantes no ejercitados:**
  - Casos de error SMTP y ramas de expiración ya cubiertas parcialmente en `AccountFlowTest`.

- **Justificación de zonas no cubiertas cuando proceda:**
  - La estrategia prioriza comportamientos críticos y reglas de negocio frente a porcentajes globales.

> No se exige perseguir un porcentaje concreto por sí mismo. La cobertura debe interpretarse en relación con comportamientos, requisitos, casos de prueba y riesgos reales.

### 10.3 Interpretación y decisión — S7

> La cobertura debe provocar una decisión técnica explícita, aunque la decisión sea no añadir ninguna prueba.

- **Carencia o riesgo detectado:** faltaban pruebas de búsqueda avanzada y del flujo de pago/alquiler invertido.
- **Caso(s) del plan afectados:** CP-09 a CP-20.
- **Decisión:** Añadir prueba y mantener el resto.
- **Cambio realizado:** 6 pruebas en `PropertyServiceTest` para #111; pruebas de integración para pago/aprobación/rechazo/reembolso (#131) y concurrencia (#112).
- **Motivo:** proteger reglas de validación de búsqueda y el nuevo ciclo de pago sin duplicar solicitudes ni reembolsar dos veces.
- **Resultado tras repetir `test` / `verify`:** `BUILD SUCCESS`, 48 pruebas, 0 fallos.
- **Relación con AI-02, si procede:** registrado en `AI_USAGE.md`.
- **Evidencia / enlace:** `target/surefire-reports/`, `AI_USAGE.md` y PRs correspondientes.

### 10.4 Sonar — S8 · Contexto para nuevas necesidades de prueba

- Problemas o incidencias que sugieren añadir o revisar pruebas:
  - Complejidad cognitiva en `createRentalRequest` y repetición de literales (tratados en la intervención #139).
- Pruebas añadidas o modificadas como consecuencia del análisis de calidad:
  - No se añadieron pruebas nuevas en la intervención de constantes; se mantuvo la regresión existente (`clean verify`).

> **La cobertura no se interpreta como un objetivo aislado.** Debe relacionarse con requisitos, casos de prueba, defectos que se pretende detectar y zonas relevantes del código.

---

## 11. Pendientes y evolución del plan

| Pendiente / mejora | Motivo | Prioridad | Responsable | Estado |
|---|---|---|---|---|
| Cobertura de pruebas Selenium para flujos de reserva/pago | Hoy Selenium cubre formularios de acceso | Media | Equipo | Pendiente |
| Evidencia autenticada de Sonar tras la intervención | Obtener Quality Gate y métricas antes/después | Alta | Equipo | Pendiente |

El plan debe actualizarse cuando:

- se incorporen nuevas funcionalidades relevantes;
- cambien criterios o reglas de negocio;
- se detecten defectos significativos;
- se añadan o eliminen pruebas importantes;
- se detecten pruebas frágiles;
- JaCoCo muestre zonas relevantes no ejercitadas;
- la verificación S7 produzca una decisión sobre añadir, mejorar o justificar pruebas;
- Sonar revele nuevas necesidades de verificación;
- cambie la estrategia de pruebas del equipo.

---

## 12. Resumen del estado de pruebas

> Completar en 3–5 líneas y mantenerlo actualizado.

- **Principales comportamientos protegidos:** acceso y cuentas, publicación y búsqueda avanzada de inmuebles, pago al solicitar, aprobación/rechazo con reembolso, solicitudes por habitación y concurrencia.
- **Pruebas automatizadas relevantes:** 134 pruebas en total (`ReservationFlowIntegrationTest`, `PaymentWebIntegrationTest`, `PropertyFlowIntegrationTest`, `WishlistIntegrationTest`, `AccountFlowTest`, `PropertyServiceTest`, `PaymentServiceIntegrationTest`, `RentalRequestConcurrencyIntegrationTest`, `SeleniumPageSmokeTest`, entre otras).
- **Carencias actuales:** pruebas de navegador limitadas a páginas de acceso; evidencia Sonar pendiente de autenticación.
- **Próxima prioridad de pruebas:** ampliar Selenium a reserva/pago y consolidar evidencia Sonar antes/después.
- **Estado general:** Suficiente para la iteración.
