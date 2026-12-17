# DonaTrack

DonaTrack es una plataforma para gestionar donaciones de bienes entre donantes y organizaciones
sociales. Registra lo que se dona, lo asigna a las necesidades de cada entidad, organiza las
entregas con camiones y mantiene informadas a las personas involucradas.

Fue desarrollado como trabajo práctico anual de Diseño de Sistemas de Información (UTN FRBA), con
una arquitectura de microservicios en Java y Spring Boot.

## Funcionalidades

- **Donantes y entidades:** registro de personas, organizaciones y entidades beneficiarias,
  con alta manual o importación masiva por CSV.
- **Necesidades:** las entidades publican necesidades puntuales o recurrentes, con objetivos por etapa.
- **Ingreso y depósito:** registro de bienes con fotos, segmentación por subcategoría y control de
  vencimientos.
- **Asignación:** propuestas automáticas por compatibilidad y prioridad, confirmadas por el
  administrador.
- **Logística:** planificación de rutas mediante un proveedor externo, seguimiento de camiones por MQTT
  y confirmación de recepción con fotos.
- **Incentivos:** misiones, insignias, categorías de donante y ranking mensual.
- **Notificaciones:** bandeja en la aplicación y envíos por email, SMS o WhatsApp.
- **Portales:** vistas para administrador, donantes y entidades, y una landing pública con estadísticas
  y mapa de entregas.

## Arquitectura

```mermaid
flowchart LR
  B["Navegador"] --> F["Frontend :8084"] --> G["API Gateway :8088"]
  F --> M["MinIO"]
  G --> A["Autenticación"] & D["Donaciones"] & N["Notificaciones"] & I["Incentivos"] & L["Logística"]
  A & D & N & I --> SQL["MySQL"]
  L --> MG["MongoDB"]
  D & I -->|"outbox"| R["RabbitMQ"]
  R --> N & I
  H["HiveMQ"] --> L
  I --> W["n8n"]
```

| Módulo | Responsabilidad | Datos |
| --- | --- | --- |
| `frontend` | Aplicación web (Spring MVC + Thymeleaf), sesión y composición de vistas | MinIO para imágenes |
| `autenticacion-service` | Cuentas, roles, login y tokens JWT | MySQL |
| `donaciones-service` | Donantes, entidades, necesidades, donaciones, asignación e importaciones; API GraphQL | MySQL |
| `notificaciones-service` | Contactos, bandeja y envío por canales externos | MySQL |
| `incentivos-service` | Perfiles, misiones, insignias y ranking | MySQL |
| `logistica-service` | Camiones, entregas, rutas y posiciones | MongoDB |
| `gateway` | Punto de entrada a los servicios y rate limiting (NGINX + njs) | — |
| `common-lib` | Seguridad JWT, outbox, service discovery, logging y observabilidad compartidos | — |

Decisiones principales:

- **Base de datos por servicio.** Los servicios se relacionan por identificadores y contratos HTTP o
  de mensajería, sin compartir tablas.
- **Transactional Outbox.** Donaciones e Incentivos guardan los eventos en la misma transacción que el
  cambio de negocio y los publican luego en RabbitMQ. Notificaciones descarta duplicados por ID de evento.
- **Service discovery.** Los servicios se registran en Consul y se llaman por nombre lógico, con
  direcciones estáticas de respaldo.
- **GraphQL.** Donaciones expone `POST /graphql` para el listado del depósito, con filtros combinables,
  paginación por cursor y límites de profundidad y costo.
- **Observabilidad.** OpenTelemetry exporta métricas, trazas y logs a Grafana LGTM, con dashboards
  provisionados.
- **Resiliencia.** Healthchecks de liveness, reinicio automático con Autoheal y reintentos persistentes
  en la outbox.

## Tecnologías

| Área | Tecnologías |
| --- | --- |
| Backend | Java 21, Spring Boot 4.0.5, Spring Cloud 2025.1.1, Spring Security, Spring for GraphQL |
| Frontend | Thymeleaf, Bootstrap, Leaflet |
| Datos | MySQL 8, MongoDB 7 (Morphia), MinIO |
| Mensajería | RabbitMQ 3.13, HiveMQ (MQTT) |
| Infraestructura | Docker Compose, NGINX + njs, Consul 1.22, Autoheal |
| Observabilidad | OpenTelemetry Java Agent 2.33, Grafana LGTM 0.40 |
| Calidad | JUnit 5, Testcontainers, Spotless, PMD, GitHub Actions |
| Integraciones | Georef, API de ruteo, Twilio, Vonage, SMTP, n8n |

## Ejecutar localmente

Requisitos: Docker con Compose y unos 8 GB de RAM disponibles. El primer build necesita internet y
tarda varios minutos.

```bash
cp .env.example .env    # opcional
docker compose up -d --build
```

