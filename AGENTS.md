# Project Instructions 
Este repositorio contiene un software de universidad para rentar apartamentos.

## Technology
- Java

### Skill: Software verification
Use when reviewing tests, Maven, Surefire
or JaCoCo.
1. Read issue and docs/testing/TESTS_PLAN.md
2. Inspect existing tests.
3. Interpret test/verify and reports.
4. Relate coverage to requirements.
5. Propose changes before editing.
6. Wait for human approval.
Never delete tests, weaken asserts or
chase coverage only.

### Skill: Functional change planning
Use before implementing a feature, bug fix or maintenance issue.
1. Read the issue, acceptance criteria and relevant project documentation.
2. Inspect the current branch and affected code before proposing a plan.
3. Identify affected layers, templates, configuration and documentation.
4. State assumptions, open questions and out-of-scope work.
5. Present a bounded implementation plan and wait for human review.
6. After approval, change only the agreed scope and summarize the diff.
7. Do not commit, push or merge unless explicitly requested.

### Skill: Persistence review
Use when reviewing or changing JPA entities, repositories or database behavior.
1. Read the issue and the current domain model.
2. Check entity fields, identifiers, nullability, relationships and cardinality.
3. Keep business rules in the service layer, not the repository or controller.
4. Check repository queries and how services use them.
5. Review the H2/JPA configuration and any effect on existing records.
6. Explain assumptions and propose changes before editing.
7. Wait for human approval.

### Skill: Merge conflict review
Use when resolving conflicts between branches.
1. Inspect both versions and the related commits.
2. Find callers, views and services that depend on each version.
3. Identify the behavior contributed by each branch.
4. Propose a combined result that preserves required behavior.
5. Remove all conflict markers and review the complete affected files.
6. Explain remaining integration work and verification needed.
7. Do not commit or merge without explicit authorization.

### Skill: Final project audit
Use when preparing a milestone or final delivery.
1. Review README, AGENTS.md, AI_USAGE.md, TESTS_PLAN.md and QUALITY_PLAN.md.
2. Check that documentation matches the current code and branch.
3. Review issues, pull requests, commits and milestone evidence for traceability.
4. Check for generated files, secrets and local-only configuration in the repository.
5. Report build, test and quality evidence only when it has actually been produced.
6. List known limitations and unresolved work.
7. Do not claim the project is ready for delivery until the team has reviewed the audit.

### Decisión de verificación — Hito 2
- No añadir ni modificar pruebas en esta iteración.
- Las pruebas actuales cubren la regla de fechas: la salida debe ser posterior a la entrada.
- El método relevante alcanza el 100 % de cobertura de instrucciones y ramas, y las pruebas detectan el defecto deliberado.
- Maven, Surefire y JaCoCo no muestran incidencias bloqueantes.
- `findByPropertyId(Long)` queda como posible necesidad de verificación futura. Si se aborda, considerar casos de disponibilidad existente y de ausencia, según el contrato.
- No perseguir un porcentaje de cobertura mayor sin un requisito explícito.

## Architecture
Java + Spring Boot + Maven, capas domain/repository/service/web.
Html usa styles.css para los html, y si consideras cambiar el styles.css dilo.

## Develoment Process


## Restrictions
- No hagas cambios directamente sin que lo revisemos
- Antes de crear, editar o borrar cualquier archivo, muestra la propuesta y pide mi aprobación. Espera a que diga «sí, aplícalo». Una petición como «arréglalo» o «documéntalo» autoriza a preparar la propuesta. Pide también aprobación antes de ejecutar git add, git commit o git push.

### Skill: Software quality analysis
Use when reviewing SonarQube results, quality issues or technical debt.
1. Read docs/QUALITY_PLAN.md.
2. Inspect issue, rule and affected code.
3. Explain why the issue appears.
4. Evaluate its real impact.
5. Relate it to quality objectives and debt.
6. Propose alternative treatments.
7. Identify risks and regression tests.
8. Recommend an action.
9. Wait for human approval.
