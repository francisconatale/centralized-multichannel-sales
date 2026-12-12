# `ConnectedStore`

Representa una tienda o cuenta conectada de un vendedor en un canal externo (Tiendanube o MercadoLibre).

## Campos
| Campo | Tipo | Restricciones | Descripción |
| --- | --- | --- | --- |
| `id` | UUID / BigInt | **PK** | Identificador interno único. |
| `channel` | enum | Not Null | `tiendanube` \| `mercadolibre`. |
| `external_user_id` | string | Not Null | `store_id` en Tiendanube / `user_id` en MercadoLibre. |
| `access_token` | string | Not Null, Encriptado | Token OAuth 2.0 activo. |
| `refresh_token` | string | Nullable, Encriptado | Obligatorio en MercadoLibre (uso único). `null` en Tiendanube. |
| `expires_at` | timestamp | Nullable | Vencimiento del `access_token` (6h en ML, `null` en TN). |

## Constraints
- **`UNIQUE(channel, external_user_id)`**

## Relaciones
- **Publica muchos `PublishedProduct` (`1 : N`):** Publicaciones de esa tienda.
- **Configura muchos `ConnectedWarehouse` (`1 : N`):** Depósitos de esa tienda.

## ¿Por qué se diseñó así?
- **Soporte dual de ciclo de vida de tokens:** Tiendanube emite tokens sin expiración temporal (`refresh_token = null`, `expires_at = null`), mientras que MercadoLibre expira cada **6 horas** y usa `refresh_token` de **uso único**. Guardar ambos campos acá permite que cada Adapter gestione su autenticación sin cambiar el modelo.
- **Encriptación y `UNIQUE(channel, external_user_id)`:** Evita conectar la misma tienda dos veces por accidente y protege credenciales sensibles en reposo.

## Reglas y limitaciones externas
- **MercadoLibre (`mercadolibre_research.md` §1.1, §1.2):** `access_token` expira a las **6 horas**; `refresh_token` es de **uso único** (cada renovación invalida el anterior); se invalida tras **4 meses** de inactividad; quien autoriza debe ser administrador (`invalid_operator_user_id` si es colaborador).
- **Tiendanube (`tienda_nuberesearch.md` §1.1, §1.2):** El `access_token` no tiene expiración temporal (`refresh_token = null`, `expires_at = null`).

## Ejemplo
Cuando un vendedor conecta su tienda de **Tiendanube** y su cuenta de **MercadoLibre Argentina** al Hub, se crean dos `ConnectedStore` (una por cada plataforma). Cada una guarda sus credenciales OAuth: la de Tiendanube tiene un token que no vence por tiempo, mientras que la de MercadoLibre guarda un `refresh_token` de uso único y `expires_at` para renovarlo automáticamente cada 6 horas sin que el vendedor tenga que volver a loguearse.
