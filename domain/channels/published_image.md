# `PublishedImage`

Puntero de traducción entre una `ProductImage` interna y su recurso subido en una `ConnectedStore` externa. **La fuente de verdad sigue siendo `ProductImage` en el Hub.**

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `connected_store_id` | UUID / BigInt | **FK → `ConnectedStore.id`** | Tienda externa donde se subió la imagen. |
| `product_image_id` | UUID / BigInt | **FK → `ProductImage.id`** | Imagen canónica interna. |
| `external_image_id` | string | Not Null | `picture_id` en MercadoLibre / `image.id` en Tiendanube. |

## Constraints
- **`UNIQUE (connected_store_id, product_image_id)`:** Evita subir la misma imagen más de una vez a la misma tienda.

## Relaciones
- **Pertenece a una `ConnectedStore` (`N : 1`)** y a una **`ProductImage` (`N : 1`)**.

## ¿Por qué se diseñó así?
- **Evita re-subir en cada edición:** En MercadoLibre las imágenes se suben vía `POST /pictures/items/upload` y se reutiliza el `picture_id` en `picture_ids[]`.
- **Permite borrar o reordenar afuera:** En Tiendanube se necesita `image.id` para `PUT` / `DELETE /products/{id}/images/{image_id}`.
