# `Product`

Ficha conceptual del artículo dentro del **Dominio Canónico** del Hub. Agrupa la información descriptiva común y **no tiene precio ni stock propio**.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `title` | string | Not Null | Nombre principal del producto. |
| `description` | text | Nullable | Descripción (puede incluir HTML). |
| `brand` | string | Nullable | Marca del producto. |
| `attributes` | jsonb | Nullable | Atributos descriptivos generales de la ficha (ej. `{"gender": "Hombre", "material": "Algodón"}`). |
| `created_at` | timestamp | Not Null | Fecha de creación. |
| `updated_at` | timestamp | Not Null | Última modificación. |

## Relaciones
- **Tiene muchas `ProductOption` (`1 : N`):** Ejes de variación del producto (ej. `Color`, `Talle`).
- **Tiene muchas `Variant` (`1 : N`):** Todo producto tiene al menos 1 variante (incluso si es un producto simple sin opciones).
- **Se mapea a muchos `PublishedProduct` (`1 : N`):** Un mismo `Product` puede estar publicado en Tiendanube, en MercadoLibre, o en múltiples cuentas.

```mermaid
flowchart LR
    Product["Product<br/>(Ficha, brand, attributes)"]
    ProductOption["ProductOption<br/>(Ejes: Color, Talle)"]
    Variant["Variant<br/>(SKU, price, track_stock)"]
    VariantOptionValue["VariantOptionValue<br/>(Valores: Negro, M)"]
    PublishedProduct["PublishedProduct<br/>(category_id, size_grid_id)"]
    PublishedVariant["PublishedVariant<br/>(external_variant_id, price_override)"]

    Product -->|1 : N| ProductOption
    Product -->|1 : N| Variant
    ProductOption -->|1 : N| VariantOptionValue
    Variant -->|1 : N| VariantOptionValue
    Product -.->|"1 : N (por tienda / split ML)"| PublishedProduct
    PublishedProduct -->|1 : N| PublishedVariant
    Variant -.->|"1 : N (mismo product_id)"| PublishedVariant
```

## ¿Por qué se diseñó así?
- **Sin precio ni stock en `Product`:** En ambos canales (y especialmente en Tiendanube), el precio, el SKU y el stock viven en la variante, no en el producto padre. Ponerlos acá rompería la realidad de cualquier producto con talles o colores.
- **Separado de `PublishedProduct`:** Un mismo producto conceptual puede estar publicado en Tiendanube y en MercadoLibre al mismo tiempo (o incluso en dos publicaciones distintas de ML si tiene variantes con distinto precio). Si mezclaras `external_product_id` acá, quedarías atado a una relación 1:1 con un solo canal.

## Reglas y limitaciones externas
- **Tiendanube (`tienda_nuberesearch.md` §2.2, `adr_001_catalog_and_pricing_split.md`):** Todo producto tiene al menos 1 variante (incluso productos simples crean una "variante virtual") y cada variante define su propio `price` y `promotional_price`.
- **MercadoLibre (`mercadolibre_research.md` §2.2, `adr_001_catalog_and_pricing_split.md`):** Exige precio único por publicación (en VIP/checkout toma el más alto). Por eso `Product` no puede tener relación `1 : 1` con `PublishedProduct`.

## Ejemplo
Imaginá que vendés ropa y cargás la ficha *"Remera Básica de Algodón"* (título, descripción HTML y marca). Esta ficha es única en tu Hub: si la vendés tanto en tu tienda de Tiendanube como en MercadoLibre, ambas publicaciones nacen de este mismo `Product`. Todavía no tiene precio ni stock propio porque cada talle y color puede costar distinto o tener distinta disponibilidad.
