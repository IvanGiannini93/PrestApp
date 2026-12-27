# Despliegue de PrestApp

Producción con Docker Compose en un servidor (VPS) con Docker instalado. Son tres servicios:

| Servicio   | Imagen                        | Qué hace                                                          |
|------------|-------------------------------|-------------------------------------------------------------------|
| `db`       | `postgres:15-alpine`          | Base de datos, con los datos en el volumen `prestapp_pgdata`. No publica puertos. |
| `backend`  | `backend/Dockerfile`          | API Spring Boot (perfil `prod`). Flyway migra al arrancar. No publica puertos. |
| `frontend` | `frontend/Dockerfile` (nginx) | Sirve el SPA y hace de proxy de `/api` al backend. Publica `HTTP_PORT` (80 por defecto). |

## Servidor en AWS Lightsail

Una instancia propia para PrestApp (no compartida con otros sitios: si uno se cae o se llena la memoria, no arrastra al
otro). Costo aproximado: 15–20 USD por mes en total.

1. **Antes de crear nada**: MFA en la cuenta raíz, un usuario IAM para el uso diario y una alerta de **AWS Budgets**
   (por ejemplo, 25 USD por mes).
2. **Instancia**: Lightsail → *Create instance* → Linux, *OS Only*, **Ubuntu 24.04 LTS**, plan de **2 GB de RAM** como
   mínimo (con 1 GB, compilar las imágenes se queda sin memoria). Región: `us-east-1` (más barata) o `sa-east-1`
   (São Paulo: menos latencia desde Argentina, más cara).
3. **IP estática**: *Networking* → *Create static IP* y asociarla a la instancia (gratis mientras esté asociada).
4. **Firewall** de la instancia (*Networking*): solo **22** (restringido a tu IP), **80** y **443**. El puerto de nginx
   (`HTTP_PORT`) no se abre: queda en `127.0.0.1` y solo Caddy le llega.
5. **Snapshots automáticos**: en la instancia, *Snapshots* → *Enable automatic snapshots* (uno por día, guarda 7).
6. **Preparar el servidor** (por SSH, como `ubuntu`):
   ```bash
   git clone <repo> /tmp/prestapp && bash /tmp/prestapp/deploy/preparar-servidor.sh
   ```
   Agrega 2 GB de swap e instala Docker con compose, Caddy, cron y la AWS CLI, y crea `/opt/prestapp`. Cerrá la sesión y
   volvé a entrar; después seguí con «Primer despliegue» clonando en `/opt/prestapp`.
7. **DNS** (el dominio es `prestappweb.com`, registrado en Porkbun, con su DNS): en Porkbun → *Domain Management* →
   *DNS*, borrá los registros de estacionamiento que trae (`ALIAS`/`CNAME` a `pixie.porkbun.com`) y creá dos
   registros `A` a la IP estática: host vacío (`prestappweb.com`) y host `*` (`*.prestappweb.com`, que cubre `admin`
   y a cada prestamista). Comprobá con `nslookup garcia.prestappweb.com`: tiene que dar la IP estática.
   Con el dominio de otro sitio también sirve un subdominio como base (`DOMINIO_BASE=app.otrodominio.com`, registros
   `app` y `*.app`).
8. **Mails con Amazon SES** (en lugar de Gmail):
   - SES → *Identities* → verificá el dominio (`prestappweb.com`) con *Easy DKIM* y cargá en Porkbun los tres `CNAME` que
     muestra; agregá también el `TXT` de SPF del dominio: `v=spf1 include:amazonses.com ~all`.
   - *SMTP settings* → *Create SMTP credentials*: dan un usuario y una contraseña SMTP (no son los de la cuenta de AWS).
   - Pedí **acceso de producción** (*Account dashboard* → *Request production access*): hasta que lo aprueben (1–2 días)
     solo se puede mandar a direcciones verificadas.
   - En el `.env`: `MAIL_HOST=email-smtp.<región>.amazonaws.com`, `MAIL_PORT=587`, `MAIL_USERNAME` y `MAIL_PASSWORD` con
     las credenciales SMTP, y **`MAIL_FROM` obligatoria** con una dirección del dominio verificado
     (`MAIL_FROM="PrestApp <no-responder@prestappweb.com>"`): el usuario SMTP de SES no es una dirección. Cada mail sale con
     el nombre del prestamista y esa dirección.
9. **Backups en S3**: un bucket privado (ej. `prestapp-backups-<algo>`, con una regla de ciclo de vida que borre a los
   90 días) y un usuario IAM solo con `s3:PutObject` sobre ese bucket. En el servidor, `aws configure` con sus claves y
   `BACKUP_S3_BUCKET=<bucket>` en el `.env`; el cron de «Backups de Postgres» sube cada dump.

## Primer despliegue

```bash
git clone <repo> prestapp && cd prestapp
cp .env.example .env        # completar TODAS las variables marcadas (prod)
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml ps        # los tres en "healthy"
```

- `JWT_SECRET`: `openssl rand -base64 48`.
- `DOMINIO_BASE`: el dominio de la app (`prestappweb.com`). Cada prestamista entra por su subdominio (`garcia.prestappweb.com`):
  el DNS y el certificado tienen que cubrir `*.prestappweb.com` (ver «HTTPS y subdominios»).
