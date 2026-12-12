# Investigación Técnica: Tiendanube Admin API (`2025-03`)

**Fecha de relevamiento:** 2026-12-12  
**Versión de API relevada:** `2025-03` (Base URL: `https://api.tiendanube.com/2025-03/{store_id}` — solo SSL; equivalente en Brasil: `https://api.nuvemshop.com.br/2025-03/{store_id}`)  
**Nota de versionado (`versioning.md`):** Actualmente `2026-11` figura en la documentación oficial como la versión estable predeterminada y `2025-03` como la versión estable anterior (marcada como `legacy` en las cabeceras de referencia, aunque soportada para integraciones sobre `2025-03`). La versión `v1` es legacy y `unstable` adelanta funcionalidades experimentales.  
**Fuentes oficiales verificadas (`tiendanube.dev`):**
- `https://tiendanube.dev/llms.txt` y `https://tiendanube.dev/api/resources/2025-03.md`
- `https://tiendanube.dev/api/getting-started.md`, `authentication.md`, `versioning.md`, `faq.md`
- `https://tiendanube.dev/api/resources/2025-03/{product,product-variant,product-image,location,order,fulfillment-order,webhook,store}.md`
- `https://tiendanube.dev/api/guides/multi-inventory/{multi-inventory,products,access-order}.md`
- `https://tiendanube.dev/apps/erp-guide/{authentication,api-usage,inventory,guidelines}.md`

---

## 1. Autenticación (OAuth 2.0)

### 1.1 Flujo Authorization Code (`authentication.md`)
Tiendanube implementa una variante restringida de **OAuth 2.0** cuyo único `grant_type` soportado es `authorization_code`:

1. **Inicio de autorización:** Desde el Admin de Tiendanube o redirigiendo al comerciante a:
   `https://www.tiendanube.com/apps/{app_id}/authorize` (se recomienda enviar `?state={csrf_token}` para protección CSRF).
2. **Consentimiento:** El comerciante autoriza los *scopes* configurados para la app en el Portal de Socios (no se pueden solicitar scopes dinámicos ni subconjuntos opcionales por URL).
3. **Callback con `code`:** Tiendanube redirige a la Redirect URL configurada con `?code={authorization_code}&state={csrf_token}`. **El `code` expira en 5 minutos.**
4. **Intercambio por `access_token`:** El backend realiza un `POST` con body JSON (no query params) a `https://www.tiendanube.com/apps/authorize/token`:

```bash
curl -X POST "https://www.tiendanube.com/apps/authorize/token" \
  -H "Content-Type: application/json" \
  -d '{
    "client_id": "123",
    "client_secret": "xxxxxxxx",
    "grant_type": "authorization_code",
    "code": "xyz"
  }'
```

**Respuesta real documentada (`200 OK`):**
```json
{
  "access_token": "61181d08b7e328d256736hdcb671c3ce50b8af5",
  "token_type": "bearer",
  "scope": "read_orders,write_products",
  "user_id": "789"
}
```

### 1.2 Ciclo de vida del token y asociación tienda–app
- **`user_id` = `store_id`:** El campo `user_id` de la respuesta OAuth es el identificador de la tienda (`{store_id}`) requerido en todas las URLs de la Admin API. (En algunas respuestas aparece también `store_id`).
- **Sin expiración temporal:** Los `access_token` **no expiran por tiempo** (no hay `refresh_token`). Solo se invalidan si:
  - Se genera un nuevo token para ese mismo par `(app_id, store_id)`.
  - El comerciante desinstala la app (dispara webhook `app/uninstalled`).
- **Aislamiento por par `(client_id, store_id)`:** Los tokens pertenecen al par app + tienda. Instalar o desinstalar una segunda app del mismo partner en la misma tienda no afecta el token de la primera.
- **Cambio de scopes:** Agregar o editar scopes en el Portal de Socios **no** actualiza tokens existentes; exige que la tienda reinstale la app para emitir un nuevo `access_token`.

### 1.3 Scopes necesarios para el Hub Multicanal (`authentication.md`, `multi-inventory.md`)
- **Regla de oro:** Todo scope `write_*` incluye implícitamente su `read_*`. Los webhooks solo pueden registrarse si la app posee el scope del recurso asociado.
- **Scopes clave:**
  - `write_products` (incluye `read_products`): `Product`, `Product Variant`, `Product Image`, `Category`.
  - `read_orders` / `write_orders`: `Order` (lectura de ventas, edición/cancelación/cierre).
  - `read_fulfillment_orders` / `write_fulfillment_orders`: `Fulfillment Order` (Tiendanube otorga automáticamente `read_fulfillment_orders` / `write_fulfillment_orders` a apps que ya tengan `read_orders` / `write_orders`).
  - `read_locations` / `write_locations`: `Location` y consulta de niveles de inventario (Tiendanube otorga automáticamente `read_locations` si la app tiene `read_products`, `write_products`, `read_shipping` o `write_shipping`).
  - `read_customers` (opcional recomendado): si no se solicita, `GET /orders` **omite el objeto `customer`**, aunque mantiene `contact_name`, `contact_email`, `contact_phone` y `contact_identification`.

