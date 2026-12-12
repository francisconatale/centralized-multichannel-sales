# Investigación Técnica: MercadoLibre API

**Fecha de relevamiento:** 2026-12-12  
**Base URL:** `https://api.mercadolibre.com` (ej. `/users/me`, `/items`, `/orders/{id}`, `/user-products/{id}/stock`)  
**Fuentes oficiales verificadas (`mercadolibre-devsite`):**
- `autenticacion-y-autorizacion`
- `variaciones`
- `stock-distribuido`
- `gestiona-ventas`, `envios`, `gestion-packs`
- `productos-recibe-notificaciones`
- `rate-limit-error-429`

---

## 1. Autenticación (OAuth 2.0)

### 1.1 Flujo Authorization Code (`autenticacion-y-autorizacion`)
MercadoLibre implementa **OAuth 2.0** con `grant_type=authorization_code` (Server Side) y soporte opcional de **PKCE** (`code_challenge`, `code_challenge_method`: `S256` o `plain`):

1. **Inicio de autorización:** Redirigir al vendedor a la URL de autorización del país correspondiente (ej. Argentina `MLA`):
   ```
   https://auth.mercadolibre.com.ar/authorization?response_type=code&client_id=$APP_ID&redirect_uri=$YOUR_URL&state=$STATE&scope=$SCOPE_1%20$SCOPE_2
   ```
   - `redirect_uri`: debe coincidir **exactamente** con el registrado en la app (sin parámetros variables; usar `state` para contexto CSRF/sesión).
   - `scope` (opcional): permisos separados por espacio (`%20`). Si se omite, solicita todos los permisos asignados a la app.
   - **Restricción de rol:** El usuario que autoriza debe ser **administrador** de la cuenta. Si es operador/colaborador, falla con `invalid_operator_user_id`.
2. **Callback con `code`:** MercadoLibre redirige a `$YOUR_URL?code=$SERVER_GENERATED_AUTHORIZATION_CODE`.
3. **Intercambio por `access_token`:** `POST` con `Content-Type: application/x-www-form-urlencoded` (no JSON):

```bash
curl -X POST \
  -H 'accept: application/json' \
  -H 'content-type: application/x-www-form-urlencoded' \
  'https://api.mercadolibre.com/oauth/token' \
  -d 'grant_type=authorization_code' \
  -d 'client_id=$APP_ID' \
  -d 'client_secret=$SECRET_KEY' \
  -d 'code=$SERVER_GENERATED_AUTHORIZATION_CODE' \
  -d 'redirect_uri=$REDIRECT_URI'
```

**Respuesta documentada (`200 OK`):**
```json
{
  "access_token": "APP_USR-123456-090515-8cc4448aac10d5105474e1351-1234567",
  "token_type": "bearer",
  "expires_in": 10800,
  "scope": "offline_access read write",
  "user_id": 1234567,
  "refresh_token": "TG-5b9032b4e23464aed1f959f-1234567"
}
```

### 1.2 Ciclo de vida del token y `refresh_token`
- **Expiración corta (6 horas):** A diferencia de Tiendanube, el `access_token` expira a las **6 horas** de su emisión.
- **`refresh_token` de uso único:** Cada renovación devuelve un nuevo `access_token` (válido por 6 horas más) y un **nuevo `refresh_token`**, invalidando inmediatamente el `refresh_token` anterior. Solo se puede usar el último `refresh_token` generado y únicamente por el `client_id` asociado.
- **Renovación:**
```bash
curl -X POST \
  -H 'accept: application/json' \
  -H 'content-type: application/x-www-form-urlencoded' \
  'https://api.mercadolibre.com/oauth/token' \
  -d 'grant_type=refresh_token' \
  -d 'client_id=$APP_ID' \
  -d 'client_secret=$SECRET_KEY' \
  -d 'refresh_token=$REFRESH_TOKEN'
```
- **Eventos de invalidación anticipada:**
  - Cambio de contraseña del usuario.
  - Actualización del `Client Secret` de la aplicación.
  - Revocación de permisos por parte del usuario.
  - Inactividad de la app contra `https://api.mercadolibre.com/` durante **4 meses**.