- Base de datos: dos usuarios. `DB_USERNAME` / `DB_PASSWORD` es el dueño del esquema (en este compose, el superusuario del
  contenedor): solo lo usa Flyway para migrar. La app se conecta con `DB_APP_USERNAME` / `DB_APP_PASSWORD`, un usuario sin
  privilegios que Flyway crea solo al arrancar, al que le aplica Row Level Security (aislamiento entre prestamistas).
  Si la app se conectara con el dueño, no arranca.
- `ADMIN_INITIAL_PASSWORD`: crea el superadmin (`admin`, panel en `admin.<DOMINIO_BASE>`) con esa contraseña. Después de
  entrar, cambiala desde la app.
- `CORS_ALLOWED_ORIGINS`: opcional (ver «HTTPS y subdominios»).
- Si falta una variable obligatoria, `docker compose` corta con `Falta X en .env` y el backend no arranca.

Health check del backend (desde el servidor): `docker compose -f docker-compose.prod.yml exec backend wget -qO- http://localhost:8080/actuator/health`
→ `{"status":"UP",...}`. Desde afuera: `https://<slug>.<dominio>/api/...` funciona; `/actuator` no se publica por nginx.

## HTTPS y subdominios

Cada prestamista entra por `https://<slug>.<DOMINIO_BASE>` y el panel de la plataforma por `https://admin.<DOMINIO_BASE>`.
Ningún paso de esta sección se repite por prestamista.

1. **DNS**: un registro `A` (y `AAAA` si hay IPv6) para `DOMINIO_BASE` y uno comodín `*.DOMINIO_BASE`, los dos a la IP del
   servidor. El comodín cubre `admin` y a todos los prestamistas, presentes y futuros.
2. **Caddy** delante del compose, con el archivo de ejemplo [`deploy/Caddyfile`](deploy/Caddyfile) (ya trae `prestappweb.com`;
   con otro dominio, reemplazalo junto con el puerto por tu `DOMINIO_BASE` y tu `HTTP_PORT`, por ejemplo `HTTP_PORT=127.0.0.1:8080`: con la IP delante, nginx
   escucha solo en el servidor y no queda expuesto por HTTP plano aunque el firewall lo deje pasar).
   Con el Caddy de `preparar-servidor.sh`: `sudo cp deploy/Caddyfile /etc/caddy/Caddyfile`, editarlo y
   `sudo systemctl reload caddy`.
   - Usa **on-demand TLS**: el certificado de un subdominio se pide la primera vez que alguien entra, y Caddy antes pregunta
     al backend (`GET /api/v1/tls/permitido?domain=...`) si existe. Solo se aprueban el dominio base, `admin` y los slugs
     de prestamistas existentes: un subdominio inventado no consigue certificado y la conexión falla antes de llegar a la app.
   - Alternativa: un certificado comodín con el desafío DNS (Caddy compilado con el plugin de tu proveedor de DNS, por
     ejemplo Cloudflare). En ese caso un subdominio inexistente sí carga el front, que muestra «No existe el prestamista».
3. nginx reenvía al backend el `Host` original y `X-Forwarded-Host`/`X-Forwarded-Proto` (`frontend/nginx.conf`); el backend
   los respeta en el perfil `prod` (`server.forward-headers-strategy: native`) y saca del `Host` el prestamista del login.
4. **CORS**: el front llama a la API en su mismo origen, así que no hace falta configurar nada. `CORS_ALLOWED_ORIGINS` es
   opcional; vacío permite `https://DOMINIO_BASE` y `https://*.DOMINIO_BASE`. Si la definís, admite patrones separados por coma.

No expongas la app por HTTP plano: viajan contraseñas y tokens.

## Alta de un prestamista

Se hace desde el panel, sin tocar el servidor:

1. Entrá a `https://admin.<DOMINIO_BASE>` con el usuario `admin` y `ADMIN_INITIAL_PASSWORD` (cambiala en el primer ingreso
   desde «Cambiar contraseña»).
2. «Nuevo prestamista»: nombre del negocio, slug (su subdominio: minúsculas, números y guiones) y nombre y email del
   responsable. Se crean el prestamista, su configuración por defecto y su usuario admin, y el responsable recibe por mail
   la contraseña temporal y el enlace `https://<slug>.<DOMINIO_BASE>`.
3. Listo: el subdominio funciona por el DNS comodín, y Caddy obtiene su certificado en el primer acceso.

Desde el panel también se edita el nombre, se reenvía el acceso al admin y se suspende o reactiva al prestamista
(suspendido, ninguno de sus usuarios entra y sus sesiones abiertas se cortan). El cobro del servicio va por fuera de la app.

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

Backup en el momento (comprimido, con fecha, en `backups/`): `deploy/backup.sh`.

Diario con cron (02:30) con el mismo [`deploy/backup.sh`](deploy/backup.sh): guarda 30 días en `backups/` y, si el `.env` tiene
`BACKUP_S3_BUCKET`, sube cada dump a ese bucket (ver «Servidor en AWS Lightsail»). `crontab -e`:
```cron
30 2 * * * /opt/prestapp/deploy/backup.sh >> /opt/prestapp/backup.log 2>&1
```

Copiá los backups **fuera del servidor** (S3 con `BACKUP_S3_BUCKET`, otro disco, Google Drive con rclone): un backup
en el mismo disco no sirve si se pierde el servidor.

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