### 1.4 Headers obligatorios en cada request (`getting-started.md`)
| Header | Obligatoriedad | Valor / Comportamiento ante omisión |
| --- | --- | --- |
| `Authorization` | **Obligatorio** | `Bearer {access_token}` *(Nota: en la doc `2025-03` el header estándar es `Authorization: Bearer ...`, reemplazando el antiguo `Authentication: bearer ...` de integraciones legacy v1)* |
| `User-Agent` | **Obligatorio** | `{NombreApp} ({email_o_url_contacto})`, ej. `HubMulticanal (soporte@miapp.com)`. **Si falta, la API responde `400 Bad Request`.** |
| `Content-Type` | **Obligatorio en `POST`/`PUT`/`PATCH`** | `application/json; charset=utf-8` (o `application/json`). **Si falta en `POST`/`PUT`, responde `415 Unsupported Media Type`.** |
| `Content-Length` | Condicional | En `PUT` sin body debe enviarse `Content-Length: 0`. |

**Errores globales relevantes:**
- `400 Bad Request`: JSON inválido o falta `User-Agent`.
- `402 Payment Required`: Tienda suspendida por falta de pago, app impaga o límite de productos del plan alcanzado (`"Reached product number limit of plan"`).
- `403 Forbidden`: Falta el scope del recurso o funcionalidad restringida al plan de la tienda.
- `415 Unsupported Media Type`: Falta `Content-Type` JSON.
- `422 Unprocessable Entity`: Error de validación de campos o regla de negocio.
- `429 Too Many Requests`: Rate limit excedido.

---

## 2. Product & Product Variant (`2025-03`)

### 2.1 Endpoints principales
| Operación | Método y Ruta | Notas clave |
| --- | --- | --- |
| Listar productos | `GET /products` | Paginado (default 30, max 200). Soporta `fields` con dot-notation (`variants.sku`), `q`, `since_id`, `updated_at_min/max`, `ids` (máx. 150). |
| Obtener producto | `GET /products/{id}` | Soporta `fields` y `include_removed_variant_ids=true`. |
| Buscar por SKU | `GET /products/sku/{sku}` | Devuelve el primer producto donde alguna variante tenga ese `sku`. |
| Crear producto (+ variantes) | `POST /products` | Recomendado máx. 9 imágenes inline; si hay más usar `POST /products/{product_id}/images`. |
| Actualizar producto | `PUT /products/{id}` | **Rechaza (`422`) si se envía `variants` o `images`**, o si se envían `published` y `visibility` juntos. |
| Eliminar producto | `DELETE /products/{id}` | Devuelve `200 OK` `{}`. |
| Batch stock/precio | `PATCH /products/stock-price` | Actualiza hasta **50 variantes en total** distribuidas entre múltiples productos en una sola llamada. |
| Listar variantes | `GET /products/{product_id}/variants` | Soporta `page`, `per_page` (máx. 200), `since_id`, `created_at_*`, `updated_at_*`, `fields`. |
| Obtener variante | `GET /products/{product_id}/variants/{id}` | Soporta `fields`. |
| Crear variante | `POST /products/{product_id}/variants` | Valida unicidad de `values` y tope de 1.000 variantes. |
| Actualizar variante | `PUT /products/{product_id}/variants/{id}` | Actualiza precio, SKU, dimensiones, `inventory_levels`, etc. |
| Reemplazar colección de variantes | `PUT /products/{product_id}/variants` | Upsert por combinación de `values`; **elimina las variantes omitidas** del array. |
| Patch masivo de variantes | `PATCH /products/{product_id}/variants` | Actualiza múltiples variantes existentes por `id` (no crea ni elimina). |
| Eliminar variante | `DELETE /products/{product_id}/variants/{id}` | Devuelve `200 OK` `{}`. |
| Ajustar stock (delta o absoluto) | `POST /products/{product_id}/variants/stock` | Soporta `action: "replace" | "variation"`, `value`, `id` (opcional) y `location_id` (opcional). |

### 2.2 Campos clave y reglas de negocio
**Campos de `Product`:**
- `id` (numérico), `name` (objeto i18n, ej. `{"es": "...", "pt": "..."}`), `description` (HTML i18n), `handle` (slug i18n), `brand`, `tags` (string separado por comas), `categories` (array de objetos en GET / array de IDs en POST/PUT).
- **Internacionalización:** `name`, `description`, `handle`, `seo_title` (<=70 chars), `seo_description` (<=320 chars), `attributes` y `variant.values` **siempre** se devuelven como objetos indexados por código de idioma (`{"es": "..."}`), aunque la tienda tenga un solo idioma (el idioma principal viene en el header `X-Main-Language`). En `POST`/`PUT` puede enviarse un objeto por idioma o un string simple (que se aplica a todos los idiomas).
- **`visibility` vs `published`:**
  - `visibility`: `"visible"` (`published: true`), `"unlisted"` (`published: false`, comprable solo por URL directa), `"hidden"` (`published: false`, 404).
  - En `POST /products` y `PUT /products/{id}` se puede enviar **uno u otro, nunca ambos** (`422`: `"Cannot send both 'published' and 'visibility'. Use 'visibility' only."`).
