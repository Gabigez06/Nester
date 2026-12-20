# Nester

Plataforma web para publicar, buscar y alquilar alojamientos. El proyecto se desarrolla en el laboratorio de Ingeniería del Software II (curso 2026–2027) mediante iteraciones y trabajo asociado a issues.

## Funcionalidades

La aplicación reúne flujos de registro e inicio de sesión, publicación y búsqueda de inmuebles, solicitudes y reservas de alquiler, pagos simulados, notificaciones y lista de deseos. La documentación técnica describe cada bloque con más detalle y relaciona las funcionalidades con sus issues.

## Tecnologías

- Java 17 y Spring Boot.
- Spring MVC y Thymeleaf para la aplicación web.
- Spring Data JPA y H2 para la persistencia configurada en el proyecto.
- Maven y Maven Wrapper para construir y ejecutar la aplicación.

## Ejecución

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

En Linux o macOS:

```bash
./mvnw spring-boot:run
```

Para ejecutar las pruebas automatizadas:

```powershell
.\mvnw.cmd test
```

## Documentación

- [Documentación técnica](docs/technical/README.md): arquitectura, componentes y funcionalidades relacionadas con las issues.
- [Plan de pruebas](docs/testing/TESTS_PLAN.md): estrategia, casos y evidencia de pruebas.
- [Plan de calidad](QUALITY_PLAN.md): objetivos, problemas conocidos, deuda y seguimiento de calidad.
- [Registro de uso de IA](AI_USAGE.md).

## Desarrollo

Los cambios se organizan mediante issues y ramas, y se integran mediante Pull Request con revisión. Consulta `AGENTS.md` para las instrucciones de trabajo del repositorio.