### 1.3 Headers obligatorios en cada request
| Header | Obligatoriedad | Valor |
| --- | --- | --- |
| `Authorization` | **Obligatorio** | `Bearer {access_token}` |
| `Content-Type` | **Obligatorio en `POST`/`PUT`** | `application/x-www-form-urlencoded` en `/oauth/token`; `application/json` en recursos REST. |

---

## 2. Items, Variaciones y Categorías

### 2.1 Modelo de Publicación (`/items`)
- En MercadoLibre, la entidad comercializable es el **Item** (`MLA...`, `MLB...`, etc.), asociado a una categoría (`/categories/{category_id}/attributes`) que define qué atributos son obligatorios (`required = true`), cuáles habilitan variaciones (`allow_variations`) y cuáles describen cada variante (`variation_attribute`).
- **Límite de variaciones (`max_variations_allowed`):** Hasta **100 variaciones** por publicación en general, y **250** en categorías de Moda, Accesorios para celulares y Autopartes.

### 2.2 Reglas de negocio clave en Variaciones (`variaciones`)
- **SKU (`SELLER_SKU`):** La forma oficial de almacenar el SKU en ítems y variaciones es mediante el atributo `SELLER_SKU` (no `seller_custom_field`, que queda para uso interno legacy sin relación entre sí). Cuando `SELLER_SKU` está cargado, aparece tanto en `/items` como en `/orders`.
- **Precio único por publicación:** El precio debe ser el mismo para todas las variaciones. Aunque la API permita enviar precios distintos por variación, en la página de producto (VIP) solo se muestra el precio más alto y ese es el que se cobra en el checkout.
- **Atributos de variación:**
  - `attribute_combinations`: atributos con tag `allow_variations` (ej. `COLOR`, `SIZE`); deben enviarse los mismos ejes en todas las variaciones.
  - `attributes` (por variación): atributos propios de cada variante con tag `variation_attribute` (ej. código de barras `EAN`).

---

## 3. Inventory & Stock (User Products, Stock Distribuido y Multi-Origen)

MercadoLibre gestiona el inventario moderno a través de **User Products** (`/user-products/{user_product_id}/stock`) y tres tipologías de `stock_locations`:

| `location.type` | Caso de uso | Gestor del stock | ¿Editable vía API? |
| --- | --- | --- | --- |
| `meli_facility` | Depósitos de Fulfillment (Full) | Mercado Libre | **No** (solo enviando mercadería a Full) |
| `selling_address` | Depósito origen del vendedor (Cross Docking, `xd_drop_off`, Flex) | Vendedor | **Sí**, en sites con stock distribuido Full/Flex (`MLA`, `MLC`) |
| `seller_warehouse` | Múltiples depósitos del vendedor (`network_node_id`, `store_id`) | Vendedor | **Sí**, si tiene Multi-Origen activo (`warehouse_management`) |

### 3.1 Consulta y actualización de stock (`stock-distribuido`)
- **Consultar stock:** `GET /user-products/{USER_PRODUCT_ID}/stock`
  - Un mismo User Product puede tener hasta dos tipologías activas: `(selling_address + meli_facility)` o `(seller_warehouse + meli_facility)`.
- **Control de concurrencia optimista (`x-version`):**
  - El `GET .../stock` devuelve el header **`x-version`** (entero `long`).
  - Es **obligatorio** enviar `x-version` en los `PUT` de actualización (`PUT /user-products/{id}/stock/type/selling_address` o `PUT /user-products/{id}/stock/type/seller_warehouse`).
  - Si falta `x-version`: responde `400 Bad Request`.
  - Si `x-version` está desactualizado: responde **`409 Conflict`**, obligando a re-consultar `GET .../stock` para obtener la versión vigente.
- **Sin multi-origen activo:** Se actualiza `available_quantity` mediante `PUT /items/{item_id}` y MercadoLibre sincroniza automáticamente el stock de los ítems asociados al mismo `user_product_id`.
- **Independencia Full vs Local:** Una venta por Full descuenta únicamente de `meli_facility`; una venta por Flex o Cross Docking descuenta de `selling_address` o `seller_warehouse`.