- **`attributes`:** Lista de hasta **3 atributos** (ej. Color, Talle), sin nombres repetidos. El largo de `product.attributes` debe coincidir exactamente con `variant.values` en cada variante.
- **`images`:** Lista de `Product Image` (`id`, `src`, `position`, `product_id`, `alt`, `width`, `height`, `thumbnails_generated`). Máximo **250 imágenes** por producto; peso < 20 MB, <= 100 MP, formatos `.gif`, `.jpg`, `.png`, `.webp`. *Nota:* Tiendanube puede servir imágenes optimizadas en WebP sin opción para desactivarlo; cambiar la extensión en la URL no convierte el archivo.
- **Otros:** `has_stock` (read-only), `is_kit` (read-only), `requires_shipping` (`true` físico, `false` digital), `free_shipping`, `canonical_url`, `created_at`, `updated_at`.
- **Productos simples (sin variantes explícitas):** Tiendanube crea automáticamente una **variante "virtual"** donde residen `price`, `stock`, `sku`, peso y dimensiones; toda actualización de precio o stock debe ir al endpoint de variantes (`PUT /products/{product_id}/variants/{id}`), nunca a `PUT /products/{id}`.

**Campos de `Product Variant`:**
- `id`, `product_id`, `image_id`, `position` (base 1), `visible` (boolean).
- `sku` (string, identificador en tienda — no es obligatorio ni garantizado único por la plataforma si no se valida; debe tratarse con cuidado al conciliar), `barcode` (GTIN/EAN/ISBN), `mpn`.
- `price` (string decimal, ej. `"25.00"`; `null` convierte el producto en "consultar" sin checkout), `promotional_price` (string decimal o `null`), `compare_at_price` (solo lectura, espejo de `price`), `price_without_taxes` (solo si la tienda tiene impuestos de orden habilitados), `cost` (opcional, > 0).
- `stock_management` (boolean **read-only**, administrado por Tiendanube: `true` si stock >= 0, `false` si es infinito).
- `stock` (integer o `null` cuando es infinito). **Deprecado para escrituras cuando Multi-Ubicación está activo**; en lectura devuelve la suma del stock de todas las ubicaciones.
- `inventory_levels`: array de `{"id", "variant_id", "location_id", "stock"}` (presente cuando la tienda tiene Múltiples Ubicaciones habilitado).
- `values`: array de objetos i18n con los valores de atributos (ej. `[{"es": "Talle L"}]`).
- Dimensiones físicas: `weight` (kg), `width`, `height`, `depth` (cm), `age_group`, `gender`.

### 2.3 Paginación y límites estructurales
- **Paginación:**
  - `page` (empieza en `1`), `per_page` (default **30**, máximo **200**; enviar > 200 devuelve `422`), `since_id`.
  - Headers de respuesta: `x-total-count` (total de registros) y `Link` (`rel="next"`, `rel="prev"`, `rel="first"`, `rel="last"`). Se recomienda seguir las URLs de `Link`.
  - Sparse fieldsets con `fields=id,name,variants.id,variants.sku,variants.price` (un campo inválido devuelve `422`).
- **Límites duros documentados:**
  - **1.000 variantes máximo por producto** (`422`: `"Product is not allowed to have more than 1000 variants"`).
  - **3 atributos máximo por producto.**
  - **250 imágenes máximo por producto.**
  - **100.000 productos máximo por tienda** (`422`: `"Store has reached maximum limit of 100000 allowed products"`) o tope inferior según el plan (`402`: `"Reached product number limit of plan"`).
- **Trampa crítica — Recreación de IDs de variantes (`product.md` / `faq.md`):**
  > Cambiar la estructura de atributos de un producto desde el Admin **recrea sus variantes con IDs nuevos**, aunque el `sku` siga igual (y pueden quedar inicialmente con stock infinito). Tras un webhook `product/updated`, se debe re-consultar `GET /products/{id}` y conciliar variantes en lugar de confiar ciegamente en `variant_id` cacheados.

### 2.4 Ejemplo real de respuesta `GET /products/{id}` (resumido de `product.md` + `multi-inventory/products.md`)
```json
{
  "id": 1234,
  "name": { "es": "Master Ball", "en": "Master Ball" },
  "description": { "es": "<p>Descripción HTML</p>" },
  "attributes": [{ "en": "Size" }],
  "published": true,
  "visibility": "visible",
  "requires_shipping": true,
  "has_stock": true,
  "is_kit": false,
  "images": [
    {
      "id": 101,
      "src": "http://d26lpennugtm8s.cloudfront.net/stores/001/234/products/servine-640-0.jpg",
      "position": 1,
      "product_id": 1234
    }
  ],
  "variants": [
    {
      "id": 112,
      "product_id": 1234,
      "image_id": null,
      "sku": "BSG1234B",
      "price": "25.00",
      "promotional_price": "19.00",
      "cost": "10.99",
      "stock_management": true,
      "stock": 5,
      "inventory_levels": [
        {
          "location_id": "01GQ2ZHK064BQRHGDB7CCV0Y6N",
          "stock": 5
        }
      ],
      "values": [{ "en": "Medium" }],
      "weight": "2.25",
      "created_at": "2013-01-03T09:11:51-03:00",
      "updated_at": "2013-03-11T09:14:11-03:00"
    }
  ]
}
```

---

## 3. Inventory & Location (Multi-Inventario / Multi-CD)

