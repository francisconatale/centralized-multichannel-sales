# `Variant`

Unidad concreta y vendible de un `Product`. Acá viven el **SKU interno**, el código de barras y el precio.

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `product_id` | UUID / BigInt | **FK → `Product.id`** | Producto padre al que pertenece. |
| `sku` | string | **UNIQUE**, Not Null | Código SKU canónico en el Hub. |
| `barcode` | string | Nullable | Código de barras (EAN / GTIN / ISBN). |
| `price` | decimal | Not Null | Precio base de venta. |
| `promotional_price` | decimal | Nullable | Precio promocional vigente. |
| `track_stock` | boolean | Not Null, Default `true` | `false` para productos digitales o bajo demanda (TN: `stock: null`; ML: tope fijo `999` sin descuento). |
| `weight_grams` | integer | Nullable | Peso en gramos para cálculo de envíos. |
| `dimensions` | jsonb | Nullable | Alto, ancho y largo. |

## Constraints
- **`UNIQUE (id, product_id)`:** Habilita la FK compuesta desde `PublishedVariant` para garantizar que no se mezclen variantes de otro producto.
- **`CHECK (price >= 0)`** y **`CHECK (promotional_price IS NULL OR promotional_price < price)`**
- **`CHECK (weight_grams IS NULL OR weight_grams > 0)`**

## Relaciones
- **Pertenece a un `Product` (`N : 1`):** `Variant.product_id → Product.id`.
- **Tiene muchos `WarehouseStock` (`1 : N`):** Stock desagregado por `Warehouse`.
- **Se vincula con muchos `PublishedVariant` (`1 : N`):** Correspondencia con cada variante/ítem externo.

## ¿Por qué se diseñó así?
- **Siempre existe al menos 1 `Variant`:** Tiendanube crea una "variante virtual" incluso para productos simples. Adoptar esta regla internamente evita tener dos caminos de código distintos (*"si es simple leé `Product`, si tiene variantes leé `Variant`"*).
- **`sku` único interno:** En Tiendanube el SKU no es obligatorio ni garantizado único, y en MercadoLibre va en un atributo (`SELLER_SKU`). Tener un `sku` canónico en tu Hub te da una clave limpia para conciliar y operar sin depender de las inconsistencias externas.
- **Sin columna `stock` acá:** El stock depende de dónde está la mercadería (`Warehouse`), no de la variante en sí. Separarlo evita refactorizar toda la base cuando aparezca Full + Flex o múltiples depósitos.

## Reglas y limitaciones externas
- **Tiendanube (`tienda_nuberesearch.md` §2.2, §3.2):** `stock: null` representa stock ilimitado (`track_stock = false`); el SKU no es obligatorio ni único; límite de **1.000 variantes** y **3 atributos** por producto.
- **MercadoLibre (`mercadolibre_research.md` §2.1, §2.2):** El SKU se guarda en el atributo `SELLER_SKU` (editable); productos sin control de stock requieren un tope numérico fijo (ej. `999`) sin descuento; límite de **100 variaciones** (o **250** en Moda, Autopartes y Accesorios para celulares).

## Ejemplo
Dentro de la ficha *"Remera Básica de Algodón"*, cada combinación física que metés en una caja es una `Variant`: por ejemplo, *"Negra - Talle M"* con SKU único `REM-NEG-M`, código de barras `7791234567890` y precio base `$15.000`. Si además vendieras un producto simple sin talles ni colores (como una taza única), tu Hub igual le crea 1 `Variant` para que todo el sistema maneje precios, SKUs y stock de forma uniforme. Y si vendés un curso digital o algo bajo demanda, ponés `track_stock = false` para no descontar unidades.
