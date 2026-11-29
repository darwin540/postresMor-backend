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

## Desplegar en Railway (backend + Postgres)

Railway guarda la base en un disco permanente y el servidor no se apaga.

1. En https://railway.com: **New Project → Deploy from GitHub repo** → `postresMor-backend`.
   Railway detecta `railway.toml` y construye con el `Dockerfile`.
2. En el proyecto: **Create → Database → Add PostgreSQL** (servicio `Postgres`).
3. En el servicio del backend, **Variables**:

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
   | `DB_USUARIO` | `${{Postgres.PGUSER}}` |
   | `DB_CLAVE` | `${{Postgres.PGPASSWORD}}` |
   | `APP_USUARIO` | el usuario de la app (ej. `mor`) |
   | `APP_CLAVE` | una clave fuerte |

   Las tres primeras se escriben tal cual: Railway las reemplaza y conecta por la red privada.
4. **Settings → Networking → Generate Domain**.
5. Abre `https://<tu-dominio>.up.railway.app/api/health` → `{"estado":"ok"}`. Las tablas se crean solas (Flyway).