En Tiendanube `2025-03`, **el inventario no tiene un endpoint independiente `POST /inventory_levels`**; se consulta y actualiza **a través de `Product Variant` / `PATCH /products/stock-price`** y se estructura mediante **`Location`** (`location.md`, `multi-inventory/products.md`).

### 3.1 Ubicaciones (`Location`) — Límites y Endpoints
- **Límites por plan (`getting-started.md`):** Freemium / Plan A: **1** ubicación; Plan B: **2**; Plan C: **3**; Enterprise: **ilimitadas**.
- **IDs:** Formato **ULID** string (ej. `"01HTMFDH09VC6E2Q8KGTGP44D3"`), a diferencia de los IDs numéricos de Product/Variant/Order.
- **Propiedades clave:** `id`, `name` (i18n, claves tipo `es_AR`, `pt_BR`, `en_US`), `address`, `is_default`, `priority` (`0` = mayor prioridad para asignar stock en checkout), `tags` (`["online", "offline"]`).
- **Endpoints de Location:**
  - `GET /locations` — Lista todas las ubicaciones de la tienda.
  - `GET /locations/{id}` — Detalle de una ubicación.
  - `POST /locations` / `PUT /locations/{id}` / `DELETE /locations/{id}` (para eliminarla no debe tener `inventory_levels` asignados ni ser `is_default`).
  - `PATCH /locations/priorities` — Reordena prioridades (la de prioridad `0` pasa a ser `is_default: true`).
  - `PATCH /locations/{id}/chosen-as-default` — Marca una ubicación como predeterminada (prioridad `0`).
  - **`GET /locations/{id}/inventory-levels`** — Consulta niveles de inventario de una ubicación. Soporta filtros `variant_id`, `page` (default `1`), `per_page` (nota: en la doc figura default `1`). Devuelve `{ total, page, per_page, results: [{ id, variant_id, location_id, stock, created_at, updated_at }] }`.

### 3.2 Cómo consultar y actualizar stock (`product-variant.md`, `multi-inventory/products.md`)
1. **Consulta de stock:**
   - Leer `variant.inventory_levels` (`[{ location_id, stock }]`) en `GET /products/{id}` o `GET /products/{product_id}/variants`, o consultar `GET /locations/{id}/inventory-levels?variant_id={variant_id}`.
   - `variant.stock` devuelve el total agregado de todas las ubicaciones por retrocompatibilidad.
2. **Actualización de stock (4 mecanismos válidos):**
   - **Individual por variante:** `PUT /products/{product_id}/variants/{id}` enviando `inventory_levels`:
     ```json
     {
       "inventory_levels": [
         { "location_id": "01GQ2ZHK064BQRHGDB7CCV0Y6N", "stock": 15 }
       ]
     }
     ```
     *Stock infinito:* enviar `"stock": ""` (o `""` en cada `location_id` activo si tiene múltiples ubicaciones). Si no tiene Múltiples Ubicaciones o tiene solo 1 ubicación, puede omitirse `location_id` (aplica a la primera/única ubicación). Si se envía `location_id` inexistente o se omite `stock`, devuelve `422`.
   - **Múltiples variantes de un producto:** `PATCH /products/{product_id}/variants` enviando array de `{ "id": ..., "inventory_levels": [{ "location_id": "...", "stock": 99 }] }`.
   - **Múltiples productos/variantes (hasta 50 variantes/request):** `PATCH /products/stock-price`:
     ```json
     [
       {
         "id": 49819000,
         "variants": [
           {
             "id": 133862416,
             "price": 222.03,
             "promotional_price": 180.00,
             "inventory_levels": [
               { "location_id": "01GQ2ZHK064BQRHGDB7CCV0Y6N", "stock": 100 }
             ]
           }
         ]
       }
     ]
     ```
   - **Ajuste relativo (`variation`) o reemplazo (`replace`):** `POST /products/{product_id}/variants/stock`:
     ```json
     {
       "action": "variation",
       "value": -2,
       "id": 144,
       "location_id": "01GQ2ZHK064BQRHGDB7CCV0Y6N"
     }
     ```
     *Nota:* Descontar más stock del disponible con `variation` **no devuelve error**; deja el stock en `0`. Para `replace`, `value: null` asigna stock infinito.
3. **Condición "Multi-Inventory Ready":** Enviar `variant.stock` en escrituras está **deprecado**. Tiendanube audita los últimos 14 días de llamadas; si una app usa endpoints/parámetros deprecados (`variant.stock` en escrituras, `POST /orders/{id}/pack`, `POST /orders/{id}/fulfill`, etc.), el comerciante recibe una advertencia al habilitar una segunda ubicación o instalar la app.

---

## 4. Order & Fulfillment Order (`2025-03`)

### 4.1 Endpoints de consulta y ciclo de vida
- `GET /orders` — Lista órdenes.
  - **Límite duro:** Máximo **10.000 ítems** por consulta; si se supera devuelve error. Se debe filtrar con `created_at_min`/`created_at_max`, `updated_at_min`/`updated_at_max`, `since_id`, `status`, `payment_status`, `shipping_status`, `channels` (`store`, `meli`, `api`, `form`, `pos`), `q`, `page`, `per_page`, `fields`.
  - **Parámetro `aggregates`:** `fulfillment_orders` (en lista devuelve info parcial; en `GET /orders/{id}` devuelve detalle completo), `custom_fields`, `transactions` (todas las transacciones de todos los medios de pago).
