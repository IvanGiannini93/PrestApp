# Despliegue de PrestApp

Producción con Docker Compose en un servidor (VPS) con Docker instalado. Son tres servicios:

| Servicio   | Imagen                        | Qué hace                                                          |
|------------|-------------------------------|-------------------------------------------------------------------|
| `db`       | `postgres:15-alpine`          | Base de datos, con los datos en el volumen `prestapp_pgdata`. No publica puertos. |
| `backend`  | `backend/Dockerfile`          | API Spring Boot (perfil `prod`). Flyway migra al arrancar. No publica puertos. |
| `frontend` | `frontend/Dockerfile` (nginx) | Sirve el SPA y hace de proxy de `/api` al backend. Publica `HTTP_PORT` (80 por defecto). |

## Primer despliegue

```bash
git clone <repo> prestapp && cd prestapp
cp .env.example .env        # completar TODAS las variables marcadas (prod)
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml ps        # los tres en "healthy"
```

- `JWT_SECRET`: `openssl rand -base64 48`.
- `DOMINIO_BASE`: el dominio de la app (`ejemplo.com`). Cada prestamista entra por su subdominio (`garcia.ejemplo.com`):
  el DNS y el certificado tienen que cubrir `*.ejemplo.com`. nginx pasa el `Host` original al backend (`proxy_set_header Host $host`).
- Base de datos: dos usuarios. `DB_USERNAME` / `DB_PASSWORD` es el dueño del esquema (en este compose, el superusuario del
  contenedor): solo lo usa Flyway para migrar. La app se conecta con `DB_APP_USERNAME` / `DB_APP_PASSWORD`, un usuario sin
  privilegios que Flyway crea solo al arrancar, al que le aplica Row Level Security (aislamiento entre prestamistas).
  Si la app se conectara con el dueño, no arranca.
- `ADMIN_INITIAL_PASSWORD`: crea el usuario `admin` con esa contraseña. Después de entrar, cambiala desde la app.
- `CORS_ALLOWED_ORIGINS`: la URL pública (`https://prestamos.tudominio.com`). Como el front y la API salen por el
  mismo origen (nginx), en la práctica casi no se usa, pero es obligatoria.
- Si falta una variable obligatoria, `docker compose` corta con `Falta X en .env` y el backend no arranca.

Health check del backend (desde el servidor): `docker compose -f docker-compose.prod.yml exec backend wget -qO- http://localhost:8080/actuator/health`
→ `{"status":"UP",...}`. Desde afuera: `https://<dominio>/api/...` funciona; `/actuator` no se publica por nginx.

## HTTPS

El compose publica HTTP. Para HTTPS, poné adelante un proxy con certificados automáticos (Caddy, Traefik o
nginx + certbot) que reenvíe a `localhost:${HTTP_PORT}`. Con Caddy alcanza con:

```
prestamos.tudominio.com {
    reverse_proxy localhost:8080
}
```
(y `HTTP_PORT=8080` en `.env`). No expongas la app por HTTP plano: viajan contraseñas y tokens.

## Reglas de préstamo y zona horaria

Montos, tasas, plazos y días de gracia permitidos se configuran con `PRESTAMO_*`, y la zona horaria del negocio
con `APP_ZONA_HORARIA` (ver `.env.example`; los valores por defecto están en `application.yml`). Para cambiarlas,
agregalas al `environment` del servicio `backend` en `docker-compose.prod.yml` y reiniciá el backend. Si un mínimo
queda mayor que su máximo, el backend no arranca.

## Actualizar

```bash
git pull
docker compose -f docker-compose.prod.yml up -d --build
```
Flyway aplica las migraciones nuevas al arrancar el backend. **Antes de actualizar, hacé un backup** (abajo).

## Backups de Postgres

Los backups se hacen con el dueño (`DB_USERNAME`, superusuario): ve todas las filas aunque las tablas tengan Row Level Security.
Un usuario que no sea superusuario ni el dueño saca un dump incompleto o falla.

Backup (comprimido, con fecha):
```bash
docker compose -f docker-compose.prod.yml exec -T db \
  pg_dump -U "$DB_USERNAME" -d prestapp --format=custom > backups/prestapp_$(date +%F_%H%M).dump
```

Diario con cron (02:30), guardando 30 días:
```cron
30 2 * * * cd /opt/prestapp && set -a && . ./.env && set +a && docker compose -f docker-compose.prod.yml exec -T db pg_dump -U "$DB_USERNAME" -d prestapp --format=custom > backups/prestapp_$(date +\%F).dump && find backups -name '*.dump' -mtime +30 -delete
```

Copiá los backups **fuera del servidor** (otro disco, S3, Google Drive con rclone): un backup en el mismo disco
no sirve si se pierde el servidor.

Restaurar (pisa la base actual):
```bash
docker compose -f docker-compose.prod.yml stop backend
docker compose -f docker-compose.prod.yml exec -T db \
  pg_restore -U "$DB_USERNAME" -d prestapp --clean --if-exists < backups/prestapp_AAAA-MM-DD.dump
docker compose -f docker-compose.prod.yml start backend
```
Probá restaurar un backup en otra máquina de vez en cuando: un backup que nunca se restauró no está probado.

## Logs

```bash
docker compose -f docker-compose.prod.yml logs -f backend
```
Los jobs diarios loguean: detección de mora (00:01) y recordatorios (08:00), con la cantidad de mails enviados y fallidos.
