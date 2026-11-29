# Postres Mor — Diseño de la app

Fecha: 2026-11-28

## Para qué es

Postres Mor vende lasañas. Hoy todo se lleva en una hoja. La app reemplaza esa hoja
en el celular Android y responde rápido cuatro preguntas:

1. ¿Cuántas lasañas tengo hechas? (inventario)
2. ¿Cuántas tengo encargadas y quién las encargó?
3. ¿Quién me debe y cuánto?
4. ¿Quién me pagó, cuánto y con qué método?

## Metas, no-metas, anti-metas

- **Metas:** registrar rápido (pocos toques), funcionar sin conexión, no perder nunca un dato.
- **No-metas (por ahora):** varios usuarios, facturación, Play Store, reportes avanzados.
- **Anti-metas:** que la app se quede "cargando" si no hay señal o el servidor tarda; que un registro
  hecho sin señal se pierda.

## Restricciones

- App Android (archivo `.apk`, instalado directo, sin Play Store).
- Backend y base de datos en la nube con planes gratis.
- La base no puede perder datos: necesita disco permanente. Los contenedores gratis (Render) no lo tienen
  y su Postgres gratis vence a los 30 días.
- Backend y Postgres van juntos en **Railway** (plan Hobby, ~5 USD/mes con 5 USD de uso incluidos):
  Postgres con volumen permanente y servidor que no se apaga.
- El celular puede quedarse sin señal mientras entrega pedidos.

## Enfoques considerados

| Enfoque | Ventaja | Costo |
|---|---|---|
| **A. App "primero local" + sincronización** (elegido) | Funciona sin señal; respuesta instantánea | Lógica de sincronización |
| B. App en línea con reintentos | Más simple | Pantallas bloqueadas sin señal; se pierden registros |
| C. Backend en Node en vez de Spring | Imagen más liviana | Java/Spring fue el stack pedido |

Se eligió **A** con el stack pedido: Spring Boot (Java 21) + Ionic/Angular + Postgres.

## Arquitectura

```
Dos repositorios:
postresMor-backend   Spring Boot 4, Java 21, Postgres, Flyway. Railway con Docker. Incluye docs/diseno.md.
postresMor-frontend  Ionic + Angular + Capacitor → .apk Android.
```

### Cómo funciona sin conexión

- Cada registro lleva un **UUID generado en el celular**, así se crea sin preguntar al servidor.
- Todo se guarda primero en el almacenamiento del celular (IndexedDB) y la pantalla se actualiza al instante.
- Los cambios van a una **cola de salida**. Un sincronizador intenta enviarla al abrir la app,
  al recuperar conexión, tras cada cambio y cada minuto.
- Si el servidor no responde (despertando o sin señal), la cola se conserva y se reintenta.
  La app muestra "N cambios por enviar".
- Conflictos: gana la última edición (`actualizadoEn`). Hay una sola cuenta, así que es suficiente.
- Borrar = marcar `eliminado = true` (borrado lógico), para que el borrado también se sincronice.

### Modelo de datos

| Tabla | Campos clave |
|---|---|
| `producto` | nombre (ej. "Lasaña boloñesa grande"), precio, activo |
| `cliente` | nombre, teléfono, notas |
| `pedido` (encargo) | cliente, fecha del pedido, fecha de entrega, estado (`PENDIENTE`/`ENTREGADO`/`CANCELADO`), notas |
| `pedido_item` | pedido, producto, cantidad, precio unitario |
| `pago` | pedido, monto, método (`EFECTIVO`, `TRANSFERENCIA`, `NEQUI`, `DAVIPLATA`, `TARJETA`, `OTRO`), fecha, notas |
| `produccion` | producto, cantidad (+ hechas, − merma/ajuste), tipo (`PRODUCCION`/`AJUSTE`), fecha, notas |

Todas tienen además: `id` (UUID), `actualizado_en` (hora de la edición en el celular),
`servidor_en` (hora en que el servidor la guardó, para descargar cambios), `eliminado`.

### Cálculos (se hacen en el celular, funcionan sin conexión)

- **Hechas (en inventario)** por producto = Σ producción − Σ cantidades de pedidos `ENTREGADO`.
- **Encargadas** = Σ cantidades de pedidos `PENDIENTE`.
- **Disponibles para vender** = hechas − encargadas (puede ser negativo: hay que cocinar).
- **Total del pedido** = Σ cantidad × precio unitario.
- **Saldo** = total − Σ pagos. **Quién me debe** = pedidos no cancelados con saldo > 0, agrupados por cliente.

### API del backend

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/api/health` | Público. Sirve para despertar el servidor. |
| GET | `/api/sync?desde=<instante ISO>` | Devuelve todo lo cambiado en el servidor después de `desde`, más `servidorHora`. |
| POST | `/api/sync` | Recibe lotes de cambios y los guarda (idempotente, gana el `actualizadoEn` más reciente). |

Seguridad: HTTP Basic con un único usuario definido por variables de entorno
(`APP_USUARIO`, `APP_CLAVE`). HTTPS lo da Railway.

### Pantallas (pestañas)

1. **Inicio:** hechas / encargadas / disponibles / por cobrar; lista de quién me debe; estado de sincronización.
2. **Pedidos:** lista (pendientes, entregados, todos); crear/editar; detalle con "Marcar entregado" y "Registrar pago".
3. **Inventario:** stock por producto; "Registrar lasañas hechas"; ajuste por merma; gestionar productos y precios.
4. **Clientes:** lista con saldo; detalle con sus pedidos y pagos.
5. **Ajustes:** URL del servidor, usuario, clave, "Sincronizar ahora".

### Despliegue

- **Railway:** proyecto con dos servicios: el backend (repo `postresMor-backend`, Docker; healthcheck y reinicio configurados en el servicio)
  y Postgres (volumen permanente). El backend se conecta por la red privada con variables de referencia:
  `DB_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}`,
  `DB_USUARIO=${{Postgres.PGUSER}}`, `DB_CLAVE=${{Postgres.PGPASSWORD}}`, más `APP_USUARIO`, `APP_CLAVE`.
- **App:** `npm run build` + Capacitor → Android Studio genera el `.apk`.

## Decisiones tomadas por Claude (revisables)

- Backend y base juntos en Railway (decisión del negocio) para no perder datos; antes se evaluaron Render y Neon.
- Métodos de pago: la lista de arriba (incluye Nequi/Daviplata). Se puede editar.
- Una sola cuenta con usuario/clave.
- Producción y ajustes como movimientos (no un número editable), para que el inventario tenga historial.
- Abonos parciales permitidos: un pedido puede tener varios pagos.