Abrir [http://localhost:8084](http://localhost:8084) e ingresar como administrador:

| Usuario | Contraseña |
| --- | --- |
| `admin@donatrack.com` | `admin1234` |

Son credenciales de desarrollo local. Para usar otras, definir `ADMIN_EMAIL` y `ADMIN_PASSWORD` en
`.env` antes de arrancar: el servicio de autenticación crea el administrador si no existe una cuenta
con ese correo. El sistema inicia sin datos de negocio, con las categorías base; donantes,
entidades, donaciones y camiones se cargan desde el panel de administración.

Sin credenciales externas en `.env` el sistema funciona, salvo:

- **Ruteo de camiones:** requiere `ROUTING_*` y `NGROK_AUTHTOKEN`.
- **Envíos por email, SMS o WhatsApp:** requieren las credenciales de cada proveedor. Sin ellas, los
  avisos quedan en la bandeja de la aplicación.
- **Geocodificación de direcciones:** usa la API pública Georef y necesita conexión a internet.

| Servicio | URL |
| --- | --- |
| Aplicación | http://localhost:8084 |
| API Gateway | http://localhost:8088 |
| Grafana | http://localhost:3000 |
| Consul | http://localhost:8500 |
| Consola de MinIO | http://localhost:9001 |
| RabbitMQ | http://localhost:15672 |
| n8n | http://localhost:5678 |

Los puertos 3306, 5672, 27017, 1883 y 4040 también deben estar libres. La red interna usa la subred
`172.30.0.0/24`, configurable con `GATEWAY_SUBNET`.

## Desarrollo

Todos los comandos se ejecutan desde la raíz. Requiere JDK 21 y Maven 3.9+.

```bash
mvn clean install                       # compila e instala todos los módulos
mvn test                                # tests de todos los módulos
mvn -pl donaciones-service -am test     # tests de un módulo y sus dependencias
mvn spotless:apply                      # aplica el formato
mvn spotless:check                      # verifica el formato (CI)
mvn verify pmd:pmd pmd:check            # tests y análisis estático (CI)
node --test --test-isolation=none frontend/src/test/js/*.test.cjs   # tests de JavaScript
```

Algunos tests de integración usan Testcontainers y requieren Docker. Sin Docker, la mayoría se omite,
pero `discovery-integration-tests` falla: para excluirlo, usar `mvn verify -pl '!discovery-integration-tests'`.
El CI ejecuta formato, tests y PMD en cada pull request.

Para ejecutar un servicio fuera de Docker, instalar antes los módulos (`mvn install -DskipTests`) y
levantar la infraestructura que use:

```bash
mvn spring-boot:run -pl donaciones-service
```

Fuera de Compose, el registro en Consul está deshabilitado por defecto y los servicios usan las URLs
configuradas en `*_BASE_URL`.

Los Dockerfiles de las aplicaciones usan la raíz como contexto, porque dependen del POM padre y de
`common-lib`:

```bash
docker build -t donaciones-service -f donaciones-service/Dockerfile .
```

## Seguridad

- **Autenticación:** JWT de acceso (60 minutos) y refresh rotativo (30 días); contraseñas con BCrypt.
  El frontend guarda los tokens en la sesión del servidor.
- **Autorización:** por rol en el frontend y en cada servicio. Las llamadas internas usan un token
  compartido solo en las rutas que lo admiten.
- **Inyección:** consultas parametrizadas con JPA, `JdbcTemplate` y filtros de Morphia.
- **CSRF y XSS:** protección CSRF en el frontend y escape automático de Thymeleaf.
- **Rate limiting:** en el gateway, por IP, por usuario y con un límite estricto en login, registro y refresh.
- **Webhook de ruteo:** firma HMAC-SHA256 y descarte de eventos repetidos.

Los secretos por defecto son solo para desarrollo. En cualquier entorno accesible, definir al menos
`JWT_SECRET`, `INTERNAL_TOKEN`, `ADMIN_PASSWORD`, `MINIO_ACCESS_KEY` y `MINIO_SECRET_KEY`, y no
publicar los puertos de bases de datos y brokers.

## Estructura del repositorio

```
.
├── pom.xml                    # POM padre: versiones y módulos
├── common-lib/                # Biblioteca compartida
├── autenticacion-service/     # :8085
├── donaciones-service/        # :8080
├── notificaciones-service/    # :8081
├── incentivos-service/        # :8082
├── logistica-service/         # :8083
├── frontend/                  # :8084
├── gateway/                   # NGINX + njs, :8088
├── discovery-integration-tests/   # Pruebas de service discovery
├── infra/                     # MinIO, monitoreo y observabilidad
├── scripts/migrations/        # SQL de migración usado por un test
└── docker-compose.yml
```

## Documentación adicional

- [API Gateway y rate limiting](gateway/README.md)
- [Monitoreo y recuperación](infra/monitoreo/README.md)
- [Observabilidad del alta de usuarios](infra/observabilidad/README.md)
