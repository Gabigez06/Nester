# Plan de Calidad — Versión inicial

> **Objetivo:** definir de forma preliminar qué entendemos por calidad en el proyecto, qué problemas, limitaciones y deuda técnica conocemos y qué acciones se irán realizando durante su evolución.

Esta versión inicial se prepara antes de la entrega intermedia con carácter formativo. **El Plan de Calidad se evaluará íntegramente en la entrega final**, una vez incorporadas las evidencias de Sonar y la evolución del proyecto.

## 1. Identificación

- **Equipo / empresa:** Nester
- **Fecha:** 9/9 - 23/12
- **Versión del documento:** 2.0
- **Responsable de mantener el plan:** Gabriel Gutiérrez González
- **Sprint actual del equipo:** 3

---

## 2. Alcance del Plan de Calidad

Este plan se aplica al estado actual del proyecto y se irá actualizando a medida que se incorporen nuevas técnicas y herramientas.

En este momento se centra en:

- fiabilidad básica de los flujos funcionales;
- mantenibilidad de la arquitectura;
- coherencia entre modelo, código y documentación;
- gestión correcta de configuración e integración;
- visibilidad y seguimiento de deuda técnica, limitaciones y problemas conocidos;
- protección de credenciales y datos sensibles;
- preparación para las sesiones posteriores de pruebas, verificación automatizada, cobertura, Sonar y mantenimiento de la calidad.

> En esta versión inicial todavía no se establecen objetivos de cobertura ni resultados de Sonar, ya que estas técnicas se introducirán en sesiones posteriores.

---

## 3. Objetivos de calidad

### 3.1. Fiabilidad

Objetivo:

> Los flujos funcionales implementados deben poder ejecutarse de forma repetible y sin errores no controlados.

Criterios actuales:

- la aplicación arranca correctamente desde `main`;
- el build desde limpio finaliza correctamente;
- los datos persistentes se guardan y recuperan correctamente;
- las entradas inválidas reciben un tratamiento controlado;
- los errores conocidos no se ocultan.

---

### 3.2. Mantenibilidad

Objetivo:

> El código debe mantener una estructura comprensible y coherente con la arquitectura definida.

Criterios actuales:

- separación clara entre Controller, Service, Repository y entidades;
- la lógica de negocio no se concentra en los controladores;
- las clases y métodos tienen responsabilidades acotadas;
- las issues se mantienen con un alcance razonable;
- los cambios incluidos en una PR son comprensibles y están relacionados con su issue;
- las decisiones técnicas relevantes quedan documentadas.

---

### 3.3. Trazabilidad y configuración

Objetivo:

> Todo cambio relevante debe poder seguirse desde su requisito o issue hasta su integración.

Criterios actuales:

- cada funcionalidad relevante tiene issue;
- las ramas siguen la convención del proyecto;
- existe una Pull Request para integrar cambios;
- otra persona revisa la PR;
- `main` no recibe cambios directos injustificados;
- GitHub Project refleja el estado real del trabajo;
- la versión entregada puede identificarse y recuperarse.

---

### 3.4. Seguridad básica

Objetivo:

> El repositorio no debe contener información sensible ni configuraciones inseguras evidentes.

Criterios actuales:

- no se versionan contraseñas;
- no se versionan tokens;
- no se incluyen códigos temporales de autenticación;
- no se incluyen datos personales innecesarios;
- los archivos locales o sensibles se excluyen mediante `.gitignore` cuando corresponda.

---

### 3.5. Usabilidad mínima

Objetivo:

> La interfaz puede ser sencilla, pero debe permitir demostrar correctamente los casos de uso implementados.

Criterios actuales:

- los flujos principales son accesibles;
- los formularios muestran los campos necesarios;
- los mensajes de error son comprensibles;
- el resultado de una operación puede comprobarse;
- la demo puede repetirse desde una versión recuperada de `main`.

---

## 4. Problemas, limitaciones y aspectos pendientes

