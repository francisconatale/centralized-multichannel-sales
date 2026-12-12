# ADR-002: Decisiones Críticas de Arquitectura, Extensibilidad y Sincronización

**Fecha:** 2026-12-12  
**Estado:** Aceptada  

---

## 1. Fuente de Verdad en el Hub (Catálogo e Imágenes)
- **Decisión:** El Hub (`Product`, `Variant`, `ProductImage`, `WarehouseStock`) es la única fuente de verdad. Las tablas `Published*` son punteros de traducción hacia las APIs externas.
- **Imágenes (`ProductImage`):** Los originales viven en el Storage/CDN propio del Hub. El borrado es **primero afuera, después adentro** (primero se elimina en cada canal usando `PublishedImage.external_image_id`, y recién cuando responden OK se borra en DB y CDN).

## 2. Tolerant Reader en Integraciones (`RestClient` + `record` DTOs)
- **Decisión:** No mapear los ~50 campos que devuelven APIs como `POST /items` de MercadoLibre. Los DTOs externos (`TiendanubeDtos`, `MercadoLibreDtos`) son Java 17 `record`s que deserializan únicamente los campos que el Hub consume (`id`, `user_product_id`, `permalink`, `variations[].id`).
- **Beneficio:** Desacopla el sistema de cambios menores en las APIs externas.

## 3. Extensibilidad de Canales y Ausencia de `null`s
- **Decisión:** Enrutamiento mediante `EnumMap<Channel, ChannelAdapter>` + `NoOpChannelAdapter` (Null Object Pattern) en lugar de `if/else` por canal.
- **Entidades:** Uso de static factory methods (`Product.create`, `Variant.create`, `ConnectedStore.tiendanube`, etc.) y compact constructors en DTOs para evitar pasar `null`s.

## 4. Publicación Explícita vs Propagación Automática
- **Publicación inicial (`publishProductToStores`):** Se pasa una lista explícita de `PublishTarget` (`connectedStoreId`, `categoryId`) que puede tener **1 solo destino** (publicar en un único canal) o **N destinos** (publicar en múltiples canales en una sola llamada). El servicio filtra las tiendas activas que tengan adapter registrado y persiste `PublishedProduct` + `PublishedVariant`.
- **Actualizaciones (`updateProductAcrossStores` / `StockSyncService`):** Las ediciones de catálogo y ajustes de stock se propagan automáticamente a todos los `PublishedProduct` y `ConnectedWarehouse` escribibles (`is_read_only = false`, excluyendo ML Full).

## 5. Borde REST Fail-Fast
- **Decisión:** Los `@RestController` usan `@Validated`, `@Valid @RequestBody`, `record`s con Jakarta Validation (`@NotBlank`, `@Positive`, `@Size`), `GlobalExceptionHandler` (`ApiErrorResponse`) y delegan toda persistencia/lógica a `@Service`s.
