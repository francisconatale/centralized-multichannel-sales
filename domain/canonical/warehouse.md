# `Warehouse`

Depósito físico o lógico donde reside el inventario del vendedor.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `name` | string | Not Null | Nombre del depósito (ej. `"Principal"`). |
| `is_default` | boolean | Not Null, Default `false` | Indica el depósito por defecto para el MVP. |

## Constraints
- **`UNIQUE (is_default) WHERE is_default = true`:** Índice único parcial que garantiza un único depósito por defecto en el sistema.

## Relaciones
- **Almacena muchos `WarehouseStock` (`1 : N`):** Cantidad disponible de cada variante en este depósito.
- **Se vincula con muchos `ConnectedWarehouse` (`1 : N`):** Vínculo con los depósitos de cada tienda conectada.

## ¿Por qué se diseñó así?
- **1 `Warehouse` por defecto en el MVP:** Para arrancar rápido, el vendedor no necesita configurar depósitos en la UI; opera contra `"Principal"` de forma transparente.
- **Preparado para escalar sin migraciones:** MercadoLibre ya separa stock de Full (`meli_facility`) del stock propio (`selling_address` / `seller_warehouse`), y Tiendanube soporta Multi-Ubicación. Tener `Warehouse` desde el día 1 permite sumar depósitos después sin tocar `Variant`.

## Ejemplo
Al empezar en el MVP, tu Hub crea automáticamente un único depósito llamado `"Principal"` (`is_default = true`) que el vendedor ni siquiera ve en pantalla, así no tiene que configurar nada para empezar a vender. Si más adelante el vendedor crece y empieza a mandar mercadería a **Full de MercadoLibre** o abre una segunda sucursal, simplemente se agrega un nuevo `Warehouse` (ej. `"Full ML"` o `"Local Palermo"`) sin tener que cambiar la estructura de productos ni variantes.
