# TODO — Hub Multicanal

## Pendientes de Dominio y Funcionalidad

1. **Mapeo de Categorías (`Category` + `ChannelCategoryMapping`)**
   - Investigar en profundidad qué atributos obligatorios (`required`, `catalog_required`), ejes de variación (`allow_variations`) y reglas especiales (ej. `SIZE_GRID_ID` en indumentaria, compatibilidades en autopartes) exige cada categoría en MercadoLibre (`/categories/{id}/attributes`) y Tiendanube.
   - Agregar `Category` en el Dominio Canónico (`Product` → `Category`).
   - Agregar `ChannelCategoryMapping` (`category_id`, `channel`, `external_category_id`) para resolver automáticamente el `category_id` de MercadoLibre y las categorías de Tiendanube al publicar en 1 clic.

2. **Órdenes, Packs y Webhooks (Idempotencia)**
   - Modelar `Order` / `OrderItem` y registro de eventos procesados (`WebhookEvent` con clave única por canal + event/order ID) para evitar doble descuento de `WarehouseStock` ante reintentos.
   - Implementar `fetchOrder(...)` en `TiendanubeAdapter` y `MercadoLibreAdapter` (`orders_v2` thin payload → `GET /orders/{id}`).

3. **Propagación de actualizaciones**
   - Agregar `updateProductAcrossStores(UUID productId)` y `pauseProductAcrossStores(UUID productId)` en `CatalogPublishService`.

4. **Seguridad (Spring Security 6)**
   - Configurar las filter chains según `AGENTS.md` (`/api/**` con 401 EntryPoint, webhooks con firma HMAC / validación).

5. **Multi-tenancy**
   - Definir si se agrega `tenant_id` / `seller_id` en `Product`, `Warehouse` y `ConnectedStore`.
