# Postres Mor — Backend

API de la app Postres Mor (negocio de lasañas): inventario, encargos, clientes, deudas y pagos.
La app Android vive en [postresMor-frontend](https://github.com/darwin540/postresMor-frontend).

- Spring Boot 4 · Java 21 · Postgres · Flyway · Spring Security (HTTP Basic, una sola cuenta)
- Diseño completo: [docs/diseno.md](docs/diseno.md)

## API

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/api/health` | Público. Comprueba que el servidor está vivo. |
| GET | `/api/sync?desde=<instante ISO>` | Devuelve lo cambiado después de `desde`, más `servidorHora` (cursor siguiente). |
| POST | `/api/sync` | Recibe un lote de cambios del celular. Idempotente; gana la edición más reciente (`actualizadoEn`). |

## Variables de entorno

| Variable | Para qué |
|---|---|
| `DB_URL` | `jdbc:postgresql://<host>:<puerto>/<base>` |
| `DB_USUARIO`, `DB_CLAVE` | Credenciales de Postgres |
| `APP_USUARIO`, `APP_CLAVE` | Usuario y clave con que entra la app (`APP_CLAVE` es obligatoria) |
| `PORT` | Puerto HTTP (por defecto 8080; Railway lo asigna) |
| `CORS_ORIGENES` | Opcional. Orígenes permitidos (por defecto los de Capacitor y localhost) |

## Probar en el computador

```bash
# Con base H2 en memoria (no necesita Postgres). Usuario: mor / clave: clave-de-prueba
./mvnw spring-boot:test-run -Dspring-boot.run.profiles=test

# O con Docker: Postgres + backend
docker compose up --build

# Tests
./mvnw test
```

## Despliegue en Railway

- Proyecto `postres-mor` con dos servicios: `backend` (este repo, rama `main`, se construye con el `Dockerfile`)
  y `Postgres` (volumen permanente). Cada `push` a `main` redespliega el backend.
- Dirección pública: https://backend-production-000b40eb.up.railway.app (salud: `/api/health`).
- Ajustes del servicio (en el panel, no en archivos): healthcheck `/api/health` con 300 s, reinicio `ON_FAILURE` (5 intentos).
- Variables del servicio `backend`:

  | Variable | Valor |
  |---|---|
  | `DB_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
  | `DB_USUARIO` | `${{Postgres.PGUSER}}` |
  | `DB_CLAVE` | `${{Postgres.PGPASSWORD}}` |
  | `APP_USUARIO` | `mor` |
  | `APP_CLAVE` | la clave de la app (solo en Railway, nunca en el código) |

  Las de Postgres son referencias: Railway las reemplaza y conecta por la red privada.
- Las tablas se crean solas al arrancar (Flyway).
