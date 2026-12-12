# `WarehouseStock`

Representa la cantidad disponible de una `Variant` específica en un `Warehouse` específico.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `variant_id` | UUID / BigInt | **FK → `Variant.id`** | Variante inventariada. |
| `warehouse_id` | UUID / BigInt | **FK → `Warehouse.id`** | Depósito donde se encuentra el stock. |
| `quantity` | integer | Not Null, Default `0` | Cantidad disponible actual. |

## Constraints
- **`UNIQUE(variant_id, warehouse_id)`:** No puede haber dos registros de stock para la misma variante en el mismo depósito.
- **`CHECK (quantity >= 0)`:** Impide stock negativo en base de datos.
- **`ON DELETE RESTRICT`:** En `variant_id` y `warehouse_id` para evitar borrar variantes o depósitos con inventario asociado.

## Relaciones
- **Pertenece a una `Variant` (`N : 1`):** `WarehouseStock.variant_id → Variant.id`.
- **Pertenece a un `Warehouse` (`N : 1`):** `WarehouseStock.warehouse_id → Warehouse.id`.

## ¿Por qué se diseñó así?
- **Tabla intermedia `Variant × Warehouse`:** Modela la realidad física: un mismo SKU puede tener 10 unidades en tu depósito propio y 5 en Full de MercadoLibre.
- **Constraint `UNIQUE(variant_id, warehouse_id)`:** Garantiza una única fuente de verdad por depósito y evita duplicados que causarían sobreventa o desincronización al descontar stock por webhooks.

## Ejemplo
Es el cruce exacto que responde *"¿cuántas unidades tengo de esta variante en este depósito?"*: por ejemplo, **12 unidades** de *"Remera Negra Talle M"* en el depósito `"Principal"`. Cuando entra una venta desde Tiendanube por 2 unidades, tu Hub descuenta acá (pasa a 10) y automáticamente le avisa a MercadoLibre que ahora quedan 10. Si en el futuro el vendedor usa Full, tendrá otra fila aparte diciendo *"5 unidades en Full ML"*, totalmente independiente de las 10 que tiene en su depósito propio.
