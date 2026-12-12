# ADR-001: Separación de Catálogo Canónico, Precios por Canal y Split de Publicaciones en MercadoLibre

**Fecha:** 2026-12-12  
**Estado:** Aceptada  

---

## 1. Contexto (Hallazgos del Research)
Al relevar las APIs oficiales de **Tiendanube (`2025-03`)** y **MercadoLibre**, detectamos una incompatibilidad estructural en cómo modelan variantes y precios:

- **Tiendanube:**
  - Todo producto tiene al menos 1 variante (incluso productos simples crean una "variante virtual").
  - Cada variante tiene su propio `price` y `promotional_price` independientes.
  - Permite hasta **1.000 variantes** y **3 atributos** libres.
- **MercadoLibre:**
  - **Precio único por publicación:** Aunque la API permita enviar precios distintos por variación, en la página de producto (VIP) solo se muestra el precio más alto y ese es el que se cobra en el checkout.
  - Límites de variaciones más bajos (**100** en general, **250** en Moda/Autopartes/Accesorios para celulares).
  - Los ítems simples sin variaciones no tienen `variation_id`.

**Ejemplo concreto del problema:** Un celular de `128GB` (`$800`) y `256GB` (`$1.000`) es **1 producto** en Tiendanube, pero en MercadoLibre **obliga a crear 2 publicaciones distintas**.

---

## 2. Decisión
1. **Mantener el Dominio Canónico limpio (`Product` `1 : N` `Variant`):**
   - `Product` agrupa la ficha conceptual (sin precio ni stock).
   - `Variant` representa cada unidad vendible física (con `sku` único interno, `price` base y `track_stock`).
2. **Desacoplar la publicación externa (`PublishedProduct` `1 : N` `PublishedVariant`):**
   - `Product` tiene relación **`1 : N`** con `PublishedProduct`.
   - `PublishedVariant` guarda el `external_variant_id` (nullable para ítems simples de ML) y un **`price_override`** opcional para permitir precios distintos por canal (ej. cubrir comisiones de ML).
3. **Estrategia en el Adapter de MercadoLibre:**
   - **MVP:** Validar que todas las variantes de un `Product` compartan el mismo precio efectivo (`price_override ?? Variant.price`) antes de publicar en ML; si difieren, bloquear y notificar al vendedor.
   - **Evolución:** Agrupar variantes por precio y generar automáticamente `N` `PublishedProduct` en ML apuntando al mismo `Product` interno.

---

## 3. ¿Por qué esta decisión? (Tradeoffs)
- **Por qué no poner el precio en `Product`:** Rompería la realidad de Tiendanube y de cualquier producto con variantes de distinto valor.
- **Por qué no forzar `1 Product = 1 Publicación ML`:** Obligaría al vendedor a duplicar fichas internas en el Hub solo por una limitación de MercadoLibre.
- **Beneficio:** El negocio interno nunca se ensucia con reglas de un marketplace específico; los Adapters absorben la diferencia.
