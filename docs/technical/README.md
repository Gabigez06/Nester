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

La configuración actual está en `src/main/resources/application.properties`:

- Base H2 en memoria: `jdbc:h2:mem:rentaldb;DB_CLOSE_ON_EXIT=FALSE`.
- `spring.jpa.hibernate.ddl-auto=update`.
- Consola H2 habilitada.

Los datos en memoria se pierden al cerrar la aplicación. La configuración actual no debe presentarse como configuración de producción.

La consola H2 se configura para desarrollo. No introducir credenciales reales ni datos personales en ejemplos o registros.

## Seguridad actual

`SecurityConfig` deja que Spring Security permita las peticiones (`anyRequest().permitAll()`). El acceso a operaciones como publicar propiedades o gestionar alquileres se comprueba actualmente en los controladores mediante la sesión y el rol del usuario.

Al describir la seguridad, distinguir estas comprobaciones manuales de una política de autorización centralizada de Spring Security. Revisar este diseño antes de presentar la aplicación como preparada para producción.

## Flujos web principales

- Inicio y búsqueda: `GET /`.
- Listado de inmuebles: `GET /lista`.
- Registro e inicio de sesión: `/registro` y `/login`.
- Publicación de inmuebles: `/propiedades/nueva`.
- Solicitud y reserva inmediata: `/alquileres/solicitar` y `/alquileres/reservar`.
- Consulta de periodos ocupados: `/api/propiedades/{propertyId}/fechas-ocupadas`.
- Pago simulado: `/pagos/{requestId}`.
- Gestión de solicitudes del propietario: `/propietario/solicitudes`.

Una vivienda también puede incluir habitaciones ofertables de forma independiente. Cada `PropertyRoom` pertenece a una vivienda y define su nombre, capacidad y precio por noche. Las solicitudes se asocian a una habitación concreta o a la vivienda completa; una reserva de vivienda completa ocupa todas sus habitaciones durante las fechas aprobadas.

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
- `../pagos.md`: comportamiento del pago simulado.