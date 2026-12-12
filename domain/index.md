# Índice del Dominio — Hub Multicanal

Este directorio define el modelo de datos del Hub dividido en **dos capas** para no mezclar la lógica de tu negocio con las reglas particulares de Tiendanube o MercadoLibre.

---

## Diagrama de Relaciones

```mermaid
flowchart LR
    subgraph Interno["1. Dominio Canónico (Tu verdad interna)"]
        direction TB
        Product["Product<br/>(Ficha del artículo)"]
        ProductOption["ProductOption<br/>(Ejes: Color, Talle)"]
        ProductImage["ProductImage<br/>(URL en CDN propio)"]
        Variant["Variant<br/>(SKU, precio base, track_stock)"]
        VariantOptionValue["VariantOptionValue<br/>(Valores: Negro, M)"]
        WarehouseStock["WarehouseStock<br/>(Cantidad disponible)"]
        Warehouse["Warehouse<br/>(Depósito: Principal)"]

        Product -->|1 : N| ProductOption
        Product -->|1 : N| ProductImage
        Product -->|1 : N| Variant
        ProductOption -->|1 : N| VariantOptionValue
        Variant -->|1 : N| VariantOptionValue
        Variant -->|1 : N| WarehouseStock
        Warehouse -->|1 : N| WarehouseStock
    end

    subgraph Externo["2. Publicaciones por Tienda (TN / ML)"]
        direction TB
        ConnectedStore["ConnectedStore<br/>(Cuenta OAuth)"]
        PublishedProduct["PublishedProduct<br/>(Publicación padre)"]
        PublishedVariant["PublishedVariant<br/>(ID externo, price_override)"]
        PublishedImage["PublishedImage<br/>(picture_id / image.id)"]
        ConnectedWarehouse["ConnectedWarehouse<br/>(Full read-only, x-version)"]

        ConnectedStore -->|1 : N| PublishedProduct
        PublishedProduct -->|1 : N| PublishedVariant
        ConnectedStore -->|1 : N| ConnectedWarehouse
    end

    Product -.->|"1 : N (split por precio en ML)"| PublishedProduct
    Variant -.->|"1 : N (vínculo por ID)"| PublishedVariant
    Warehouse -.->|"1 : N"| ConnectedWarehouse
```

---

## 1. Dominio Canónico (Tu verdad interna)
Representa lo que **realmente vendés y dónde lo guardás**, sin importar en qué plataforma esté publicado:

- **Un `Product`** es la ficha conceptual del artículo y **tiene muchas `Variant`** (cada combinación física vendible, con su propio SKU, precio base y `track_stock`).
- **El stock no vive en la variante**, sino en **`WarehouseStock`**, que cruza cada **`Variant`** con un **`Warehouse`** (en el MVP arrancamos con 1 depósito `"Principal"` invisible para el usuario).

## 2. Publicaciones por Tienda (Capa Anticorrupción)
Traduce tu catálogo interno a las publicaciones reales de cada canal conectado:

- **Cada tienda conectada (`ConnectedStore`)** guarda sus credenciales OAuth (tokens sin vencimiento en Tiendanube; `refresh_token` de 6h en MercadoLibre).
- **Un `Product` interno** se proyecta como uno o más **`PublishedProduct`** (por ejemplo, en MercadoLibre puede dividirse en varias publicaciones si las variantes tienen distinto precio).
- **Cada `Variant` interna** se vincula por ID externo inmutable mediante **`PublishedVariant`** (donde también puede tener un `price_override` por canal).
- **Cada `Warehouse` interno** se vincula al depósito externo mediante **`ConnectedWarehouse`** (respetando `is_read_only` para Full y `x-version` en MercadoLibre).
