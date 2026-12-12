# `PublishedVariant`

Correspondencia exacta entre una `Variant` interna y su variante/ítem publicado en la tienda externa. **El vínculo real se mantiene por ID externo (`external_variant_id`), no por SKU.**

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `published_product_id` | UUID / BigInt | **FK → `PublishedProduct.id`** | Publicación externa padre. |
| `product_id` | UUID / BigInt | **FK compuesta** | Producto canónico (garantiza que `variant_id` y `published_product_id` pertenezcan al mismo `Product`). |
| `variant_id` | UUID / BigInt | **FK → `Variant.id`** | Variante canónica interna. |
| `external_variant_id` | string | Nullable | `variant.id` en TN / `variation_id` en ML (`null` en ítems simples de ML). |
| `external_sku` | string | Nullable | `variant.sku` en TN / atributo `SELLER_SKU` en ML. |
| `size_grid_row_id` | string | Nullable | ID de fila en la Guía de Talles (`SIZE_GRID_ROW_ID`) de MercadoLibre para indumentaria. |
| `price_override` | decimal | Nullable | Precio específico para esta tienda. Si es `null`, usa `Variant.price`. |
| `sync_status` | enum | Not Null | `linked` \| `pending` \| `error`. |

## Constraints
- **`FOREIGN KEY (published_product_id, product_id) REFERENCES PublishedProduct(id, product_id)`** y **`FOREIGN KEY (variant_id, product_id) REFERENCES Variant(id, product_id)`:** Impide vincular una variante de un producto A dentro de una publicación del producto B.
- **`UNIQUE (published_product_id, variant_id)`:** Evita duplicar la misma variante interna en una publicación.
- **`UNIQUE (published_product_id, external_variant_id) WHERE external_variant_id IS NOT NULL`:** Índice único parcial que evita duplicar IDs externos sin bloquear ítems simples con `NULL`.
- **`CHECK (price_override IS NULL OR price_override >= 0)`**

## Relaciones
- **Pertenece a un `PublishedProduct` (`N : 1`)** y a una **`Variant` (`N : 1`)**.

## ¿Por qué se diseñó así?
- **Vínculo por ID externo, nunca por SKU:** El SKU puede cambiar, repetirse en Tiendanube o faltar en MercadoLibre. El `external_variant_id` es inmutable; así, cuando entra un webhook de venta, siempre sabés exactamente qué `Variant` interna descontar.
- **`external_variant_id` nullable:** En MercadoLibre, los ítems simples sin variaciones no tienen `variation_id`; permitir `null` cubre ambos casos sin hacks.
- **`price_override`:** Permite cobrar distinto por canal (ej. más caro en MercadoLibre por comisiones) manteniendo `Variant.price` como referencia base.
- **`sync_status` (`linked` | `pending` | `error`):** Permite importar catálogos existentes y dejar en bandeja de entrada los productos que no matchearon por SKU para que el vendedor los vincule a mano.

## Reglas y limitaciones externas
- **MercadoLibre (`mercadolibre_research.md` §2.2, `adr_001_catalog_and_pricing_split.md`):** Ítems simples sin variaciones no tienen `variation_id` (`external_variant_id = null`); el SKU vive en el atributo editable `SELLER_SKU`.
- **Tiendanube (`tienda_nuberesearch.md` §2.2):** Siempre existe al menos 1 variante con `variant.id` propio; `variant.sku` no es obligatorio ni garantizado único.

## Ejemplo
La variación *"Negra - M"* dentro de la publicación de MercadoLibre (`external_variant_id: 17823456789`) queda vinculada a tu variante interna `REM-NEG-M`. Acá podés definir un `price_override` de `$17.500` para MercadoLibre (cubriendo la comisión del marketplace) mientras en Tiendanube se sigue vendiendo al precio base de `$15.000`. Cuando entra un webhook de venta de MercadoLibre con ese ID de variación, el Hub busca acá, encuentra tu variante interna `REM-NEG-M` al instante y descuenta el stock aunque alguien haya editado el SKU en el panel de ML.
