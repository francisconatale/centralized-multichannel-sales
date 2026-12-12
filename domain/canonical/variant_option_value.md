# `VariantOptionValue`

Valor concreto de una `Variant` para un `ProductOption` específico (ej. `Color = "Negro"`, `Talle = "M"`).

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `product_id` | UUID / BigInt | **FK compuesta** | Producto canónico (garantiza consistencia entre variante y opción). |
| `variant_id` | UUID / BigInt | **FK → `Variant.id`** | Variante a la que pertenece el valor. |
| `product_option_id` | UUID / BigInt | **FK → `ProductOption.id`** | Eje de variación (ej. `"Color"`). |
| `value` | string | Not Null | Valor elegido (ej. `"Negro"`, `"M"`). |

## Constraints
- **`FOREIGN KEY (variant_id, product_id) REFERENCES Variant(id, product_id)`** y **`FOREIGN KEY (product_option_id, product_id) REFERENCES ProductOption(id, product_id)`:** Impide asignar una opción de otro producto a una variante.
- **`UNIQUE (variant_id, product_option_id)`:** Cada variante tiene un único valor por eje.

## Relaciones
- **Pertenece a una `Variant` (`N : 1`)** y a un **`ProductOption` (`N : 1`)**.
