# `PublishedProduct`

Representación de un `Product` interno publicado en una `ConnectedStore` (un producto de Tiendanube o un Ítem de MercadoLibre).

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `connected_store_id` | UUID / BigInt | **FK → `ConnectedStore.id`** | Tienda externa donde está publicado. |
| `product_id` | UUID / BigInt | **FK → `Product.id`** | Producto canónico interno. |
| `external_product_id` | string | Not Null | `product.id` en TN / `item.id` (ej. `MLA...`) en ML. |
| `category_id` | string | Nullable | Categoría obligatoria en MercadoLibre. |
| `size_grid_id` | string | Nullable | ID de Guía de Talles (`SIZE_GRID_ID`) en MercadoLibre para indumentaria/moda. |
| `external_categories` | jsonb | Nullable | Lista de IDs de categorías en Tiendanube (`categories[]`). |
| `user_product_id` | string | Nullable | ID de User Product en ML (para stock distribuido). |

## Constraints
- **`UNIQUE(connected_store_id, external_product_id)`**
- **`UNIQUE(id, product_id)`:** Habilita la FK compuesta desde `PublishedVariant` para asegurar consistencia de producto.
- **`ON DELETE RESTRICT`:** En `product_id` y `connected_store_id` si existen publicaciones activas.

## Relaciones
- **Pertenece a una `ConnectedStore` (`N : 1`)** y a un **`Product` (`N : 1`)**.
- **Contiene muchos `PublishedVariant` (`1 : N`):** Variantes de esa publicación.

## ¿Por qué se diseñó así?
- **Aísla metadatos propios de cada plataforma:** `category_id` y `user_product_id` son conceptos exclusivos de MercadoLibre (necesarios para publicar variaciones y manejar stock distribuido), que no tienen sentido en `Product` ni en Tiendanube.
- **Permite múltiples publicaciones por `Product`:** Si un producto tuyo tiene variantes con distinto precio, en Tiendanube vive en 1 `PublishedProduct`, pero en MercadoLibre (que exige precio único por publicación) puede requerir dividirlo en más de un `PublishedProduct`.

## Reglas y limitaciones externas
- **MercadoLibre (`mercadolibre_research.md` §2.1, §2.2, §3; `adr_001_catalog_and_pricing_split.md`):** Precio único por publicación (en VIP/checkout se muestra y cobra el más alto); `category_id` obligatorio; `user_product_id` necesario para stock distribuido; máximo **100 variaciones** por publicación (**250** en Moda, Autopartes y Accesorios para celulares).
- **Tiendanube (`tienda_nuberesearch.md` §2.2, §2.3):** Permite precios distintos por variante dentro de un mismo producto y hasta **1.000 variantes**.

## Ejemplo
Tu producto interno *"Remera Básica de Algodón"* se publica en MercadoLibre bajo la publicación `MLA1456789012` (con su `category_id` de ropa y su `user_product_id` para manejar stock) y en Tiendanube bajo el producto `987654`. Eso genera dos `PublishedProduct` distintos que apuntan al mismo `Product` interno. Si en algún momento un producto tiene variantes con distinto precio, en Tiendanube sigue siendo 1 `PublishedProduct`, pero en MercadoLibre (que exige precio único por publicación) el Adapter puede dividirlo en 2 `PublishedProduct` separados.

## Comparación práctica: ¿cuántos registros quedan en la DB?
Supongamos **1 `Product`** (*Remera*) con **3 `Variant`** (*Talle S*, *Talle M*, *Talle XXL*) publicado en Tiendanube y MercadoLibre:

| Escenario | En tu Hub (Canónico) | En Tiendanube | En MercadoLibre |
| --- | --- | --- | --- |
| **Mismo precio** (todas a `$15.000`) | `1 Product`<br>`3 Variant` | `1 PublishedProduct`<br>`3 PublishedVariant` | `1 PublishedProduct`<br>`3 PublishedVariant` |
| **Precios distintos** (*S* y *M* a `$15.000`, *XXL* a `$18.000`) | `1 Product`<br>`3 Variant` | `1 PublishedProduct`<br>`3 PublishedVariant` | `2 PublishedProduct`<br>(`2 PublishedVariant` en el de `$15.000` + `1 PublishedVariant` en el de `$18.000`) |
