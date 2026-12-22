# AI-03 — Hito 3 · Mantenimiento de la calidad con IA agéntica

> **Ingeniería del Software II · Laboratorio 2026-2027**
>
> Esta ficha documenta el **Hito 3 de IA agéntica**, centrado en una intervención de mantenimiento de la calidad sobre código existente.
>
> El hito parte de la **línea base de calidad y las incidencias priorizadas en S8**, se desarrolla principalmente durante **S9 (mantenimiento, evolución y refactorización)** y deja evidencias preparadas para su **auditoría y cierre en S10**.
>
> El objetivo no es “poner Sonar en verde”, sino demostrar que el equipo **selecciona un problema real, realiza un diagnóstico humano previo, contrasta después la propuesta del agente, aprueba conscientemente una intervención, la verifica mediante regresión y compara evidencias antes/después**.

---

## 1. Identificación

- **Equipo / empresa:** Nester  
- **Integrantes:** Guillermo Risueño da Silva, Adrián Calatayud García, Pablo García Puebla, Gabriel Moreno Navarro y Gabriel Gutiérrez González (portavoz)  
- **Repositorio:** https://github.com/Gabigez06/Nester  
- **Rama de trabajo:** `caracteristca/139-solucionar-problemas-marcados-por-sonar` (incidencias Critical) y `caracteristicas/133-documentar-sonarqube` (mejoras y cobertura)  
- **Commit / versión de partida:** `633c2b1` para la #139 y `1bbc765` para la #133  
- **Problema de calidad / deuda / issue seleccionada:** complejidad de `RentalRequestService.createRentalRequest`, literales duplicados y cobertura insuficiente del código nuevo (issues #139 y #133)  
- **Regla Sonar, métrica o referencia asociada, si procede:** complejidad cognitiva (22, límite 15), literales duplicados y cobertura de código nuevo. Los identificadores de las reglas no constan  
- **Quality Profile activo:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Quality Gate aplicado:** No consta; hay que tomarlo de la interfaz de Sonar. El equipo fijó como objetivo un 75 % de cobertura en código nuevo  
- **Responsable principal del Hito 3:** _Pendiente: lo debe completar el equipo._  
- **Participantes y contribución de cada uno:** según el historial de Git:
  - Cuenta `Gabigez06`: incidencias Critical de la #139 (`b1367d8`, `bcb36f0`, `a75213a`, `14a3d73`).
  - Guillermo Risueño: refactorización y pruebas de inmuebles, pagos y lista de deseos (`7ae6e2c`), e integración de la PR #145.
  - Pablo García: pruebas de reservas y corrección de las que fallaban (`a826ea8`).
  - Adrián Calatayud: integración de la PR #142.
  - Resto de contribuciones: _Pendiente: lo debe completar el equipo._

---

## 2. Punto de partida y selección del objetivo

> Completar antes de pedir al agente una propuesta de intervención.

### Evidencia de partida

- **Referencia en `docs/quality/QUALITY_PLAN.md`:** sección 11 de [QUALITY_PLAN.md](../QUALITY_PLAN.md), que en este repositorio está en la raíz  
- **Línea base Sonar utilizada:** listado de incidencias Critical para la #139 y 62,1 % de cobertura en código nuevo para la #133  
- **Fecha del análisis:** no consta en la evidencia conservada  
- **Rama / commit analizado:** no consta en la evidencia conservada  
- **Quality Profile activo:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Reglas relevantes del Quality Profile relacionadas con el problema seleccionado:** complejidad cognitiva y literales duplicados; faltan sus identificadores  
- **Quality Gate aplicado:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Estado del Quality Gate:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Condición(es) del Quality Gate relevantes para el análisis, si procede:** cobertura de código nuevo. El objetivo de trabajo fue el 75 %; falta confirmar que coincide con la condición del gate  
- **Métrica, issue o deuda relevante:** complejidad 22 sobre 15, literales repetidos entre 3 y 9 veces y cobertura de código nuevo del 62,1 %  
- **Archivo / componente afectado:** `RentalRequestService`, los controladores web y los servicios de inmuebles, pagos y lista de deseos. `PropertyController` destacaba con 111 líneas y 54 condiciones sin cubrir  

### Motivo de selección

- **Qué problema se observa:** un método concentraba todas las validaciones de una solicitud, había claves y rutas repetidas, y los flujos web principales apenas tenían pruebas  
- **Por qué es relevante para el producto:** afecta a reservas, pagos e inmuebles, las funciones centrales de la aplicación  
- **Por qué se prioriza ahora:** las incidencias eran Critical y la cobertura de código nuevo estaba por debajo del objetivo  
- **Qué impacto puede tener si no se trata:** cambios más propensos a errores y regresiones de reservas o permisos sin detectar  
- **Por qué su alcance es adecuado para el Hito 3:** trata código existente, tiene un resultado medible y puede comprobarse con regresión  

### Comprensión de Quality Profile y Quality Gate

> El equipo debe identificar y comprender la configuración de calidad que se está aplicando al proyecto. No es obligatorio modificar el Quality Profile ni el Quality Gate, pero sí saber interpretar su función y justificar cualquier cambio realizado.

- **Quality Profile activo:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Lenguaje(s) al que se aplica:** Java en las incidencias tratadas  
- **Reglas relevantes activas para el problema seleccionado:** complejidad cognitiva y literales duplicados  
- **¿Se ha revisado alguna regla concreta del perfil?:** No consta  
- **Regla(s) revisada(s) y motivo:** se interpretaron los mensajes de las dos reglas anteriores; no hay constancia de que se revisara su configuración  
- **Quality Gate aplicado:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Condición(es) principales del Quality Gate:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Estado del Quality Gate en la línea base:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **¿Qué condición ha fallado, si procede?:** No consta; hay que tomarlo de la interfaz de Sonar.  
- **Interpretación del equipo:** _Pendiente: lo debe completar el equipo._  
- **¿Se ha modificado el Quality Profile o el Quality Gate?:** No consta ningún cambio en el repositorio. En la #139 se registró que no se modificaron reglas  
- **Si se ha modificado, qué se ha cambiado y por qué:** no procede  

> **Recordatorio:** el **Quality Profile** define qué reglas se aplican al análisis; el **Quality Gate** define qué condiciones debe cumplir el resultado para considerarse aceptable. No deben modificarse únicamente para “obtener verde”.

### Comprobación de que es un buen candidato

- [x] Está respaldado por una evidencia real de calidad.
- [x] La causa puede localizarse y comprenderse.
- [ ] El cambio previsto tiene un alcance acotado. _La #139 y las pruebas de reservas sí; `7ae6e2c` modificó 80 archivos._
- [x] No exige añadir funcionalidad innecesaria.
- [x] Requiere una decisión técnica justificable.
- [x] Su efecto puede comprobarse mediante pruebas.
- [x] Permite comparar evidencia de calidad antes/después.

---

## 3. Diagnóstico humano previo

> Esta sección debe completarse **antes de solicitar el análisis del agente**.

> **Trazabilidad:** este apartado reúne el diagnóstico recogido en `QUALITY_PLAN.md` y en la sección 14. No se conserva una evidencia fechada que demuestre que fue anterior al análisis del agente; el equipo debe aportarla o confirmarlo.

### Comprensión del problema

- **Qué significa la issue / métrica / deuda:** la complejidad cognitiva mide lo difícil que es seguir un método; los literales repetidos obligan a mantener varias copias iguales; la cobertura indica qué código ejecutan las pruebas  
- **Causa probable:** acumulación de validaciones en un método y crecimiento de los controladores sin pruebas web equivalentes  
- **Código o responsabilidades implicadas:** creación, aprobación, rechazo, cancelación y caducidad de solicitudes; publicación y edición de inmuebles; pagos y lista de deseos  
- **Comportamiento funcional que debe conservarse:** mensajes, rutas, permisos, orden de las validaciones, precios y estados de reservas y pagos  
- **Riesgo técnico actual:** introducir una regresión sin que la suite la detecte  
- **Impacto estimado en mantenibilidad / fiabilidad / seguridad / otro:** mantenibilidad y fiabilidad; también control de acceso, porque varios flujos dependen del rol y del propietario  

### Alternativas consideradas por el equipo

| Alternativa | Ventajas | Inconvenientes / riesgos | Verificación necesaria |
|---|---|---|---|
| Mantener el código y registrar la deuda | Sin riesgo inmediato | La complejidad y los flujos sin probar permanecen | Regresión existente |
| Suprimir las incidencias | Rápida | Oculta el problema sin mejorar el código; descartada | No aporta evidencia |
| Extraer métodos y constantes y añadir pruebas de comportamiento | Reduce complejidad y repetición y protege los flujos | Puede alterar mensajes, orden o estados | `clean verify`, JaCoCo y nuevo análisis de Sonar |

### Propuesta humana inicial

1. Extraer las validaciones de `createRentalRequest` a métodos privados.
2. Sustituir los literales repetidos por constantes de cada clase.
3. Añadir pruebas sobre inmuebles, pagos, lista de deseos y reservas.

**Alternativa preferida inicialmente:** extraer métodos y constantes, y probar los flujos con más riesgo.  

**Justificación:** reduce la causa de las incidencias sin suprimir reglas ni cambiar la funcionalidad.  

---

## 4. Contexto proporcionado al agente

- [x] Repositorio abierto.
- [x] Rama correcta.
- [x] `AGENTS.md` y skills aplicables.
- [x] `docs/quality/QUALITY_PLAN.md`.
- [x] Evidencia de Sonar / issue / métrica seleccionada.
- [ ] Quality Profile activo y reglas relevantes.
- [ ] Quality Gate aplicado y condición(es) relevantes.
- [x] Código afectado y contexto necesario.
- [x] Pruebas existentes relacionadas.
- [ ] Diagnóstico humano ya realizado.

**Herramienta / agente:** Claude Code para las pruebas de reservas y la corrección de las pruebas que fallaban. No consta la herramienta de la #139 ni de `7ae6e2c`  
**Entorno:** repositorio local en Windows 11, Java 21 y Maven 3.10.0, con pruebas en copias temporales  
**Modelo, si procede:** Claude Opus 5.6  

### Prompt principal

```text
[Versión resumida del texto entregado al agente para la issue #133]

Estamos con SonarQube y hay que arreglar cosas. El objetivo es subir del 62,1 %
al 75 % de cobertura en código nuevo. El análisis confirma cero incidencias nuevas.
Empezar por PropertyController (111 líneas y 54 condiciones sin cubrir) y los
servicios relacionados.

- Inmuebles con MockMvc y H2: publicar cada tipo, rechazar datos inválidos y
  comprobar que solo el propietario edita o borra.
- Pagos: tarjeta válida, rechazada y datos incompletos.
- Reservas y lista de deseos: fechas ocupadas, habitación de otro inmueble,
  caducidad del pago y cambios de favoritos.

Ejecutar mvn clean verify y medir con JaCoCo. AGENTS.md exige aprobar la
propuesta antes de editar.
```

> El prompt debe pedir análisis y alternativas antes de modificar archivos, y debe exigir aprobación humana previa a cualquier implementación.

---

## 5. Análisis y propuesta del agente

### Interpretación del problema

- **Qué regla / problema identifica:** cobertura insuficiente, con el mayor hueco en las reservas tras incorporar `7ae6e2c`. También detectó 3 pruebas que fallaban  
- **Por qué aparece según el agente:** los controladores de reservas y varias validaciones de `RentalRequestService` no tenían pruebas web  
- **Impacto real que atribuye:** posibles regresiones en disponibilidad, permisos, caducidad y reembolsos  
- **Relación con el contexto del proyecto:** son flujos críticos según `TESTS_PLAN.md`  
- **Relación con `QUALITY_PLAN.md`:** objetivos de fiabilidad (3.1) y mantenibilidad (3.2)  
- **Relación con el Quality Profile y las reglas activas:** no se pudo analizar; el agente no tuvo acceso al servidor de Sonar  
- **Relación con el Quality Gate, si procede:** trabajó con el objetivo del 75 % en código nuevo indicado por el equipo  

### Alternativas propuestas

| Alternativa propuesta por el agente | Ventajas | Riesgos / inconvenientes | Pruebas sugeridas |
|---|---|---|---|
| Añadir pruebas web de reservas y corregir las 3 que fallaban (propuesta) | Cubre el hueco principal con comportamiento observable | Las pruebas de integración son más lentas | Los 7 casos de `ReservationFlowIntegrationTest` y la suite completa |
| Renombrar además la carpeta `Nester` a `nester` | Alinearía la ruta con el paquete y evitaría posibles problemas de Sonar | Afecta a unos 80 archivos; se dejó fuera de alcance | Compilación, suite y nuevo análisis de Sonar |

### Recomendación del agente

- **Opción recomendada:** corregir las 3 pruebas y añadir 7 pruebas web de reservas  
- **Justificación:** protege reglas de negocio sin cambiar el código de la aplicación  
- **Archivos que propone modificar:** `PaymentWebIntegrationTest`, `PropertyFlowIntegrationTest`, `ReservationFlowIntegrationTest` (nuevo) y `TESTS_PLAN.md`  
- **Pruebas / regresión que propone ejecutar:** toda la suite con `clean verify` y comparación de JaCoCo  

---

## 6. Comparación humano–agente y decisión aprobada

### Comparación de los análisis

| Aspecto | Diagnóstico humano | Análisis del agente | Coincidencia / diferencia |
|---|---|---|---|
| Causa | _Por completar por el equipo_ | Flujos web de reservas sin pruebas | Pendiente |
| Impacto | _Por completar por el equipo_ | Regresiones en permisos, disponibilidad y reembolsos | Pendiente |
| Alternativas | _Por completar por el equipo_ | Pruebas de reservas; renombrado de carpeta fuera de alcance | Pendiente |
| Riesgos | _Por completar por el equipo_ | Pruebas lentas y posible desajuste de rutas en Sonar | Pendiente |
| Verificación | _Por completar por el equipo_ | Suite completa, JaCoCo y nuevo análisis de Sonar | Pendiente |

### Revisión humana de la propuesta

- [x] Coincidimos con la propuesta del agente.
- [ ] La modificamos antes de implementarla.
- [ ] La rechazamos y elegimos otra alternativa.
- [ ] Decidimos no intervenir y justificamos la deuda / posposición.

**Qué se acepta:** la corrección de las 3 pruebas, las 7 pruebas de reservas y la actualización de `TESTS_PLAN.md`.  

**Qué se modifica o rechaza:** nada en la propuesta de pruebas. El renombrado de la carpeta no se incluyó.  

**Justificación de la decisión:** la propuesta cubría el objetivo de cobertura con casos de negocio y se probó antes en una copia temporal.  

### Plan final aprobado

1. Corregir las 3 pruebas que fallaban sin debilitar sus comprobaciones.
2. Añadir las 7 pruebas de reservas.
3. Ejecutar toda la suite y medir la cobertura.
4. Actualizar `TESTS_PLAN.md` y subir los cambios a la rama de la #133.

### Límites de la intervención

- **Qué archivos / componentes se pueden modificar:** en la #139, las clases señaladas; en la propuesta de reservas, solo pruebas y `TESTS_PLAN.md`  
- **Qué queda fuera de alcance:** cambios de reglas de Sonar, nuevas funciones y renombrado de la carpeta `Nester`  
- **Qué comportamiento debe permanecer inalterado:** permisos, mensajes, precios, disponibilidad y estados de reservas y pagos  
- **Qué comprobaciones son obligatorias antes de integrar:** suite sin fallos, revisión de la PR y análisis de Sonar con el mismo perfil y gate  

---

## 7. Implementación o refactorización supervisada

### Tipo de mantenimiento

- [ ] Preventivo.
- [x] Perfectivo.
- [x] Refactorización orientada a calidad interna.
- [ ] Resolución de deuda técnica documentada.
- [ ] Otro:  

### Cambios realizados

| Archivo / componente | Cambio realizado | Motivo |
|---|---|---|
| `RentalRequestService` | Extracción de las validaciones de creación (`b1367d8`) y de la cancelación con reembolso (`14a3d73`) | Reducir la complejidad |
| Controladores web y `UserService` | Constantes para claves, rutas y mensajes (`b1367d8`) | Eliminar literales duplicados |
| `RentalNotificationEmailService` | Recorte de la URL sin expresión regular (`a75213a`) | Simplificar el tratamiento de la URL |
| `Property`, `RentalRequest`, `PaymentService` y búsqueda del catálogo | Agrupación de parámetros en `Details`, `Offer`, `Stay`, `PaymentDetails` y `PropertySearchStay` (`7ae6e2c`) | Reducir las listas largas de parámetros |
| Servicios y configuración | Constantes con nombre para límites y tamaños; paquete renombrado a `es.uclm.nester` (`7ae6e2c`) | Aclarar valores y seguir la convención de paquetes |
| `DemoDataLoader` | Eliminado (`7ae6e2c`) | Motivo por confirmar por el equipo; el perfil `dev` ya no carga cuentas ni inmueble de ejemplo |
| Pruebas de inmuebles, pagos, tarjetas y lista de deseos | 4 clases nuevas (`7ae6e2c`) | Cubrir flujos web y validaciones |
| `ReservationFlowIntegrationTest` | 7 pruebas nuevas (`a826ea8`) | Cubrir los flujos de reserva |

### Revisión del diff

- [ ] El cambio corresponde al problema seleccionado.
- [ ] No se ha ampliado innecesariamente el alcance.
- [ ] No se ha añadido funcionalidad no solicitada.
- [x] El comportamiento observable esperado se mantiene.
- [ ] El equipo comprende el cambio realizado.
- [x] No se han eliminado tests para facilitar el cambio.
- [x] No se han debilitado aserciones o requisitos.
- [x] No se han ocultado o suprimido issues solo para mejorar métricas.
- [x] No aparecen archivos generados, temporales o ajenos.

> **Alcance:** la rama #133 incluye también `a3fe6b3`, que alinea los botones de solicitar y reservar. Es un ajuste visual independiente de Sonar. El equipo debe revisar el diff completo y marcar las casillas que faltan.

### Problemas o ajustes durante la implementación

| Problema detectado | Decisión / corrección |
|---|---|
| Dos pruebas esperaban `**/login` y la redirección real es `/login` | Se comprueba la ruta exacta `/login` |
| La prueba de borrado de inmuebles conservaba entidades obsoletas en el contexto de persistencia | Se recarga el contexto antes del segundo borrado; no se cambió la aplicación |
| El flujo de solicitud y aprobación se desvió del cobro previo de la #131 y hacía fallar 6 pruebas en `936237e` | Corregido en `88047a8` e integrado con la PR #160 |
| El paquete es `es.uclm.nester`, pero Git conserva la carpeta `Nester` | Se deja como riesgo pendiente; puede afectar a la asociación de cobertura en Sonar |

---

## 8. Pruebas de regresión y verificación

### Riesgo de regresión identificado

- **Qué podría romperse con la intervención:** validaciones y mensajes, permisos, cálculo de precios, disponibilidad, pagos y reembolsos  
- **Qué comportamiento debe protegerse:** los flujos de publicación, solicitud, pago, aprobación, rechazo, cancelación y favoritos  

### Pruebas existentes reutilizadas

- `PaymentServiceIntegrationTest`, `RentalRequestConcurrencyIntegrationTest` y `PropertyServiceTest`.
- `AccountFlowTest`, `SeleniumPageSmokeTest` y el resto de la suite.

### Pruebas añadidas o modificadas

| Prueba | Qué protege | Motivo |
|---|---|---|
| `PropertyFlowIntegrationTest` | Publicación por tipo, validaciones, imágenes, permisos, borrado y búsqueda | Cubrir `PropertyController` y `PropertyService` |
| `PaymentWebIntegrationTest` | Pago aceptado, rechazado, reintento, datos inválidos y plazo vencido | Cubrir el formulario de pago |
| `SimulatedPaymentGatewayTest` | Tarjetas y cuentas de PayPal de prueba | Cubrir las validaciones de la pasarela simulada |
| `WishlistIntegrationTest` | Añadir y quitar favoritos, y acceso por rol | Cubrir la lista de deseos |
| `ReservationFlowIntegrationTest` | Fechas, habitaciones, caducidad, aprobación, reembolso y cancelación | Cubrir los casos CP-28 a CP-34 de `TESTS_PLAN.md` |

### Ejecución reproducible

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

- **Resultado de tests:** todas las pruebas pasan  
- **Resultado del build:** `BUILD SUCCESS` en las dos partes de la suite  
- **Número de tests, si procede:** 134  
- **Fallos / errores:** 0 fallos, 0 errores y 0 omitidas. Antes de la corrección fallaban 3 de 127  
- **Observaciones:** en `a826ea8` se ejecutó `mvn -B clean verify` en dos partes independientes y se unió la cobertura de JaCoCo. Tras `a3fe6b3` se repitieron las 134 pruebas con `mvn test`. Se usó Maven instalado, no `mvnw.cmd`  

### Evidencia de no regresión

- **Caso funcional relevante comprobado:** rechazo de una solicitud pagada  
- **Resultado esperado:** solicitud `RECHAZADA` y pago `REEMBOLSADO` por 300,00 €, una sola vez  
- **Resultado obtenido:** el esperado; un segundo rechazo devuelve un error controlado  
- **Qué demuestra:** la refactorización conserva la transición de estados y el reembolso completo  

---

## 9. Nuevo análisis de calidad y comparación antes/después

### Ejecución de Sonar

```powershell
.\mvnw.cmd clean verify sonar:sonar
```

### Comparación

| Indicador | Antes | Después | Interpretación |
|---|---:|---:|---|
| Issue / regla seleccionada | Complejidad 22 (límite 15) y literales duplicados | Pendiente de confirmar en Sonar | El código está refactorizado; falta la evidencia del cierre |
| Maintainability / deuda | No consta | Pendiente | Tomar el valor de ambos análisis |
| Cobertura (Sonar) | 62,1 % en código nuevo | 83,3 %, dato comunicado por el equipo | Supera el 75 %; falta la captura que confirme indicador, fecha y commit |
| Duplicación | No consta | Pendiente | Tomar el valor de ambos análisis |
| Quality Profile | No consta | Pendiente | Confirmar que es el mismo |
| Quality Gate | No consta | Pendiente | Confirmar nombre y estado |
| Condición(es) relevantes del Quality Gate | Objetivo de cobertura: 75 % | Superado según el 83,3 % comunicado | Confirmar que el gate usa ese umbral |
| Otro indicador relevante: JaCoCo global, líneas y ramas | 77,9 % en `7ae6e2c` | 82,8 % en `a826ea8` | 2001 de 2280 líneas y 641 de 911 ramas. Mide todo el código, no solo el nuevo |
| Otro indicador relevante: incidencias nuevas | 0, según el análisis de partida de la #133 | Pendiente | Confirmar en el último análisis |

### Consistencia de la comparación

- **¿Se ha utilizado el mismo Quality Profile antes y después?:** No consta  
- **¿Se ha utilizado el mismo Quality Gate antes y después?:** No consta  
- **Si alguno ha cambiado, justificar el motivo y explicar cómo afecta a la comparación:** no se conoce ningún cambio. Debe confirmarse en Sonar para que la comparación sea válida  

### Resultado sobre el problema seleccionado

- [ ] Resuelto.
- [x] Mejorado parcialmente.
- [ ] Se mantiene, pero la decisión queda justificada.
- [ ] Ha aparecido un efecto no esperado que requiere revisión.

**Interpretación del cambio:** la cobertura comunicada sube 21,2 puntos y supera el objetivo del 75 %. Queda por confirmar en Sonar que las incidencias Critical figuran como resueltas.  

**¿La mejora de la métrica corresponde realmente a una mejora del código?:** Parcial  

**Justificación:** la extracción de métodos y constantes mejora el código, y las pruebas nuevas comprueban resultados de negocio. La cobertura por sí sola no demuestra la ausencia de defectos.  

> La comparación debe hacerse sobre el mismo proyecto y un contexto equivalente. Si cambia la rama, el commit, el alcance analizado o cualquier condición relevante, debe explicarse.

---

## 10. Actualización de documentación y deuda técnica

### `docs/quality/QUALITY_PLAN.md`

- [ ] Se ha actualizado la incidencia / deuda seleccionada.
- [x] Se ha registrado la decisión adoptada.
- [ ] Se ha añadido la evidencia antes/después.
- [ ] Se ha registrado el Quality Profile y Quality Gate utilizados cuando sean relevantes.
- [ ] Se ha indicado el commit / fecha correspondiente.
- [ ] Se han actualizado responsables o acciones, si procede.

> `QUALITY_PLAN.md` recoge la intervención de la #139. Falta añadir los resultados de la #133.

### Deuda pendiente

- **Qué queda pendiente después del Hito 3:** evidencia de Sonar (perfil, gate, métricas y capturas), actualización de `QUALITY_PLAN.md` y diferencia entre la carpeta `Nester` y el paquete `nester`  
- **Qué se acepta conscientemente:** _Pendiente: lo debe completar el equipo._  
- **Motivo:** el servidor de Sonar no era accesible al redactar este documento, y el renombrado de la carpeta afecta a unos 80 archivos  
- **Prioridad futura:** alta para la evidencia de Sonar; media para la carpeta  

---

## 11. Evidencias

| Evidencia | Captura / enlace |
|---|---|
| Línea base Sonar / evidencia inicial | Listado en [QUALITY_PLAN.md](../QUALITY_PLAN.md), sección 11; captura pendiente |
| Quality Profile y reglas relevantes | Captura pendiente |
| Quality Gate y condiciones relevantes | Captura pendiente |
| Problema / issue / deuda seleccionada | [#139](https://github.com/Gabigez06/Nester/issues/139) y [#133](https://github.com/Gabigez06/Nester/issues/133) |
| Diagnóstico humano previo | Secciones 3 y 14; falta evidencia fechada |
| Prompt y análisis del agente | Secciones 4 y 5 |
| Comparación humano–agente | Sección 6; pendiente de completar |
| Plan final aprobado | Sección 6 |
| Diff / refactorización realizada | [`b1367d8`](https://github.com/Gabigez06/Nester/commit/b1367d8), [`a75213a`](https://github.com/Gabigez06/Nester/commit/a75213a), [`14a3d73`](https://github.com/Gabigez06/Nester/commit/14a3d73), [`7ae6e2c`](https://github.com/Gabigez06/Nester/commit/7ae6e2c) |
| Pruebas de regresión | [`a826ea8`](https://github.com/Gabigez06/Nester/commit/a826ea8) y [TESTS_PLAN.md](testing/TESTS_PLAN.md) |
| `clean verify` correcto | 134 pruebas, en dos partes; resultados en [TESTS_PLAN.md](testing/TESTS_PLAN.md), sección 10 |
| Sonar antes/después | 62,1 % → 83,3 %; capturas pendientes |
| `QUALITY_PLAN.md` actualizado | Sección 11 para la #139; pendiente para la #133 |
| Pull Request / revisión | [#142](https://github.com/Gabigez06/Nester/pull/142) y [#145](https://github.com/Gabigez06/Nester/pull/145) para la #139; pendiente de enlazar para la #133 |

---

## 12. Pull Request, integración y revisión

- **PR:** [#142](https://github.com/Gabigez06/Nester/pull/142) y [#145](https://github.com/Gabigez06/Nester/pull/145) para la #139. PR de la #133: pendiente de enlazar  
- **Issue / deuda vinculada:** #139 y #133  
- **Rama origen:** `caracteristca/139-solucionar-problemas-marcados-por-sonar` y `caracteristicas/133-documentar-sonarqube`  
- **Rama destino:** `desarrollo`  
- **Revisor/a:** Adrián Calatayud integró la #142 y Guillermo Risueño la #145. Para la #133, pendiente  
- **Estado:** #139 integrada; #133 pendiente  

### Revisión de la PR

- [x] El problema de calidad está claramente identificado.
- [x] La intervención está justificada.
- [ ] El alcance es correcto.
- [ ] El diff es comprensible y acotado.
- [ ] Las pruebas de regresión son suficientes.
- [x] Build y tests son correctos.
- [ ] Existe evidencia Sonar antes/después.
- [ ] El Quality Profile y Quality Gate utilizados están identificados y comprendidos.
- [ ] Cualquier cambio de Quality Profile / Quality Gate está justificado y no busca únicamente mejorar métricas.
- [ ] La documentación afectada está actualizada.
- [ ] El uso de IA está declarado.
- [ ] Las decisiones humanas relevantes son trazables.

### Observaciones del revisor

- PR #145: se resolvió un conflicto en las pruebas y se registró `mvn verify: SUCCESS`.
- PR de la #133: _Pendiente: lo debe completar el equipo._

---

## 13. Conclusión y defensa

### Conclusión

- **Problema de calidad seleccionado:** complejidad y literales duplicados (#139) y cobertura insuficiente de código nuevo (#133)  
- **Por qué se priorizó:** incidencias Critical y flujos principales sin pruebas web  
- **Qué diagnosticó inicialmente el equipo:** exceso de validaciones en un método y cadenas repetidas; véase la sección 14  
- **Qué aportó el agente:** localizó el hueco en reservas, explicó las 3 pruebas que fallaban y propuso 7 pruebas nuevas  
- **En qué coincidieron o discreparon ambos análisis:** _Pendiente: lo debe completar el equipo._  
- **Qué decisión humana fue más importante:** _Pendiente: lo debe completar el equipo._  
- **Qué cambio se realizó:** extracción de métodos y constantes, agrupación de parámetros y pruebas de los flujos principales  
- **Cómo se protegió frente a regresiones:** 134 pruebas sin fallos  
- **Qué cambió en Sonar / calidad:** la cobertura pasó del 62,1 % al 83,3 % comunicado por el equipo  
- **Qué Quality Profile y Quality Gate se utilizaron y cómo influyeron en el análisis:** pendiente de confirmar en Sonar  
- **Qué deuda queda pendiente:** capturas y datos de Sonar, `QUALITY_PLAN.md` y nombre de la carpeta `Nester`  

### Estado final

- [x] Problema real de calidad seleccionado y justificado.
- [ ] Diagnóstico humano realizado antes de usar IA.
- [x] Análisis agéntico documentado.
- [ ] Comparación humano–agente realizada.
- [x] Plan aprobado explícitamente.
- [ ] Cambio / refactorización revisado.
- [x] Pruebas de regresión ejecutadas.
- [x] Build completo correcto.
- [ ] Sonar ejecutado antes y después.
- [ ] Quality Profile identificado y reglas relevantes comprendidas.
- [ ] Quality Gate identificado e interpretado correctamente.
- [ ] Cualquier cambio de Quality Profile / Quality Gate está justificado.
- [ ] Resultado interpretado, no solo capturado.
- [ ] `QUALITY_PLAN.md` actualizado.
- [ ] Evidencias completadas.
- [ ] PR revisable / integrada según corresponda.

**Estado de esta intervención (22/12/2026):** la #139 está integrada y la #133 tiene la refactorización y las pruebas en su rama. Faltan las capturas y metadatos de Sonar, la comparación humano–agente, la actualización de `QUALITY_PLAN.md` y la PR de la #133. La sección 14 conserva el registro inicial de la #139.

### Resumen breve para defensa

**Problema seleccionado:** complejidad, literales duplicados y cobertura insuficiente.  
**Evidencia inicial:** complejidad 22 sobre 15 y 62,1 % de cobertura en código nuevo.  
**Diagnóstico humano:** validaciones concentradas en `createRentalRequest` y cadenas repetidas.  
**Qué propuso el agente:** corregir 3 pruebas y añadir 7 de reservas.  
**Qué aceptó / modificó / rechazó el equipo:** aceptó la propuesta; el renombrado de la carpeta quedó fuera.  
**Cambio realizado:** refactorización sin suprimir reglas y nuevas pruebas de comportamiento.  
**Regresión ejecutada:** 134 pruebas, 0 fallos.  
**Resultado Sonar antes/después:** 62,1 % → 83,3 % de cobertura, pendiente de captura.  
**Quality Profile / Quality Gate utilizados:** pendiente de confirmar.  
**Conclusión:** el código es más fácil de mantener y sus flujos principales están mejor protegidos; falta completar la evidencia de Sonar.

---

### Regla final

> **La IA puede analizar y proponer una intervención de mantenimiento, e incluso implementarla tras aprobación, pero no puede decidir por sí sola qué problema merece ser corregido ni validar su propio resultado.**
>
> **El equipo debe seleccionar, diagnosticar, comparar, aprobar, verificar y justificar la intervención con evidencias de regresión y calidad antes/después.**

## 14. Registro disponible — incidencias Critical compartidas

> **Registro histórico de la #139.** Describe el estado previo a su integración. Después se integró mediante las PR #142 y #145; las secciones 1 a 13 recogen el estado actual.

Este registro concreta la intervención vinculada a la refactorización de la issue [#116](https://github.com/Gabigez06/Nester/issues/116) y deja visibles las evidencias aún pendientes. El detalle de las incidencias, ubicaciones, diagnóstico y cambios está en [QUALITY_PLAN.md](../QUALITY_PLAN.md).

### Línea base Sonar

- **Evidencia recibida:** listado de incidencias pegado por el usuario; los elementos aparecen como `Code Smell`, severidad `Critical` y estado `Open`.
- **Fecha, rama y commit analizados:** no constan en el listado recibido.
- **Quality Profile, reglas/identificadores y Quality Gate:** no constan en el listado recibido.
- **Métricas globales, condiciones y estado del gate:** no recuperados.
- **Captura, enlace o exportación original:** no disponible en el repositorio ni adjunta a esta conversación.
- **Priorización:** todas las incidencias compartidas figuran como `Critical`; se aborda primero la complejidad cognitiva de `RentalRequestService.createRentalRequest` y después los literales duplicados en servicios y controladores. La regla y su identificador deben confirmarse con el análisis original.

### Diagnóstico y decisión humana

La complejidad de `createRentalRequest` procedía de reunir en un método las comprobaciones de identidad/rol, propiedad, habitación, modo de reserva, fechas, duplicidad, capacidad y disponibilidad. Las cadenas repetidas son claves de modelo/flash, destinos de redirección y mensajes de validación compartidos dentro de cada clase; su duplicación dificulta mantenerlos consistentes.

Se consideraron mantener el código sin cambio, suprimir las incidencias o reducir la complejidad mediante extracción. Se eligió declarar constantes privadas en las clases afectadas y extraer las validaciones en métodos privados. Se mantienen los textos, rutas, orden de las comprobaciones y reglas funcionales. El usuario aprobó la intervención antes de los cambios; no se modificaron reglas de Sonar.

### Cambios y regresión

- `RentalRequestService`: extracción de validaciones y constante para el mensaje de inmueble inexistente.
- `UserService`: constante para el mensaje de email obligatorio.
- `AccountSupportController`, `HomeController`, `PaymentController`, `PropertyController`, `RentalRequestController`, `UserController`, `UserNotificationController` y `WishlistController`: constantes para las claves y rutas repetidas indicadas por Sonar.
- No se añadieron ni modificaron pruebas. `.\mvnw.cmd clean verify` finalizó el 22/12/2026 con `BUILD SUCCESS`: 48 pruebas, 0 fallos, 0 errores y 0 omitidas. Surefire y JaCoCo generaron sus informes. Entre las regresiones relevantes están `RentalRequestConcurrencyIntegrationTest`, `PaymentServiceIntegrationTest`, `AccountFlowTest` y `PropertyServiceTest`.
- La ejecución se hizo en la rama `caracteristca/139-solucionar-problemas-marcados-por-sonar`, basada en `633c2b1` con cambios locales sin commit. El hash identifica el punto de partida; la ejecución se hizo sobre el árbol modificado y no es un commit de análisis Sonar.
- No se puede comparar la cobertura con una línea base de JaCoCo porque no se aportó el informe anterior de esta intervención.

### Comparación Sonar y trazabilidad

| Evidencia | Antes | Después |
|---|---|---|
| Incidencias Critical compartidas | Listado recibido; no se conservó captura/exportación ni metadatos del análisis | Pendiente de nuevo análisis autenticado |
| Complejidad cognitiva | 22, con umbral indicado de 15 | Pendiente de confirmar en Sonar |
| Literales duplicados | Conteos y ubicaciones indicados en `QUALITY_PLAN.md` | Pendiente de confirmar en Sonar |
| Quality Profile / Quality Gate | No recuperados | Deben mantenerse los mismos; no se han podido identificar aún |

La PR [#120](https://github.com/Gabigez06/Nester/pull/120) corresponde a la integración anterior de la issue #116. Los cambios de esta intervención están todavía en el árbol de trabajo y no tienen PR asociada. No se afirma que Sonar haya aceptado o resuelto las incidencias hasta disponer del análisis posterior. Para cerrar la evidencia faltan el análisis inicial (o la confirmación de que no puede recuperarse), el Quality Profile y Gate, y el análisis posterior autenticado con sus resultados.
