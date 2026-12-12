# `ConnectedWarehouse`

Correspondencia entre un `Warehouse` interno y el depósito externo de una `ConnectedStore`.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `connected_store_id` | UUID / BigInt | **FK → `ConnectedStore.id`** | Tienda externa asociada. |
| `warehouse_id` | UUID / BigInt | **FK → `Warehouse.id`** | Depósito interno del Hub. |
| `external_warehouse_id` | string | Not Null | `location.id` en TN / `network_node_id` o tipo en ML. |
| `warehouse_type` | enum | Nullable | En ML: `selling_address` \| `seller_warehouse` \| `meli_facility`. |
| `is_read_only` | boolean | Not Null, Default `false` | `true` para **Full (`meli_facility`)** en ML (no editable vía API). |
| `last_x_version` | bigint | Nullable | Último header `x-version` recibido de ML para control optimista (`GET -> PUT`). |

## Constraints
- **`UNIQUE (connected_store_id, warehouse_id)`:** Un depósito interno se mapea como máximo una vez por tienda conectada.
- **`UNIQUE (connected_store_id, external_warehouse_id)`:** Evita duplicar el mismo depósito externo dentro de una tienda.

## Relaciones
- **Pertenece a una `ConnectedStore` (`N : 1`)** y a un **`Warehouse` (`N : 1`)**.

## ¿Por qué se diseñó así?
- **`is_read_only`:** En MercadoLibre, el inventario en **Full (`meli_facility`)** solo se modifica enviando mercadería física a sus centros de distribución; intentar hacer `PUT` vía API falla. Este flag le avisa al Adapter que nunca intente escribir ahí.
- **`last_x_version`:** MercadoLibre exige control de concurrencia optimista mediante el header `x-version` en `User Products` (`GET -> PUT`, con `409 Conflict` si está viejo). Persistirlo por depósito conectado evita `GET` innecesarios y facilita el retry ante conflictos.

## Reglas y limitaciones externas
- **MercadoLibre (`mercadolibre_research.md` §3, §3.1):** `meli_facility` (Full) es solo lectura vía API; `selling_address` y `seller_warehouse` requieren el header `x-version` en cada `PUT /user-products/{id}/stock/...` (`400` si falta, `409 Conflict` si está desactualizado).
- **Tiendanube (`tienda_nuberesearch.md` §3.1):** Multi-Inventario opera sobre `Location` (`location.id`) sin control optimista por `x-version`.

## Ejemplo
Vincula tu depósito interno `"Principal"` con el depósito de origen (`selling_address`) que tenés configurado en MercadoLibre para envíos Flex. Cada vez que tu Hub actualiza el stock en MercadoLibre, usa el `last_x_version` guardado acá para cumplir con el control optimista (`GET -> PUT`) y evitar pisar ventas concurrentes. Si el vendedor también tuviera mercadería en **Full (`meli_facility`)**, ese `ConnectedWarehouse` se marca con `is_read_only = true` para que tu Hub nunca intente sobreescribir el stock que administra MercadoLibre.