| Aspecto pendiente | Tipo | Acción prevista | Responsable | Estado |
|---|---|---|---|---|
| Búsqueda de alojamiento sin filtro de fechas y disponibilidad | Funcional | Implementada en #111 con validaciones y exclusión de solicitudes activas solapadas | Equipo | Resuelto |
| Flujo de pago posterior a la aprobación del propietario | Diseño / funcional | Invertido en #131: pago al solicitar, aprobación sin segundo cobro y reembolso al rechazar | Equipo | Resuelto |
| Lógica de negocio concentrada en Controller | Diseño | Revisar y mover lógica a Service | Equipo | Resuelto en flujos principales |
| Validaciones incompletas | Funcional | Revisar entradas del primer flujo | Equipo | Parcialmente resuelto |
| Modelo y código desalineados | Documentación / diseño | Actualizar diagramas tras cambios | Equipo | En progreso |
| `main` deja de construir tras una integración | Integración | Ejecutar `clean verify` antes y después del merge | Equipo | Mitigado |
| README desactualizado | Documentación | Revisar instrucciones antes de la entrega | Equipo | En progreso (#84) |
| Información sensible en el repositorio | Configuración | Revisar `.gitignore` y cambios antes de commit | Equipo | Controlado |
| Búsqueda de alojamiento por destino y tipo (#37) | Funcional | Implementada y verificada; primera versión del catálogo | Equipo | Resuelto |
| Lista de deseos de usuario (#40) | Funcional | Implementada con entidad `Wishlist` y relación 1-a-1 con `User` | Equipo | Resuelto |
| Añadir y quitar inmuebles de la lista (#49) | Funcional | Implementado con `addProperty`/`removeProperty` y botones contextuales | Equipo | Resuelto |
| Filtros avanzados de búsqueda (#38) | Funcional / Diseño | Implementados y mergeados en `desarrollo` (PR #89). | Equipo | Resuelto |
| Lista de deseos restringida a `INQUILINO` (#92) | Decisión de diseño | Documentada en `docs/technical/README.md` | Equipo | Resuelto |
| Habitaciones ofertables (#33) | Funcional / Diseño | Implementadas con validaciones de capacidad y unicidad de nombre | Equipo | Resuelto |
| Reserva directa o solicitud (#35) | Funcional / Diseño | Implementada con `BookingMode` (`DIRECT`, `REQUEST`, `BOTH`) | Equipo | Resuelto |
| Corrección de bugs en reservas, notificaciones y presentación (#85/#98) | Mantenimiento | Merge con conflictos resueltos en #98 | Equipo | Resuelto |

---

## 5. Deuda técnica conocida

Registrar únicamente deuda que el equipo conoce y ha decidido posponer de forma consciente.

| Deuda técnica | Motivo por el que se pospone | Prioridad | Acción futura |
|---|---|---|---|
| Versión de `sonar-maven-plugin` sin fijar en `pom.xml` | Evitar bloquear el build actual | Media | Fijar versión y parametrizar `sonar.host.url` |
| Evidencia Sonar autenticada incompleta | Falta de acceso al servidor en la ejecución local | Alta | Repetir análisis con Quality Profile y Quality Gate |
| Pruebas Selenium limitadas a login/registro/recuperación | Prioridad en pruebas de servicios y controladores | Media | Ampliar a reserva/pago |
| Clave HMAC del login en memoria del proceso | Diseño de laboratorio | Baja | Documentar o externalizar en producción |
| Pruebas automáticas específicas de filtros avanzados (#38) | Pendientes tras el merge; cubiertas parcialmente por `PropertyServiceTest` | Media | Añadir en próxima iteración |
| Pruebas específicas de lista de deseos (rol y `WishlistService`) | Pendientes tras el merge de #92 | Baja | Añadir en próxima iteración |

---

## 6. Criterios de revisión actuales

Antes de considerar una issue lista para integrarse, se comprobará:

- [ ] tiene criterios de aceptación;
- [ ] el cambio es trazable y está correctamente aislado cuando corresponde;
- [ ] el código compila;
- [ ] el proyecto ejecuta el build acordado;
- [ ] existe una Pull Request cuando el cambio vaya a integrarse en `main`;
- [ ] otra persona ha revisado el cambio;
- [ ] el equipo comprende los cambios realizados;
- [ ] la documentación afectada está actualizada;
- [ ] el modelo está actualizado cuando corresponde;
- [ ] el uso relevante de IA está declarado;
- [ ] no se han incluido credenciales o datos sensibles.

---

## 7. Acciones iniciales antes de la entrega intermedia

| Acción | Responsable | Fecha límite | Estado |
|---|---|---|---|
| Comprobar `main` desde limpio | Equipo | 22/12/2026 | Resuelto |
| Cerrar e integrar el Hito 1 | Equipo | 22/12/2026 | Resuelto |
| Completar `AI-01-hito-funcional.md` | Equipo | 22/12/2026 | Pendiente |
| Revisar README y documentación | Equipo | 22/12/2026 | En progreso (#84) |
| Actualizar modelo/diagramas | Equipo | 22/12/2026 | En progreso |
| Revisar problemas pendientes y deuda técnica | Equipo | 22/12/2026 | En progreso |
| Identificar versión intermedia | Equipo | 22/12/2026 | Resuelto |
| Preparar demo | Equipo | 22/12/2026 | Resuelto |

---

## 8. Preparación para el siguiente bloque de trabajo

Antes de la Sesión 6, el equipo debería identificar:

- flujos funcionales más críticos;
- comportamientos más propensos a fallo;
- entradas válidas e inválidas relevantes;
- casos límite que deberían probarse;
- zonas del código que previsiblemente necesitarán mayor verificación.

Estos elementos servirán como punto de partida para:

- **S6:** diseño e implementación de pruebas con JUnit;
- **S7:** verificación automatizada con Maven, Surefire y JaCoCo;
- **S8:** análisis de calidad con Sonar;
- **Hito 2:** pruebas y verificación con IA agéntica.

El equipo deberá incorporar estas actividades a sus propios sprints o iteraciones, de acuerdo con su planificación y estado real del proyecto.

---

## 9. Revisión del plan

Este documento debe actualizarse cuando:

- cambie el alcance del proyecto;
- aparezcan nuevos problemas, limitaciones o dependencias relevantes;
- se detecte nueva deuda técnica;
- se incorporen pruebas;
- se obtenga la línea base de Sonar;
- se introduzcan métricas o criterios nuevos;
- se cierre una acción de calidad relevante.

### Próxima revisión prevista

- **Fecha / sesión:** 22/12
- **Responsable:** Adrián Calatayud García

---

## 10. Resumen

El equipo prioriza la fiabilidad de los flujos, la mantenibilidad del código y la trazabilidad desde cada issue hasta su integración. Las issues #111 (búsqueda avanzada por fechas, precio y huéspedes) y #131 (cobro al solicitar y reembolso al rechazar) han quedado implementadas, integradas y verificadas con `.\mvnw.cmd clean verify` en `BUILD SUCCESS`.
Para la intervención Sonar documentada en la sección 11, el build terminó correctamente con 48 pruebas aprobadas.
La limitación actual es que no se recuperaron los metadatos ni el informe de la línea base de Sonar, y todavía falta ejecutar el análisis posterior autenticado.
La siguiente acción prioritaria es repetir Sonar con el mismo Quality Profile y Quality Gate, registrar el antes/después y enlazar la PR de esta intervención.

## 11. Intervención SonarQube — incidencias compartidas para AI-03

### Línea base y límites de la evidencia

El equipo ha compartido un listado de incidencias SonarQube etiquetadas como **Code Smell / Critical**. El listado permite registrar el texto de las reglas y sus ubicaciones reportadas, pero no se aportó el enlace, captura ni exportación del análisis. Por ello, no se pueden confirmar la fecha exacta, la rama y el commit analizados, el Quality Profile, el Quality Gate, sus condiciones ni el estado del gate. Tampoco hay evidencia anterior/después de métricas de Sonar. Estos datos quedan pendientes; no se infieren del build local.

La primera incidencia no incluía archivo. La ubicación `RentalRequestService.java:97` se ha identificado al contrastar la línea reportada con `createRentalRequest` en el código del repositorio. Las demás líneas de la tabla son las ubicaciones entregadas por el equipo antes de esta edición y pueden desplazarse con los cambios.

### Incidencias y diagnóstico

| Prioridad / severidad informada | Archivo y ubicación informados | Incidencia | Diagnóstico e intervención |
|---|---|---|---|
| Critical | `service/RentalRequestService.java:97` | Complejidad cognitiva 22 (límite 15) | La creación de solicitudes concentraba validaciones de usuario, inmueble, habitación, fechas, duplicidad, capacidad y conflictos. Se extrajeron validaciones a métodos privados manteniendo orden, mensajes y reglas. |
| Critical | `service/RentalRequestService.java:115` | Literal `No se ha encontrado el inmueble.` repetido 3 veces | Se definió `PROPERTY_NOT_FOUND` en el servicio. |
| Critical | `service/UserService.java:44` | Literal `El email es obligatorio.` repetido 3 veces | Se definió `EMAIL_REQUIRED` en el servicio. |
| Critical | `web/AccountSupportController.java:45` | Literal `supportReference` repetido 3 veces | Se definió `SUPPORT_REFERENCE` en el controlador. |
| Critical | `web/HomeController.java:41` | Literal `inmuebles` repetido 3 veces | Se definió `PROPERTIES_ATTRIBUTE` en el controlador. |
| Critical | `web/PaymentController.java:55` | Literal `error` repetido 5 veces | Se definió `ERROR_ATTRIBUTE` en el controlador. |
| Critical | `web/PaymentController.java:56` | Literal `redirect:/notificaciones` repetido 3 veces | Se definió `NOTIFICATIONS_REDIRECT` en el controlador. |
| Critical | `web/PropertyController.java:45`, `:49` | Literales `redirect:/login` (3 veces) y `redirect:/` (3 veces) | Se definieron `LOGIN_REDIRECT` y `HOME_REDIRECT`. |
| Critical | `web/RentalRequestController.java:52`, `:56`, `:79` | Literales `redirect:/login` (4 veces), `redirect:/` (6 veces) y `error` (3 veces) | Se definieron constantes locales para las rutas y la clave de error. |
| Critical | `web/UserController.java:66`, `:67`, `:75`, `:76`, `:114`, `:148` | Literales `error` (9 veces), `redirect:/registro` (3 veces), `email` (3 veces), `message` (3 veces), `redirect:/login` (3 veces) y `redirect:/` (7 veces) | Se definieron constantes para atributos de modelo/flash y destinos de redirección. |
| Critical | `web/UserNotificationController.java:43` | Literal `redirect:/login` repetido 4 veces | Se definió `LOGIN_REDIRECT`; también se centralizó el destino repetido de notificaciones. |
| Critical | `web/WishlistController.java:35`, `:38` | Literales `redirect:/login` (3 veces) y `redirect:/` (4 veces) | Se definieron `LOGIN_REDIRECT` y `HOME_REDIRECT`. |

La repetición de cadenas aumenta el coste de mantener claves, rutas y mensajes coherentes. La complejidad de `createRentalRequest` dificultaba seguir el flujo de validación. La intervención mantiene los valores observables y no cambia reglas funcionales. Se eligieron constantes por clase para los literales y extracción de métodos para la complejidad; no se suprimieron reglas ni incidencias.

### Decisión, regresión y seguimiento

- **Decisión:** aplicar las constantes y la extracción de validaciones descritas; aprobación del usuario registrada en esta conversación. No se añadieron ni modificaron pruebas.
- **Regresión:** `RentalRequestConcurrencyIntegrationTest`, `PaymentServiceIntegrationTest`, `PropertyServiceTest`, `AccountFlowTest` y el resto de la suite existente. La ejecución `.\mvnw.cmd clean verify` del 22/12/2026 terminó con `BUILD SUCCESS`: 48 pruebas, 0 fallos, 0 errores y 0 omitidas. JaCoCo generó el informe; no se documentan porcentajes porque no se hizo una comparación de cobertura para esta intervención.
- **Sonar después del cambio:** pendiente de ejecutar con autenticación válida y con el mismo Quality Profile y Quality Gate de la línea base. No se puede afirmar todavía que las incidencias hayan desaparecido en Sonar.
- **Trazabilidad relacionada:** la refactorización de dominio/servicios de la issue [#116](https://github.com/Gabigez06/Nester/issues/116) se integró mediante la [PR #120](https://github.com/Gabigez06/Nester/pull/120). La ejecución actual aún no está asociada a una PR.
- **Árbol probado:** rama `caracteristca/139-solucionar-problemas-marcados-por-sonar`, basado en `633c2b1` con cambios locales sin commit. El hash identifica el punto de partida; la ejecución se hizo sobre el árbol modificado y no es un commit de análisis Sonar.
- **Deuda/evidencia pendiente:** recuperar el análisis Sonar inicial y sus metadatos; confirmar la regla y severidad desde la interfaz/exportación; ejecutar el análisis posterior autenticado, registrar métricas y Quality Gate, y enlazar la PR de esta intervención.