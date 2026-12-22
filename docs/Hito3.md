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

- **Equipo / empresa:** Nester.
- **Integrantes:** Gabriel Gutiérrez González, Gabriel Moreno Navarro, Guillermo Risueño da Silva, Adrián Calatayud García y Pablo García Puebla.
- **Repositorio:** [Gabigez06/Nester](https://github.com/Gabigez06/Nester).
- **Rama de trabajo:** `caracteristca/139-solucionar-problemas-marcados-por-sonar` (nombre consignado en la evidencia disponible).
- **Commit / versión de partida:** `633c2b1`; el análisis se ejecutó sobre ese punto con cambios locales sin commit.
- **Problema de calidad / deuda / issue seleccionada:** incidencias Critical compartidas de complejidad cognitiva y literales duplicados, intervención #139.
- **Regla Sonar, métrica o referencia asociada, si procede:** complejidad cognitiva informada de 22, con límite 15; identificador de regla no disponible.
- **Quality Profile activo:** No consta en la evidencia disponible.
- **Quality Gate de la rama intervenida:** No consta. El panel reciente de `main` sí muestra `Passed`.
- **Responsable principal del Hito 3:** No consta.
- **Fecha de actualización de esta ficha:** 22/12/2026.
- **Participantes y contribución de cada uno:** El equipo aportó y priorizó la lista de incidencias; Codex analizó y aplicó la intervención tras aprobación humana. No hay un desglose individual por persona.

---

## 2. Punto de partida y selección del objetivo

> Completar antes de pedir al agente una propuesta de intervención.

### Evidencia de partida

- **Referencia en `QUALITY_PLAN.md`:** sección 11, intervención SonarQube para AI-03.
- **Línea base Sonar utilizada:** listado de incidencias compartido por el equipo; no se aportó exportación ni captura original.
- **Fecha del análisis de la línea base de la intervención:** No consta. El panel de Sonar de `main` aportado el 22/12/2026 indicaba que su último análisis había terminado 33 minutos antes; no se facilitó la hora exacta.
- **Rama / commit analizado:** La línea base de la intervención no consta; el árbol intervenido se basó en `633c2b1`. El panel reciente aportado corresponde a `main`, sin hash de commit.
- **Quality Profile activo:** No recuperado.
- **Reglas relevantes del Quality Profile relacionadas con el problema seleccionado:** no se conoce el identificador de regla ni el perfil activo.
- **Quality Gate aplicado:** El panel reciente de `main` muestra el Quality Gate como `Passed`; no se proporcionó el nombre del gate.
- **Estado del Quality Gate:** `Passed` en el análisis reciente de `main`. No consta el estado de la línea base original de la intervención.
- **Condición(es) del Quality Gate relevantes para el análisis, si procede:** el panel muestra cobertura 83,3 % (requisito ≥75,0 %) y duplicaciones 0,0 % (requisito ≤3,0 %). La vista exacta de código a la que corresponden esos valores no queda clara en el texto compartido.
- **Métrica, issue o deuda relevante:** complejidad cognitiva 22 (umbral informado 15) y repetición de literales en servicios/controladores; issue #139.
- **Archivo / componente afectado:** `RentalRequestService` y los controladores y servicios enumerados en `QUALITY_PLAN.md`, sección 11.

### Motivo de selección

- **Qué problema se observa:** `createRentalRequest` concentraba validaciones distintas y tenía complejidad 22; varias claves, rutas y mensajes estaban repetidos.
- **Por qué es relevante para el producto:** dificulta seguir las validaciones de alquiler y mantener coherentes rutas, claves y mensajes.
- **Por qué se prioriza ahora:** las incidencias compartidas estaban marcadas Critical y el Hito 3 trata mantenimiento de calidad.
- **Qué impacto puede tener si no se trata:** mayor coste de mantenimiento y más dificultad para revisar cambios sin alterar el comportamiento.
- **Por qué su alcance es adecuado para el Hito 3:** permite extraer validaciones y centralizar literales sin cambiar reglas funcionales ni ampliar el producto.

### Comprensión de Quality Profile y Quality Gate

> El equipo debe identificar y comprender la configuración de calidad que se está aplicando al proyecto. No es obligatorio modificar el Quality Profile ni el Quality Gate, pero sí saber interpretar su función y justificar cualquier cambio realizado.

- **Quality Profile activo:** No consta en la evidencia disponible.
- **Lenguaje(s) al que se aplica:** Java (según el proyecto); perfil Sonar concreto no recuperado.
- **Reglas relevantes activas para el problema seleccionado:** La lista informa complejidad cognitiva 22 frente a un límite 15 y duplicación de literales; no incluye identificadores de regla.
- **¿Se ha revisado alguna regla concreta del perfil?:** No; no se dispone del identificador de regla ni del perfil.
- **Regla(s) revisada(s) y motivo:** No se pudo identificar una regla concreta porque faltan el identificador y el Quality Profile.
- **Quality Gate aplicado:** el panel reciente de `main` muestra `Passed`; no se identifica el gate de la rama intervenida.
- **Condición(es) principales del Quality Gate:** el panel de `main` muestra cobertura 83,3 % (≥75,0 %) y duplicaciones 0,0 % (≤3,0 %); no se identifican las condiciones de la rama intervenida.
- **Estado del Quality Gate en la línea base:** No disponible.
- **¿Qué condición ha fallado, si procede?:** No se puede determinar.
- **Interpretación del equipo:** el listado orientó el mantenimiento; el build local verifica regresión, pero no sustituye un resultado de Sonar. El resultado reciente de `main` aporta estado global del gate, pero no demuestra por sí solo el cierre de las incidencias de la intervención.
- **¿Se ha modificado el Quality Profile o el Quality Gate?:** No; la intervención documentada no modificó reglas de Sonar.
- **Si se ha modificado, qué se ha cambiado y por qué:** No aplica.

> **Recordatorio:** el **Quality Profile** define qué reglas se aplican al análisis; el **Quality Gate** define qué condiciones debe cumplir el resultado para considerarse aceptable. No deben modificarse únicamente para “obtener verde”.

### Comprobación de que es un buen candidato

- [x] Está respaldado por una evidencia real de calidad (lista compartida por el equipo, sin exportación original).
- [x] La causa puede localizarse y comprenderse.
- [x] El cambio previsto tiene un alcance acotado.
- [x] No exige añadir funcionalidad innecesaria.
- [x] Requiere una decisión técnica justificable.
- [x] Su efecto puede comprobarse mediante pruebas de regresión.
- [ ] Permite comparar evidencia de calidad antes/después.

---

## 3. Diagnóstico humano previo

> Esta sección debe completarse **antes de solicitar el análisis del agente**.

### Comprensión del problema

- **Qué significa la issue / métrica / deuda:** el flujo concentra demasiadas decisiones locales y hay valores de texto repetidos.
- **Causa probable:** validaciones y textos se incorporaron en varios puntos del flujo sin extracción/constantes.
- **Código o responsabilidades implicadas:** creación y validación de alquiler en `RentalRequestService`; claves, rutas y mensajes en controladores y `UserService`.
- **Comportamiento funcional que debe conservarse:** textos, rutas, orden de comprobaciones y reglas del flujo de alquiler.
- **Riesgo técnico actual:** cambios posteriores pueden omitir una condición o actualizar de forma inconsistente un literal duplicado.
- **Impacto estimado en mantenibilidad / fiabilidad / seguridad / otro:** mantenibilidad y riesgo de regresión; no se documenta impacto de seguridad.

### Alternativas consideradas por el equipo

| Alternativa | Ventajas | Inconvenientes / riesgos | Verificación necesaria |
|---|---|---|---|
| Mantener el código | Sin riesgo de regresión inmediato | Conserva complejidad y duplicación | Regresión existente y seguimiento de deuda |
| Suprimir incidencias o cambiar reglas de Sonar | Reduce alertas reportadas | Oculta el problema y no mejora el código | No aceptada |
| Extraer validaciones y definir constantes | Reduce complejidad local y duplicación manteniendo contratos | Requiere comprobar el flujo completo | `clean verify` y revisión del diff |

### Propuesta humana inicial

1. Extraer de `createRentalRequest` las validaciones para hacer explícito cada paso.
2. Definir constantes locales para claves, mensajes y destinos repetidos en las clases afectadas.
3. Mantener el comportamiento y ejecutar la regresión Maven existente; dejar la comparación Sonar pendiente hasta recuperar acceso y metadatos.

**Alternativa preferida inicialmente:** extracción de validaciones y constantes privadas, sin cambiar reglas ni textos.

**Justificación:** reduce la complejidad y duplicación indicadas sin suprimir reglas ni ampliar el alcance funcional.

---

## 4. Contexto proporcionado al agente

- [ ] Repositorio abierto.
- [ ] Rama correcta.
- [ ] `AGENTS.md` y skills aplicables.
- [x] `QUALITY_PLAN.md`.
- [x] Evidencia compartida de incidencias / issue / métrica seleccionada (sin informe Sonar original).
- [ ] Quality Profile activo y reglas relevantes.
- [ ] Quality Gate aplicado y condición(es) relevantes.
- [x] Código afectado y contexto necesario.
- [x] Pruebas existentes relacionadas.
- [x] Diagnóstico humano documentado en `QUALITY_PLAN.md`.

**Herramienta / agente:** Codex.
**Entorno:** repositorio Java/Spring Boot, Maven, H2; ejecución documentada en PowerShell.
**Modelo, si procede:** No registrado.

### Prompt principal

```text
No se conservó el prompt literal. La solicitud resumida fue analizar y reducir las incidencias de complejidad cognitiva y literales duplicados, proponer la intervención antes de editar y conservar el comportamiento funcional.
```

> El prompt debe pedir análisis y alternativas antes de modificar archivos, y debe exigir aprobación humana previa a cualquier implementación.

---

## 5. Análisis y propuesta del agente

### Interpretación del problema

- **Qué regla / problema identifica:** complejidad 22 y literales repetidos de rutas, claves y mensajes.
- **Por qué aparece según el agente:** validaciones reunidas en un método y textos repetidos entre ramas de cada clase.
- **Impacto real que atribuye:** mayor coste de seguimiento y mantenimiento; no cambia por sí solo la funcionalidad observada.
- **Relación con el contexto del proyecto:** afecta validaciones de alquiler y consistencia de controladores/servicios Spring.
- **Relación con `QUALITY_PLAN.md`:** intervención descrita en su sección 11.
- **Relación con el Quality Profile y las reglas activas:** no verificable; faltan perfil e identificadores de regla.
- **Relación con el Quality Gate, si procede:** no verificable; faltan configuración y resultado del gate.

### Alternativas propuestas

| Alternativa propuesta por el agente | Ventajas | Riesgos / inconvenientes | Pruebas sugeridas |
|---|---|---|---|
| Mantener sin cambios | Preserva el comportamiento existente | Mantiene los problemas señalados | Ejecutar regresión si se posterga |
| Suprimir las incidencias | Reduce alertas reportadas | Oculta el problema sin tratar la causa | Rechazada |
| Extraer validaciones y constantes | Reduce complejidad y repetición | Puede introducir regresiones si altera orden/valores | Revisar diff y ejecutar `clean verify` |

### Recomendación del agente

- **Opción recomendada:** extracción de validaciones y constantes privadas.
- **Justificación:** reduce complejidad y repetición manteniendo valores y reglas.
- **Archivos que propone modificar:** `RentalRequestService`, `UserService` y los controladores enumerados en `QUALITY_PLAN.md`, sección 11.
- **Pruebas / regresión que propone ejecutar:** suite Maven existente, con atención a alquileres, pagos, cuentas, notificaciones y propiedades.

---

## 6. Comparación humano–agente y decisión aprobada

### Comparación de los análisis

| Aspecto | Diagnóstico humano | Análisis del agente | Coincidencia / diferencia |
|---|---|---|---|
| Causa | Validaciones concentradas y textos repetidos | Extracción y constantes | Coincidencia según el registro de la intervención |
| Impacto | Mantenibilidad y riesgo de incoherencias | Sin cambio funcional previsto | Coincidencia |
| Alternativas | Mantener, suprimir o refactorizar | Refactorizar | Coincidencia; se rechazó suprimir |
| Riesgos | Alterar el orden o comportamiento | Preservar rutas, textos y orden | Coincidencia con la decisión documentada |
| Verificación | Regresión Maven | `clean verify`; Sonar posterior pendiente | Parcial; falta evidencia Sonar |

### Revisión humana de la propuesta

- [x] Coincidimos con la propuesta del agente.
- [ ] La modificamos antes de implementarla.
- [ ] La rechazamos y elegimos otra alternativa.
- [ ] Decidimos no intervenir y justificamos la deuda / posposición.

**Qué se acepta:** constantes privadas para literales repetidos y extracción de validaciones, conservando el comportamiento.

**Qué se modifica o rechaza:** no se suprimen incidencias ni se cambian reglas Sonar; no se añadieron pruebas nuevas.

**Justificación de la decisión:** corregir la causa de mantenibilidad sin alterar reglas funcionales.

### Plan final aprobado

1. Extraer validaciones de `RentalRequestService.createRentalRequest`.
2. Centralizar literales repetidos mediante constantes privadas por clase.
3. Ejecutar regresión Maven sobre la suite existente y revisar diff.
4. Dejar Sonar antes/después pendiente hasta disponer de autenticación y datos de perfil/gate.

### Límites de la intervención

- **Qué archivos / componentes se pueden modificar:** `RentalRequestService`, `UserService` y los controladores enumerados en `QUALITY_PLAN.md`, sección 11.
- **Qué queda fuera de alcance:** reglas de negocio, textos observables, configuración Sonar y pruebas.
- **Qué comportamiento debe permanecer inalterado:** orden de comprobaciones, mensajes, rutas y resultados funcionales.
- **Qué comprobaciones son obligatorias antes de integrar:** `clean verify`, revisión del diff y análisis Sonar autenticado antes de declarar resueltas las incidencias.

---

## 7. Implementación o refactorización supervisada

### Tipo de mantenimiento

- [ ] Preventivo.
- [ ] Perfectivo.
- [x] Refactorización orientada a calidad interna.
- [x] Resolución de deuda técnica documentada.
- [ ] Otro:

### Cambios realizados

| Archivo / componente | Cambio realizado | Motivo |
|---|---|---|
| `RentalRequestService` | Se extrajeron validaciones de creación de solicitudes | Reducir complejidad cognitiva manteniendo orden y reglas |
| `UserService` y controladores listados en `QUALITY_PLAN.md` §11 | Se definieron constantes privadas para literales repetidos | Mantener claves, mensajes y rutas coherentes |
| `QUALITY_PLAN.md` | Se registró diagnóstico, decisión, regresión y limitaciones Sonar | Trazabilidad de AI-03 |

### Revisión del diff

- [x] El cambio corresponde al problema seleccionado.
- [x] No se ha ampliado innecesariamente el alcance.
- [x] No se ha añadido funcionalidad no solicitada.
- [x] El comportamiento observable esperado se mantiene según el diff y la regresión reportada.
- [x] El equipo comprende el cambio realizado, según la decisión documentada.
- [x] No se han eliminado tests para facilitar el cambio.
- [x] No se han debilitado aserciones o requisitos.
- [x] No se han ocultado o suprimido issues solo para mejorar métricas.
- [x] No se reportan archivos generados, temporales o ajenos en la intervención.

### Problemas o ajustes durante la implementación

| Problema detectado | Decisión / corrección |
|---|---|
| No se conservó el prompt literal ni la exportación original de Sonar. | Se documentan los resúmenes y se dejan explícitamente pendientes las comparaciones que requieren esas evidencias. |
| No hay resultado Sonar posterior comparable para la rama intervenida. | Se registra el panel de `main` por separado y no se declaran resueltas las incidencias concretas de la intervención. |

---

## 8. Pruebas de regresión y verificación

### Riesgo de regresión identificado

- **Qué podría romperse con la intervención:** orden de validación, mensajes, rutas o comportamiento de solicitudes.
- **Qué comportamiento debe protegerse:** flujos de alquiler, pago y acceso que dependen de las claves/rutas refactorizadas.

### Pruebas existentes reutilizadas

- `RentalRequestConcurrencyIntegrationTest`, `PaymentServiceIntegrationTest`, `PropertyServiceTest` y `AccountFlowTest`.
- Suite completa existente y casos de regresión de servicios/controladores; no se añadieron pruebas para esta intervención.

### Pruebas añadidas o modificadas

| Prueba | Qué protege | Motivo |
|---|---|---|
| No se añadieron ni modificaron pruebas | — | El alcance de la intervención fue una refactorización interna; se reutilizó la suite existente. |

### Ejecución reproducible

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

- **Resultado de tests:** `BUILD SUCCESS`.
- **Resultado del build:** `BUILD SUCCESS`.
- **Número de tests, si procede:** 48; 0 fallos, 0 errores y 0 omitidas.
- **Fallos / errores:** ninguno en la ejecución de la intervención reportada.
- **Observaciones:** esta evidencia corresponde al árbol de la rama y commit descritos en la sección 14; la ejecución no demuestra estado de Sonar.

### Evidencia de no regresión

- **Caso funcional relevante comprobado:** creación de solicitudes, concurrencia, pagos y flujos de cuentas.
- **Resultado esperado:** la suite existente conserva sus resultados con la refactorización.
- **Resultado obtenido:** 48 pruebas pasaron en `clean verify`.
- **Qué demuestra:** no se detectó regresión en esa ejecución; no demuestra que Sonar haya eliminado las incidencias.

---

## 9. Nuevo análisis de calidad y comparación antes/después

### Ejecución de Sonar

```powershell
.\mvnw.cmd clean verify sonar:sonar
```

### Comparación

| Indicador | Antes | Después | Interpretación |
|---|---:|---:|---|
| Issue / regla seleccionada | #139; lista compartida como Critical | Panel reciente de `main`: 0 new issues; no hay desglose por las incidencias seleccionadas | El dato de `main` no confirma el estado de las incidencias en la rama intervenida |
| Complejidad cognitiva / deuda | 22, umbral informado 15 | Sin valor específico de `createRentalRequest` en el panel compartido | No se puede comparar la métrica seleccionada |
| Cobertura | No hay línea base comparable | 83,3 % (requisito ≥75,0 %), según el panel | No consta en el texto si corresponde a código nuevo o global ni es la misma rama |
| Duplicación | Literales repetidos reportados | 0,0 % (requisito ≤3,0 %), según el panel | Métrica global/nueva no identificable; no confirma los literales concretos de la intervención |
| Quality Profile | No recuperado | Nombre no facilitado | No verificable si es el mismo |
| Quality Gate | No recuperado para la línea base | `Passed` en `main` | No equivale a una comparación del gate en la rama intervenida |
| Condición(es) relevantes del Quality Gate | No recuperadas | Cobertura y duplicación cumplen los valores mostrados | Contexto de código nuevo/global no aclarado |
| Otros datos del panel | No disponibles | Versión 1.0.0; 6,7k líneas de código; 0 issues nuevos, 0 accepted issues y 0 Security Hotspots | El panel indica warnings; el detalle no fue proporcionado |

### Consistencia de la comparación

- **¿Se ha utilizado el mismo Quality Profile antes y después?:** No se puede verificar; no consta el nombre del perfil.
- **¿Se ha utilizado el mismo Quality Gate antes y después?:** No se puede verificar; el panel reciente de `main` solo informa `Passed`.
- **Si alguno ha cambiado, justificar el motivo y explicar cómo afecta a la comparación:** No consta que se modificaran. La rama reciente y la falta de metadatos impiden una comparación equivalente.

### Resultado sobre el problema seleccionado

- [ ] Resuelto.
- [x] Mejorado parcialmente (el cambio se implementó y pasó regresión; falta confirmación Sonar).
- [ ] Se mantiene, pero la decisión queda justificada.
- [ ] Ha aparecido un efecto no esperado que requiere revisión.

**Interpretación del cambio:** se aplicó la refactorización y pasó la suite de regresión reportada. Hay un análisis reciente de `main` con Quality Gate `Passed`, pero no incluye un resultado específico de las incidencias de la rama intervenida.

**¿La mejora de la métrica corresponde realmente a una mejora del código?:** Parcial; el cambio reduce complejidad estructural y repetición según la refactorización, pero el panel de `main` no permite atribuir los valores a esta intervención.

**Justificación:** la interpretación combina los cambios registrados y el build con el panel actual de `main`; no atribuye a la intervención métricas que no se midieron en la misma rama.

> La comparación debe hacerse sobre el mismo proyecto y un contexto equivalente. Si cambia la rama, el commit, el alcance analizado o cualquier condición relevante, debe explicarse.

---

## 10. Actualización de documentación y deuda técnica

### `docs/quality/QUALITY_PLAN.md`

- [x] Se ha actualizado la incidencia / deuda seleccionada en `QUALITY_PLAN.md` §11.
- [x] Se ha registrado la decisión adoptada.
- [ ] Se ha añadido la evidencia antes/después de Sonar; queda pendiente.
- [ ] Se ha registrado el Quality Profile y Quality Gate utilizados cuando sean relevantes.
- [x] Se ha indicado fecha y punto de partida disponibles en `QUALITY_PLAN.md` §11; el commit final de intervención no consta.
- [ ] Se han actualizado responsables o acciones, si procede.

### Deuda pendiente

- **Qué queda pendiente después del Hito 3:** obtener un análisis comparable de la rama intervenida, confirmar el perfil y las reglas, aclarar los warnings y enlazar la PR. El panel reciente de `main` aporta un Quality Gate aprobado y métricas que no se pueden atribuir a esta intervención.
- **Qué se acepta conscientemente:** se registra el panel de `main` como evidencia reciente del proyecto, pero no como prueba de que Sonar haya cerrado las incidencias de la #139.
- **Motivo:** faltan los metadatos de línea base y un análisis posterior en la misma rama/commit; tampoco se facilitó el detalle de los warnings.
- **Prioridad futura:** alta, según `QUALITY_PLAN.md`.

---

## 11. Evidencias

| Evidencia | Captura / enlace |
|---|---|
| Línea base Sonar / evidencia inicial | Listado compartido y limitaciones descritas en §14 y `QUALITY_PLAN.md` §11; falta captura/exportación. |
| Quality Profile y reglas relevantes | Nombre del perfil y reglas concretas no facilitados; ver §14. |
| Quality Gate y condiciones relevantes | Panel de `main` reciente: `Passed`; cobertura y duplicación mostradas dentro de sus requisitos. No es una comparación de la rama intervenida; ver §14. |
| Problema / issue / deuda seleccionada | Issue #139; complejidad 22 (umbral informado 15) y literales duplicados. |
| Diagnóstico humano previo | `QUALITY_PLAN.md` §11 y §14 de esta ficha. |
| Prompt y análisis del agente | El prompt literal no se conservó; análisis resumido en §5 y §14. |
| Comparación humano–agente | Comparación resumida en §6; no se conservó un registro literal previo del intercambio. |
| Plan final aprobado | Decisión y alcance descritos en §6 y §14. |
| Diff / refactorización realizada | Archivos/componentes enumerados en `QUALITY_PLAN.md` §11. |
| Pruebas de regresión | Suites y resultado documentados en §8 y `TESTS_PLAN.md` §10.1. |
| `clean verify` correcto | 48 pruebas, 0 fallos/errores/omitidas en la ejecución de la intervención reportada. |
| Sonar antes/después | Se recibieron métricas recientes de `main`; falta una comparación equivalente de la rama intervenida. |
| `QUALITY_PLAN.md` actualizado | Sí, sección 11. |
| Pull Request / revisión | PR específica de esta intervención no consta; integración/revisión pendiente. |

---

## 12. Pull Request, integración y revisión

- **PR:** No consta una PR específica para la intervención #139.
- **Issue / deuda vinculada:** incidencias compartidas de Sonar documentadas en `QUALITY_PLAN.md` §11 (relacionadas con #116).
- **Rama origen:** `caracteristca/139-solucionar-problemas-marcados-por-sonar` (según evidencia disponible).
- **Rama destino:** No consta.
- **Revisor/a:** No consta.
- **Estado:** Sin PR registrada en las fuentes disponibles.

### Revisión de la PR

- [ ] El problema de calidad está claramente identificado.
- [ ] La intervención está justificada.
- [ ] El alcance es correcto.
- [ ] El diff es comprensible y acotado.
- [ ] Las pruebas de regresión son suficientes.
- [ ] Build y tests son correctos.
- [ ] Existe evidencia Sonar antes/después.
- [ ] El Quality Profile y Quality Gate utilizados están identificados y comprendidos.
- [ ] Cualquier cambio de Quality Profile / Quality Gate está justificado y no busca únicamente mejorar métricas.
- [ ] La documentación afectada está actualizada.
- [ ] El uso de IA está declarado.
- [ ] Las decisiones humanas relevantes son trazables.

### Observaciones del revisor

- Pendientes revisión de PR y evidencia autenticada de Sonar antes/después.

---

## 13. Conclusión y defensa

### Conclusión

- **Problema de calidad seleccionado:** complejidad cognitiva en `createRentalRequest` y literales duplicados, #139.
- **Por qué se priorizó:** incidencias compartidas marcadas Critical y relevantes para mantenibilidad.
- **Qué diagnosticó inicialmente el equipo:** se concentraban validaciones y se repetían claves/rutas/mensajes.
- **Qué aportó el agente:** propuesta de extraer validaciones y definir constantes sin cambiar comportamiento.
- **En qué coincidieron o discreparon ambos análisis:** coincidieron en causa y tratamiento; no se registra discrepancia concreta.
- **Qué decisión humana fue más importante:** aprobar una intervención acotada y no suprimir reglas Sonar.
- **Qué cambio se realizó:** extracción de validaciones y constantes privadas en los servicios/controladores indicados.
- **Cómo se protegió frente a regresiones:** `clean verify` reportado con 48 pruebas correctas.
- **Qué cambió en Sonar / calidad:** el panel reciente de `main` indica Quality Gate `Passed`, cobertura 83,3 %, duplicación 0,0 %, 0 issues nuevos y 0 Security Hotspots; no permite atribuir esos resultados a la intervención.
- **Qué Quality Profile y Quality Gate se utilizaron y cómo influyeron en el análisis:** el estado `Passed` del Quality Gate de `main` consta, pero no su nombre; el Quality Profile no se facilitó. No hay comparación equivalente de la rama intervenida.
- **Qué deuda queda pendiente:** confirmar perfil, reglas y warnings; obtener el análisis comparable de la rama intervenida y completar la PR.

### Estado final

- [x] Problema real de calidad seleccionado y justificado.
- [x] Diagnóstico humano realizado antes de usar IA (registrado en `QUALITY_PLAN.md`).
- [x] Análisis agéntico documentado mediante resumen; prompt literal no conservado.
- [x] Comparación humano–agente resumida; sin diferencias específicas registradas.
- [x] Plan aprobado explícitamente según el registro de la intervención.
- [x] Cambio / refactorización revisado.
- [x] Pruebas de regresión ejecutadas.
- [x] Build completo correcto en la ejecución documentada.
- [ ] Sonar ejecutado antes y después.
- [ ] Quality Profile identificado y reglas relevantes comprendidas.
- [ ] Quality Gate identificado e interpretado correctamente.
- [ ] Cualquier cambio de Quality Profile / Quality Gate está justificado.
- [ ] Resultado interpretado, no solo capturado.
- [ ] `QUALITY_PLAN.md` actualizado.
- [ ] Evidencias completadas.
- [ ] PR revisable / integrada según corresponda.

**Estado de esta intervención (22/12/2026):** se completaron la regresión Maven y la actualización de `QUALITY_PLAN.md`. Se recibió además el estado y varias métricas de un análisis reciente de `main`; siguen pendientes la comparación Sonar de la rama intervenida, el nombre del perfil, el detalle de warnings y la PR. Las limitaciones están detalladas en la sección 14.

### Resumen breve para defensa

**Problema seleccionado:** Complejidad cognitiva 22 (umbral informado 15) en `RentalRequestService.createRentalRequest` y literales duplicados, intervención #139.
**Evidencia inicial:** listado de incidencias Critical compartido por el equipo; además, panel reciente de `main` del 22/12/2026 con Quality Gate `Passed`, sin exportación ni metadatos completos.
**Diagnóstico humano:** validaciones concentradas y textos repetidos que elevan el coste de mantenimiento.
**Qué propuso el agente:** extraer validaciones y definir constantes privadas conservando el comportamiento.
**Qué aceptó / modificó / rechazó el equipo:** aceptó la refactorización; rechazó suprimir incidencias o cambiar reglas Sonar.
**Cambio realizado:** extracción de validaciones en `RentalRequestService` y constantes privadas en `UserService` y controladores afectados.
**Regresión ejecutada:** `clean verify`: 48 pruebas, 0 fallos, 0 errores y 0 omitidas.
**Resultado Sonar antes/después:** el panel reciente de `main` muestra 0 issues nuevos, 83,3 % de cobertura y 0,0 % de duplicación; falta comparación equivalente de la rama intervenida y estado específico de las incidencias seleccionadas.
**Quality Profile / Quality Gate utilizados:** perfil no facilitado; el panel de `main` informa Quality Gate `Passed`, sin nombre.
**Conclusión:** mejora de mantenibilidad implementada y regresión correcta en la ejecución registrada; el dashboard de `main` aporta contexto favorable, pero no cierra por sí solo la trazabilidad Sonar de la #139.

---

### Regla final

> **La IA puede analizar y proponer una intervención de mantenimiento, e incluso implementarla tras aprobación, pero no puede decidir por sí sola qué problema merece ser corregido ni validar su propio resultado.**
>
> **El equipo debe seleccionar, diagnosticar, comparar, aprobar, verificar y justificar la intervención con evidencias de regresión y calidad antes/después.**

## 14. Registro disponible — incidencias Critical compartidas

Este registro concreta la intervención vinculada a la refactorización de la issue [#116](https://github.com/Gabigez06/Nester/issues/116) y deja visibles las evidencias aún pendientes. El detalle de las incidencias, ubicaciones, diagnóstico y cambios está en [QUALITY_PLAN.md](../QUALITY_PLAN.md).

### Línea base de la intervención

- **Evidencia recibida:** listado de incidencias pegado por el usuario; los elementos aparecen como `Code Smell`, severidad `Critical` y estado `Open`.
- **Fecha, rama y commit analizados:** no constan en el listado recibido.
- **Quality Profile, reglas/identificadores y Quality Gate:** no constan en el listado recibido.
- **Métricas globales, condiciones y estado del gate de aquella línea base:** no recuperados.
- **Captura, enlace o exportación original:** no disponible en el repositorio ni adjunta a esta conversación.
- **Priorización:** todas las incidencias compartidas figuran como `Critical`; se aborda primero la complejidad cognitiva de `RentalRequestService.createRentalRequest` y después los literales duplicados en servicios y controladores. La regla y su identificador deben confirmarse con el análisis original.

### Datos del panel de Sonar compartidos el 22/12/2026

- **Rama y versión mostradas:** `main`, versión `1.0.0`; el panel indica 6,7k líneas de código.
- **Antigüedad del análisis al compartir los datos:** el panel decía “Last analysis 33 minutes ago”; no se facilitó la hora exacta.
- **Quality Gate:** `Passed`. El panel también avisa que el último análisis tiene warnings; no se compartió el detalle.
- **Código nuevo:** el panel indica que la vista de New Code cubre el periodo desde el 22/11/2026. Muestra 0 issues nuevos (requisito 0) y 0 accepted issues.
- **Cobertura y duplicación mostradas:** cobertura 83,3 % (requisito ≥75,0 %) y duplicación 0,0 % (requisito ≤3,0 %). El texto copiado incluye “On 2k New Lines to cover” junto a cobertura y “On 9.4k New Lines” junto a duplicación, pero no conserva con claridad el contexto de la vista `New Code` / `Overall Code` para cada cifra.
- **Security Hotspots:** 0.
- **Límite de interpretación:** estas métricas corresponden al panel de `main`; no incluyen el hash del análisis ni el estado de cada incidencia de complejidad/literales de la rama intervenida. Por tanto, no sustituyen una comparación Sonar antes/después sobre contexto equivalente.
- **Quality Profile:** el nombre no aparece en los datos compartidos.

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
| Incidencias Critical compartidas | Listado recibido; no se conservó captura/exportación ni metadatos del análisis | Panel reciente de `main`: 0 issues nuevos; estado de las incidencias concretas no informado |
| Complejidad cognitiva | 22, con umbral indicado de 15 | Sin medida específica de `createRentalRequest` en el panel recibido |
| Literales duplicados | Conteos y ubicaciones indicados en `QUALITY_PLAN.md` | Panel de `main`: 0,0 % de duplicación; no confirma las incidencias concretas ni la rama intervenida |
| Quality Profile / Quality Gate | Profile y estado del gate de línea base no recuperados | `main`: gate `Passed`; el nombre del gate y el Quality Profile no se facilitaron |

La PR [#120](https://github.com/Gabigez06/Nester/pull/120) corresponde a la integración anterior de la issue #116. Los cambios de esta intervención están todavía en el árbol de trabajo y no tienen PR asociada. El `Passed` de `main` es evidencia del estado del gate de esa rama, no prueba de que Sonar haya aceptado o resuelto las incidencias de la intervención. Para completar la comparación faltan el perfil y los identificadores de reglas, el detalle de warnings y un análisis de la rama intervenida que permita revisar esas incidencias.