- `GET /orders/{id}` — Obtiene una orden individual (recomendado con `?aggregates=fulfillment_orders` para evitar N+1 sobre `GET /orders/{order_id}/fulfillment-orders`).
- `GET /orders/{id}/history/values` — Historial de montos y reembolsos (`total_paid_diff` negativo en entrada `status: PAID` indica reembolso).
- `GET /orders/{id}/history/editions` — Historial de ediciones de la orden (`order/edited`).
- `POST /orders` — Creación de orden; soporta `inventory_behaviour`: `"bypass"` (default, **no reserva stock**) o `"claim"` (intenta reservar stock y falla si no hay disponibilidad).
- `POST /orders/{id}/cancel` — Cancela orden. Parámetros: `reason` (`"customer" | "fraud" | "inventory" | "other"`), `email` (default `true`), `restock` (default `true` — repone stock).
- `POST /orders/{id}/close` / `POST /orders/{id}/open` — Archivar / reabrir orden.
- **Fulfillment Orders:** `GET /orders/{order_id}/fulfillment-orders`, `PATCH /orders/{order_id}/fulfillment-orders/{fulfillment_order_id}` (`status`: `PACKED`, `DISPATCHED`, etc., con `tracking_info`).

### 4.2 Campos clave de `Order`
- **Identificadores y origen:**
  - `id` (numérico único), `number` (secuencial desde `100`, visible al cliente/tienda), `store_id`, `token`.
  - `storefront`: `"store"` (vitrina), `"meli"` (importado de Mercado Libre), `"api"`, `"form"` (draft), `"pos"`. *(Dato crítico para evitar bucles de doble importación si el merchant ya usa el conector nativo de MeLi en Tiendanube).*
- **Estados:**
  - `status`: `"open"` | `"closed"` | `"cancelled"` (en `2025-03`; `cancel_reason` cuando cancela).
  - `payment_status`: `"authorized"` | `"pending"` | `"paid"` | `"partially_paid"` | `"abandoned"` | `"refunded"` | `"partially_refunded"` | `"voided"`.
  - `shipping_status`: `"unpacked"` | `"unshipped"` | `"shipped"` | `"delivered"` | `"partially_packed"` | `"partially_fulfilled"`.
- **Importes y moneda:**
  - `currency` (ISO 4217, ej. `"ARS"`), `subtotal`, `discount`, `discount_coupon`, `discount_gateway`, `total`, `total_usd`, `total_paid_by_customer`, `promotional_discount`, `coupon`.
  - *Nota:* En órdenes editadas (`order/edited`) o pagadas con múltiples medios/reembolsos, `total_paid_by_customer` puede diferir de `total`.
- **Fechas (ISO 8601):** `created_at` (equivale a `completed_at`), `updated_at`, `paid_at`, `cancelled_at`, `closed_at`, `read_at`.
- **Comprador:** `contact_name`, `contact_email`, `contact_phone`, `contact_identification` (DNI/CUIT/CPF), siempre presentes incluso en compras como invitado o sin `read_customers`; objeto `customer` solo con scope `read_customers`.
- **Ítems (`products[]`):**
  - `id` (ID del line item — **supera `int32`, requiere `BIGINT`/`Int64`** según advierte explícitamente `order.md`), `product_id`, `variant_id`, `sku`, `barcode`, `name`, `price`, `quantity`, `weight`, dimensiones, `catalog_kit_id`, `order_kit_id`, `kit`, `properties`, `issues` (`unclaimed_stock` ante race condition de stock en checkout).
  - **Atención:** Un mismo `(product_id, variant_id)` puede aparecer en **múltiples elementos** de `products[]` si tienen distintas `properties` (campos personalizados por unidad). El Hub debe agrupar/sumar cantidades por `variant_id` o `sku` al descontar stock.
- **Envíos y ubicaciones (`fulfillments[]`):**
  - Sin `aggregates=fulfillment_orders`, `fulfillments` trae solo array de ULIDs (ej. `["01BX5ZZKBKACTAV9WEVGEMMVRZ"]`).
  - *Race condition documentada en `access-order.md`:* Si falla temporalmente la creación del fulfillment al completarse la orden, `fulfillments` puede venir como `[]` recién creada la orden y poblarse asincrónicamente después; el integrador debe reintentar/conciliar.
  - Con `aggregates=fulfillment_orders` en `GET /orders/{id}`, cada fulfillment incluye `assigned_location.id` (qué depósito surte esos ítems), `line_items`, `status`, `recipient`, `destination`, `shipping`, `tracking_info`.