---

## 4. Orders, Packs & Shipments

### 4.1 Órdenes (`GET /orders/{order_id}`)
- **`date_closed`:** Marca la confirmación de la orden (cuando pasa por primera vez a `confirmed` / `paid` y se descuenta el stock del ítem).
- **Estructura relevante:**
  - `id`, `status` (ej. `paid`), `status_detail`, `total_amount`, `currency_id`.
  - `order_items[]`: `item.id`, `item.title`, `item.variation_id`, `item.variation_attributes`, `quantity`, `unit_price`, `currency_id`.
  - `buyer.id`, `seller.id`, `payments[]`, `shipping.id`, `tags[]`, `context` (`channel`, `site`, `flows`).
- **Envíos (`/shipments/{shipment_id}`):** Contiene el detalle logístico necesario para despachar y cerrar la transacción.
- **Packs (`/packs`):** Agrupa órdenes de carrito / múltiples ítems en una misma compra.

---

## 5. Webhooks / Notificaciones (`productos-recibe-notificaciones`)

- **Configuración:** Se define una **Callback URL** pública (HTTP `POST`) y los **tópicos** deseados desde el Gestor de Aplicaciones (con soporte gradual para subtópicos/filtros).
- **Tópicos clave para el Hub:**
  - `orders_v2` (recomendado): creación y modificaciones en ventas confirmadas.
  - `orders feedback`: creación/modificación de calificaciones.
  - `messages` (`created`, `read`): mensajería post-venta.
- **Modelo tipo puntero (thin payload):** Las notificaciones de MercadoLibre **no** incluyen el objeto completo; envían una referencia que el integrador debe consultar vía `GET`:
```json
{
  "resource": "/orders/2195160686",
  "user_id": 468424240,
  "topic": "orders_v2",
  "application_id": 5503910054141466,
  "attempts": 1,
  "sent": "2019-10-30T16:19:20.129Z",
  "received": "2019-10-30T16:19:20.106Z"
}
```
- **Zona horaria:** Todas las marcas de tiempo de notificaciones están en **UTC**.

---

## 6. Rate Limits (`rate-limit-error-429`)

- **Alcance:** El rate limit se aplica principalmente por **`Client ID`** (aplicación) y por endpoint, sin considerar el tamaño del payload.
- **Respuesta ante exceso:** `429 Too Many Requests`.
- **Buenas prácticas oficiales:**
  - Implementar **backoff exponencial con jitter** y reducir concurrencia.
  - Consolidar operaciones por `user_product` y usar batching donde el endpoint lo soporte.
  - En búsquedas con `scroll_id`, consumir todas las páginas dentro del tiempo de vigencia y **nunca** mezclar `scroll_id` con `offset`/`limit` en el mismo request.

---

## 7. Impacto en nuestro modelo de dominio (`MVP_SCOPE.md`)

| Dimensión | Tiendanube (`2025-03`) | MercadoLibre API | Impacto en el Hub |
| --- | --- | --- | --- |
| **Auth / Tokens** | `access_token` sin expiración temporal | Expira cada **6h** + `refresh_token` de **uso único** | Requiere job/lock distribuido de refresh para evitar race conditions que invaliden el `refresh_token`. |
| **Catálogo / Variantes** | `Product` + `Variant` (hasta 1.000 variantes, precios distintos por variante) | `Item` + `Variations` (100/250 max, **precio único** en VIP) | Validar coherencia de precio único al publicar variaciones en ML y mapear SKU sobre atributo `SELLER_SKU`. |
| **Inventario** | `Location` + `inventory_levels` (delta/replace) | `User Product` + `stock_locations` (`meli_facility` read-only, `selling_address` / `seller_warehouse` con **`x-version`**) | Implementar ciclo `GET -> x-version -> PUT` con retry ante `409 Conflict` y excluir `meli_facility` de escrituras. |
| **Webhooks** | Payload con IDs/eventos por tienda | Puntero (`resource`) en UTC | Cola de ingesta que resuelva `GET {resource}` respetando rate limits por `Client ID`. |
