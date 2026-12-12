# `ProductOption`

Define un eje de variación de un `Product` dentro del **Dominio Canónico** (ej. `"Color"`, `"Talle"`, `"Capacidad"`).

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `product_id` | UUID / BigInt | **FK → `Product.id`** | Producto al que pertenece el eje. |
| `name` | string | Not Null | Nombre del eje (ej. `"Color"`, `"Talle"`). |
| `position` | integer | Not Null | Orden del eje (1, 2, 3...). |

## Constraints
- **`UNIQUE (id, product_id)`:** Habilita la FK compuesta desde `VariantOptionValue`.
- **`UNIQUE (product_id, name)`:** No puede haber dos ejes con el mismo nombre en un producto.
- **`UNIQUE (product_id, position)`:** Garantiza un orden determinístico.
- **`CHECK (position > 0)`**

## Relaciones
- **Pertenece a un `Product` (`N : 1`):** `ProductOption.product_id → Product.id`.
- **Tiene muchos `VariantOptionValue` (`1 : N`):** Valores concretos asignados en cada variante.

## Reglas y limitaciones externas
- **Tiendanube (`tienda_nuberesearch.md` §2.2):** Admite hasta **3 atributos** por producto y exige que `Variant.values[]` respete exactamente el mismo orden (`position`) que `Product.attributes[]`.
- **MercadoLibre (`mercadolibre_research.md` §2.2):** Los ejes de variación deben mapearse a atributos con tag `allow_variations` de la categoría (ej. `COLOR`, `SIZE`).