### 4.3 Ejemplo real `GET /orders/{id}?aggregates=fulfillment_orders` (resumido de `order.md` y `access-order.md`)
```json
{
  "id": 871254203,
  "number": 306,
  "store_id": "817495",
  "status": "open",
  "payment_status": "paid",
  "shipping_status": "unpacked",
  "storefront": "store",
  "currency": "ARS",
  "subtotal": "6000.00",
  "discount": "600.00",
  "total": "5400.00",
  "created_at": "2022-11-15T19:36:59+0000",
  "updated_at": "2022-11-15T19:37:08+0000",
  "paid_at": "2022-11-15T19:37:08+0000",
  "contact_email": "buyer@tiendanube.com",
  "contact_name": "Maria Silva",
  "contact_identification": "75839566500",
  "products": [
    {
      "id": 1069053829,
      "product_id": 111334785,
      "variant_id": "426215948",
      "sku": "12389012348124801234890",
      "name": "Mesa de Roble",
      "price": "6000.00",
      "quantity": "1"
    }
  ],
  "fulfillments": [
    {
      "id": "01BX5ZZKBKACTAV9WEVGEMMVRZ",
      "status": "PENDING",
      "assigned_location": {
        "id": "123e4567-e89b-12d3-a456-426614174000",
        "name": "Depósito Central"
      },
      "line_items": [],
      "tracking_info": {}
    }
  ]
}
```
*(Nota en el ejemplo oficial de `order.md`: `quantity` y `variant_id` en el primer item aparecen serializados como string `"1"` y `"426215948"`, y en el segundo item como enteros `1` y `1479416655`. El parser del Hub debe aceptar string o number).*

---

## 5. Webhooks (`webhook.md`)

### 5.1 Registro y gestión
- **Endpoints:** `GET /webhooks`, `GET /webhooks/{id}`, `POST /webhooks`, `PUT /webhooks/{id}`, `DELETE /webhooks/{id}`.
- **Requisitos:** La `url` debe ser **HTTPS** (no se permite `localhost` ni dominios de Tiendanube).
- **Scopes requeridos al crear/editar:**
  - Eventos `product/*` o `category/*` requieren `read_products` o `write_products`.
  - Eventos `order/*` requieren `read_orders` o `write_orders`.
  - Eventos `location/*` requieren `read_locations` (implícito con `products`).

**Ejemplo de registro (`POST /webhooks`):**
```json
{
  "event": "order/paid",
  "url": "https://api.mihub.com/webhooks/tiendanube"
}
```
Respuesta `201 Created`:
```json
{
  "created_at": "2013-06-01T15:12:15-03:00",
  "event": "order/paid",
  "id": 8901,
  "updated_at": "2013-06-01T15:12:15-03:00",
  "url": "https://api.mihub.com/webhooks/tiendanube"
}
```

### 5.2 Eventos disponibles en `2025-03`
> **Importante:** Todos los nombres de eventos de negocio van en **singular** (`order/created`, `product/updated`), no en plural (`orders/created`).

| Categoría | Eventos disponibles |
| --- | --- |
| **App** | `app/uninstalled`, `app/suspended`, `app/resumed` |
| **Order** | `order/created`, `order/updated`, `order/paid`, `order/packed`, `order/fulfilled`, `order/cancelled`, `order/edited`, `order/pending`, `order/voided`, `order/unpacked`, `order/in_preparation`, `order/custom_fields_updated`, `order/in_fraud_analysis` |
| **Product** | `product/created`, `product/updated`, `product/deleted` |
| **Product Variant** | `product_variant/custom_fields_updated` |
| **Location** | `location/created`, `location/updated`, `location/deleted` |
| **Fulfillment / Fulfillment Order** | `fulfillment/updated`, `fulfillment_order/status_updated`, `fulfillment_order/label_status_updated`, `fulfillment_order/label_created`, `fulfillment_order/label_deleted`, `fulfillment_order/tracking_event_created`, `fulfillment_order/tracking_event_updated`, `fulfillment_order/tracking_event_deleted` |
| **Otros** | `category/{created,updated,deleted}`, `customer/{created,updated,deleted,redact}`, `coupon/deleted`, `domain/updated`, `theme/updated`, `navigation/updated`, `shipping_carrier/*`, `shipping_carrier_option/*`, `app_subscription/updated`, `charge/{created,paid,failed}`, `subscription/updated`, `*_custom_field/*` |

**Webhooks obligatorios configurados en el Portal de Socios (privacidad / LGPD):**
1. `app/store_redact` (`{ "store_id": 123 }`) — Eliminar datos de tienda tras desinstalación.
2. `customer/redact` — Anonimizar/eliminar datos del consumidor.
3. `customers/data_request` — Reportar datos almacenados del consumidor.

**Comportamiento crítico de payloads y disparos:**
- **Payload minimalista (thin webhook):** Tiendanube **no envía el recurso completo**, solo el identificador:
  ```json
  {
    "store_id": 123456,
    "event": "product/updated",
    "id": 1948209,
    "event_launch_ts": 1700000000
  }
  ```
  (`event_launch_ts` viene en Unix segundos en la mayoría de los eventos, excepto `app/suspended`, `app/resumed` y `theme/updated`). El Hub siempre deberá hacer `GET /orders/{id}` o `GET /products/{id}` para hidratar el estado actual.
