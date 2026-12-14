# Hub Multicanal (`hub-multicanal`)

Centralized multichannel sales management platform backend built with **Spring Boot 3.2.5** and **Java 17**, backed by **PostgreSQL**, **Spring Security 6**, **OpenPDF**, and **OpenAPI 3 / Swagger UI**.

## Quick Start

### Prerequisites

- Java 17
- Maven 3.8+
- PostgreSQL

### Run Locally

1. Configure your PostgreSQL connection in `src/main/resources/application.properties` (or `application.yml`).
2. Start the application:

```bash
./mvnw spring-boot:run
```

3. Run the test suite:

```bash
./mvnw test
```

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language & Runtime | Java 17 |
| Framework | Spring Boot 3.2.5 |
| Persistence | Spring Data JPA (Hibernate 6) + PostgreSQL |
| Security | Spring Security 6 |
| Validation | Jakarta Bean Validation |
| Resilience | Spring Retry + Spring AOP |
| PDF Generation | OpenPDF 2.0.2 |
| API Docs | `springdoc-openapi-starter-webmvc-ui` 2.5.0 |

## Architecture & Conventions

See [AGENTS.md](AGENTS.md) for the project's architectural rules, security filter chain design, DTO/entity standards, and testing conventions.

## API Documentation

Once the application is running, Swagger UI is available at:

- `http://localhost:8080/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/v3/api-docs`
