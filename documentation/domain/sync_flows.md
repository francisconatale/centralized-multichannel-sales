# Flujos de Sincronización del Hub

Define cómo reaccionan el **Dominio Canónico** y la **Capa Anticorrupción** ante cada cambio de negocio.

---

## 1. Actualización de `Product` (título, descripción, atributos)

```mermaid
flowchart LR
    Edit["Editar Product en Hub"] --> Save["Guardar en DB (Fuente de verdad)"]
    Save --> Find["Buscar PublishedProduct por product_id"]
    Find --> TN["Tiendanube: PUT /products/{id}"]
    Find --> ML["MercadoLibre: PUT /items/{id}"]
```

- **Regla:** El cambio en el Hub siempre se guarda primero. Si falla la llamada a un canal externo, no se revierte el `Product` interno; se reintenta por canal.

---

## 2. Cambio de precio en `Variant`

- **Tiendanube:** `PUT /products/{id}/variants/{variantId}` con `price` / `promotional_price`. No afecta la estructura de la publicación.
- **MercadoLibre (regla de precio único por publicación):**
  - **Si todas las variantes del `PublishedProduct` mantienen el mismo precio:** `PUT /items/{id}` actualizando `price`.
  - **Si una variante pasa a tener un precio distinto al de su `PublishedProduct`:** se debe desacoplar esa variación de la publicación actual y asignarla a un `PublishedProduct` con el nuevo precio (reutilizando uno existente si coincide el precio, o creando uno nuevo).

---

## 3. Cambios en `ProductImage` (agregar, reordenar, borrar)

1. **Agregar:** se sube la imagen original al Storage/CDN del Hub (`ProductImage`), luego cada adapter la sincroniza (`POST /pictures/items/upload` en ML; `POST /products/{id}/images` en TN) y guarda el puntero en `PublishedImage`.
2. **Reordenar:** se actualiza `ProductImage.position` y se envía el orden actualizado a TN (`PUT .../images/{imageId}`) y a ML (`PUT /items/{id}` con `pictures[]`).
3. **Eliminar:** **primero afuera, después adentro** — primero se elimina en cada canal conectado usando `PublishedImage.external_image_id` (`DELETE` en TN / quitar de `pictures[]` en ML), y recién cuando responden OK se borran `PublishedImage`, `ProductImage` y el archivo del Storage/CDN. *(Si se borrara primero en la DB y fallara un canal, se perdería el `external_image_id` para reintentar).*

---

## 4. Cambio de `WarehouseStock` (manual o por venta)

1. **Transacción local (`@Transactional`):** actualiza `WarehouseStock.quantity` (y si viene de webhook, registra el `WebhookEvent` para idempotencia).
2. **Propagación (`@Retryable`):** busca `ConnectedWarehouse` con `is_read_only = false` (excluye ML Full `meli_facility`) y ejecuta `adapter.updateStock(...)` respetando `x-version` en ML y `stock: null` / `999` cuando `track_stock = false`.