- **Duplicación `order/updated`:** Todos los eventos de orden excepto `order/created` también disparan `order/updated`. Suscribirse a `order/paid` + `order/updated` genera **2 webhooks por el mismo pago**; se recomienda suscribirse a eventos específicos (`order/created`, `order/paid`, `order/cancelled`, `order/edited`) o filtrar con cuidado.
- **`product/updated`:** Se dispara por cambios reales de stock (venta, cancelación con reposición, edición de orden, cambio en Admin/API en cualquier location — salvo stock infinito), precio, variantes, imágenes, nombre/descripción. **No** se dispara por descuentos de Promociones ni Metafields. Crear un producto puede enviar `product/updated` inmediatamente después de `product/created`.
- **`app/uninstalled`:** Al dispararse, Tiendanube elimina automáticamente todos los webhooks de esa app para esa tienda.
- **`app/suspended` / `app/resumed`:** Obligatorios según `erp-guide/guidelines.md` para frenar colas/sync de tiendas morosas y evitar tormentas de errores `402`.

### 5.3 Verificación de firma HMAC
- Header recibido: `x-linkedstore-hmac-sha256` (hexadecimal).
- Algoritmo: `HMAC-SHA256` sobre el **raw body** exacto (antes de parsear JSON) usando como clave el **`client_secret` de la app** (¡NO el `access_token` de la tienda!).
- Comparación en tiempo constante (`timingSafeEqual` / `hash_equals`). Si falla o falta el header, rechazar con `401`.

### 5.4 Timeout, política de reintentos y orden
- **Respuesta esperada:** Cualquier código `2XX` (`200`, `201`, etc.).
- **Timeout:** `webhook.md` especifica un timeout de **3 segundos** *(nota: `location.md` menciona 10 segundos; se debe diseñar para responder `< 500 ms` encolando asincrónicamente)*.
- **Política de reintentos (`webhook.md`):** Hasta **16 intentos** en 48 horas:
  - Primeros 4 reintentos: 1 inmediato tras el timeout, luego a los **~5 min**, **~10 min** y **~15 min**.
  - Siguientes: backoff exponencial multiplicando el intervalo previo por **1.4** durante las próximas **48 horas**.
- **Orden y entrega:** Sistema distribuido paralelo: **no garantiza orden de llegada** y puede entregar **duplicados** (*at-least-once*). Tiendanube exige explícitamente que el integrador implemente deduplicación/idempotencia, tratando cuerpos idénticos o reintentos como un único evento lógico (usando `(store_id, event, id, event_launch_ts)` o verificando contra el estado real vía `GET` cuando corresponda).

---

## 6. Rate Limits (`getting-started.md`, `api-usage.md`, `product-variant.md`)

### 6.1 Leaky Bucket general
- **Algoritmo:** Leaky Bucket aplicado **por par `(store_id, app_id)`** (no global a toda la app).
- **Cuota estándar:**
  - Capacidad del bucket (ráfaga máxima): **40 requests**.
  - Tasa de fuga / drenaje: **2 requests/segundo**.
- **Multiplicador por plan:** Tiendas en planes **Next** y **Evolution** multiplican el límite por **×10** (bucket de 400 requests, 20 req/s; detectable vía `GET /store` leyendo `plan_name`).
- **Error al exceder:** `429 Too Many Requests`.

### 6.2 Headers de respuesta
- `x-rate-limit-limit`: Tamaño total del bucket (ej. `40`).
- `x-rate-limit-remaining`: Requests restantes antes de llenar el bucket.
- `x-rate-limit-reset`: Milisegundos restantes para vaciar completamente el bucket.

### 6.3 Weighted Token Bucket en actualización de variantes (`product-variant.md`)
- Los endpoints de actualización de variantes (`PUT/PATCH /products/{id}/variants`, `PATCH /products/stock-price`, etc.) tienen además un **limitador Token Bucket Ponderado por peso del payload**.
- Factores que aumentan el costo en tokens: cantidad de variantes en el lote, cantidad de idiomas/traducciones incluidas y niveles de inventario (`inventory_levels`).
- **Recomendación oficial ante `429` en cargas masivas:** Dividir las operaciones en lotes más pequeños de variantes aunque el endpoint permita hasta 50 (`PATCH /products/stock-price`) o 1.000 (`PUT /products/{id}/variants`).

---

## 7. Impacto en nuestro modelo de dominio (`MVP_SCOPE.md`)

