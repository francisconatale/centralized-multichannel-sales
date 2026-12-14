# Hub Multicanal (`hub-multicanal`)

Centralized multichannel sales and catalog management platform built to unify **Tiendanube** and **MercadoLibre** operations from a single source of truth.

Instead of coupling your business to each marketplace's quirks, `hub-multicanal` separates your **Canonical Domain** (products, variants, SKUs, and warehouse stock) from an **Anti-Corruption Layer** that translates and synchronizes publications, prices, images, and orders per connected store.

---

## MVP Goal

- **Single Source of Truth**: Manage products, variants, pricing, images, and warehouse stock once in the Hub (starting with a default `"Principal"` warehouse).
- **1-Click Multichannel Publishing**: Project canonical products into Tiendanube and MercadoLibre, automatically handling channel-specific rules (e.g., splitting MercadoLibre listings when variants have different prices).
- **Real-Time Stock & Order Sync**: Keep `WarehouseStock` consistent across channels, respect read-only fulfillment warehouses (such as MercadoLibre Full / `meli_facility`), and process sales webhooks idempotently to prevent double stock deductions.
- **Resilient Channel Propagation**: Persist internal changes first, then propagate updates (`Product`, `Variant` price, `ProductImage`, `WarehouseStock`) per channel with retryable adapters.

---

## Current Status (Where We Are Now)

### Implemented
- **Domain Model & Repositories**:
  - Canonical entities: `Product`, `ProductOption`, `ProductImage`, `Variant`, `VariantOptionValue`, `Warehouse`, `WarehouseStock`.
  - Channel entities: `ConnectedStore`, `PublishedProduct`, `PublishedVariant`, `PublishedImage`, `ConnectedWarehouse`, `Channel`, `SyncStatus`, `WarehouseType`.
- **Channel Adapters**: `ChannelAdapter` interface with `TiendanubeAdapter`, `MercadoLibreAdapter`, and `NoOpChannelAdapter`.
- **Core Services**: `ProductService`, `CatalogPublishService`, and `StockSyncService`.
- **REST API & Error Handling**: `ProductController` (`ProductDtos`) and `GlobalExceptionHandler` (`ApiErrorResponse`).

### Pending (Next Steps)
See [todo.md](todo.md) for details:
1. **Category Mapping**: `Category` + `ChannelCategoryMapping` for required channel attributes and 1-click publishing.
2. **Orders & Webhook Idempotency**: `Order`, `OrderItem`, `WebhookEvent`, and `fetchOrder(...)` in channel adapters.
3. **Update/Pause Propagation**: `updateProductAcrossStores` and `pauseProductAcrossStores` in `CatalogPublishService`.
4. **Security**: Spring Security 6 filter chains (`/api/**` 401 EntryPoint, webhook HMAC validation).
5. **Multi-tenancy**: Define `tenant_id` / `seller_id` scoping across `Product`, `Warehouse`, and `ConnectedStore`.

---

## Domain & Architecture Overview

The domain is split into two layers (see [documentation/domain/index.md](documentation/domain/index.md) for full details):

1. **Canonical Domain (Internal Truth)** — `Product`, `Variant`, `Warehouse`, `WarehouseStock`.
2. **Store Publications (Anti-Corruption Layer)** — `ConnectedStore`, `PublishedProduct`, `PublishedVariant`, `PublishedImage`, `ConnectedWarehouse`.

### Key Documentation

- **Domain Model**: [documentation/domain/index.md](documentation/domain/index.md)
- **Sync Flows**: [documentation/domain/sync_flows.md](documentation/domain/sync_flows.md)
- **Research & ADRs**: [documentation/research/](documentation/research/)
- **Roadmap / Pending**: [todo.md](todo.md)

---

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

---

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

### API Documentation

Once running, Swagger UI and the OpenAPI spec are available at:

- `http://localhost:8080/swagger-ui.html`
- `http://localhost:8080/v3/api-docs`

---

## Conventions

See [AGENTS.md](AGENTS.md) for architectural rules, DTO/entity standards, security filter chains, and testing conventions.
