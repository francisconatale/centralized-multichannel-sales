# `ProductImage`

Imagen canónica de un `Product` (o de una `Variant` específica) alojada en el storage/CDN propio del Hub.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `product_id` | UUID / BigInt | **FK → `Product.id`** | Producto al que pertenece la imagen. |
| `variant_id` | UUID / BigInt | Nullable, **FK → `Variant.id`** | Si es `null`, aplica al producto general; si tiene valor, es foto específica de esa variante. |
| `url` | string | Not Null | URL de la imagen original en el storage/CDN del Hub. |
| `position` | integer | Not Null | Orden de visualización (`1` = imagen principal). |
| `alt_text` | string | Nullable | Texto alternativo (SEO en Tiendanube). |

## Constraints
- **`UNIQUE (product_id, position)`:** Garantiza un orden determinístico sin posiciones duplicadas.
- **`CHECK (position > 0)`**
- **`FOREIGN KEY (variant_id, product_id) REFERENCES Variant(id, product_id)`** *(cuando `variant_id IS NOT NULL`)*: Impide asociar una imagen a una variante de otro producto.

## Relaciones
- **Pertenece a un `Product` (`N : 1`)** y opcionalmente a una **`Variant` (`N : 1`)**.
- **Se mapea a muchos `PublishedImage` (`1 : N`):** Puntero externo en cada tienda conectada.

## Reglas y limitaciones externas
- **Tiendanube (`product-image.md`):** Máximo **250 imágenes** por producto, hasta **10 MB** (`.gif`, `.jpg`, `.png`, `.webp`; `.avif` vía `store_media_uuid`). `position = 1` es la principal.
- **MercadoLibre (`trabajar-con-imagenes`):** Máximo **10 MB** (`JPG`, `JPEG`, `PNG` RGB); mínimo `500x500 px`, ideal `1200x1200 px` (`> 800 px` activa zoom). Límite por categoría (`max_pictures_per_item` y `max_pictures_per_item_var`).