> **Nota sobre el archivo de alcance:** Al momento de este relevamiento, `/home/francisco/research/MVP_SCOPE.md` no existe aún en el workspace; se tomó como referencia complementaria el documento existente [mvp-architecture-notes.md](file:///home/francisco/research/research/market/ecommerce-multicanal-ar-latam/mvp-architecture-notes.md).

La especificación `2025-03` de Tiendanube impacta directamente en las entidades, flujos de sincronización e infraestructura del Hub Multicanal:

1. **Entidad `ChannelConnection` / `Store` (OAuth & Estado):**
   - Persistir `(channel = 'tiendanube', external_store_id = user_id, client_id, access_token, granted_scopes, plan_name, main_language, active_status)`.
   - Soportar tokens sin vencimiento pero invalidables por `app/uninstalled` o `401`, y estado `suspended` controlado por webhooks `app/suspended` / `app/resumed` y respuestas `402 Payment Required` para pausar las colas de salida de esa tienda sin quemar reintentos.

2. **Entidad `Product` & `Variant` (Desacople de IDs e i18n):**
   - **Tipos de ID:** Usar `BIGINT` (`Int64`) para `external_product_id`, `external_variant_id`, `external_order_id` y `external_line_item_id` (confirmado por `order.md`, `products.id` excede `int32`), y `TEXT`/`VARCHAR` para `external_location_id` (ULID de 26 caracteres).
   - **Internacionalización obligatoria:** Normalizar objetos i18n (`{"es": "..."}`) usando `main_language` de `GET /store` (o header `X-Main-Language`) al leer; al escribir en `PUT`/`POST`, mapear el texto maestro al idioma principal o enviar string plano con cuidado de no pisar traducciones si la tienda es multi-idioma.
   - **Re-vinculación de `variant_id`:** Como editar atributos en el Admin de Tiendanube **destruye y recrea los `variant_id`**, el modelo interno no puede usar `external_variant_id` como clave inmutable del catálogo. La entidad `VariantMapping` debe indexar por `sku` (cuando es único y no nulo) + `(external_product_id, external_variant_id)` y ejecutar una rutina de **reconciliación** en cada `product/updated` (incluyendo manejo del caso en que la variante recreada vuelva con `stock_management = false` / stock infinito).
   - **Productos simples ("variante virtual"):** Toda entidad `Product` en el Hub debe tener al menos 1 `Variant` asociada, porque en Tiendanube precio y stock viven siempre en `variants[]` incluso para productos sin atributos.
   - **Límite de 1.000 variantes y 3 atributos:** Validar estas cotas antes de intentar publicar productos desde otro canal (ej. ERP o WooCommerce) hacia Tiendanube.

3. **Entidad `Warehouse` / `Location` & `InventoryLevel` (Multi-CD obligatorio):**
   - El modelo de stock **no puede ser un único entero por SKU**; debe modelar `InventoryLevel(variant_id, location_id, available_stock, stock_management)`.
   - Al conectar una tienda Tiendanube, sincronizar `GET /locations` y mapear cada `location_id` (ULID) al depósito correspondiente en el Hub (o a la ubicación `is_default: true` si es single-location).
   - **Prohibido usar `variant.stock` para escrituras:** El adaptador de salida de Tiendanube debe escribir siempre sobre `inventory_levels` (vía `PATCH /products/stock-price` para lotes <= 50 variantes o `PUT /products/{product_id}/variants/{id}`) para conservar la certificación **Multi-Inventory Ready**.
   - **Manejo explícito de stock infinito (`stock_management: false`):** Definir una regla en el Hub cuando una variante de Tiendanube tenga `stock: null` (`stock_management: false`), ya que canales como Mercado Libre no admiten stock ilimitado.

4. **Entidad `Order` & `Fulfillment` (Ingesta, bucle MeLi y stock):**
   - **Prevención de doble descuento / bucle Tiendanube ↔ Mercado Libre:** El campo `order.storefront` puede valer `"meli"` si el comerciante tiene activa la integración nativa de Tiendanube con MeLi. El normalizador del Hub **debe detectar `storefront === "meli"`** (y permitir ignorarlo o vincularlo según configuración del seller) para no importar dos veces la misma venta ni descontar stock doblemente.
   - **Normalización de line items:** Agrupar `order.products[]` por `(variant_id, sku)` sumando `quantity` (aceptando tanto `string` como `number` en el parser), contemplando que dos ítems idénticos con distintas `properties` llegan como líneas separadas.
   - **Descuento por ubicación:** Consultar `GET /orders/{id}?aggregates=fulfillment_orders` para leer `fulfillments[].assigned_location.id` y descontar stock exactamente del depósito asignado (con backoff/retry si `fulfillments` llega temporalmente vacío `[]`).
   - **Cancelaciones y ediciones:** Escuchar `order/cancelled` (reponer stock si corresponde) y `order/edited` (recalcular diferencias de ítems/cantidades contra la orden ya ingerida).

5. **Pipeline de Webhooks, Colas y Rate Limiting:**
   - **Thin-webhook + Hydration:** El endpoint `/webhooks/tiendanube` solo valida `x-linkedstore-hmac-sha256` contra el raw body usando `client_secret`, responde `200 OK` en `< 500 ms` (muy por debajo del timeout de 3s) y encola en BullMQ/SQS.
   - **Idempotencia + Desorden:** Dado que los webhooks son *at-least-once*, desordenados y `order/updated` duplica eventos específicos, suscribirse únicamente a eventos atómicos necesarios (`order/created`, `order/paid`, `order/cancelled`, `order/edited`, `product/created`, `product/updated`, `product/deleted`, `location/*`, `app/suspended`, `app/resumed`, `app/uninstalled`). Usar `idempotency_key` determinística para eventos de orden (ej. `tn:{store_id}:order:{id}:{event}:{event_launch_ts}` más lock transaccional por `order_id` al hidratar estado actual) y *debouncing/coalescing* por `(store_id, product_id)` para ráfagas de `product/updated`.
   - **Rate Limiter por `(store_id, app_id)`:** Configurar el worker de salida de Tiendanube con limitador Leaky Bucket en Redis a **2 req/s (burst 40)** por tienda (escalable ×10 si `plan_name` es Next/Evolution), lectura adaptativa de `x-rate-limit-remaining` / `x-rate-limit-reset`, y batching conservador en `PATCH /products/stock-price` (p. ej. 10–25 variantes por request en lugar de 50 si llevan múltiples `inventory_levels`) para evitar `429` del Weighted Token Bucket.
