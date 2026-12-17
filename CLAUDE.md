# PrestApp

Gestión de préstamos para un prestamista individual: portal admin + portal cliente.
Monorepo: `backend/` (Spring Boot 3.3, Java 21, Maven) y `frontend/` (React 18 + Vite + Tailwind, **JavaScript, no TypeScript**).

## Comandos

No hay Maven wrapper (`mvnw.cmd` no existe): usar `mvn` (3.9 en el PATH).

```bash
# Entorno
docker compose up -d                         # sin verificar — Postgres 15 en localhost:5432 (user/pass/db: prestapp)
docker compose -f docker-compose.prod.yml up -d --build   # producción: db + backend + nginx (ver DEPLOY.md)
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local   # API en :8080 (arranca en ~25 s)
cd frontend && npm install && npm run dev    # http://localhost:5173 (proxy /api -> :8080)

# Backend
cd backend && mvn -q compile                          # compilar
cd backend && mvn test                                # todos los tests (requieren Docker: Testcontainers)
cd backend && mvn test -Dtest=PrestAppApplicationTests            # un test
cd backend && mvn test -Dtest=PrestAppApplicationTests#contextLoads  # un método

# Frontend
cd frontend && npm run build                 # compila (no hay typecheck ni tests)
cd frontend && npm run lint                  # ESLint (flat config: React + hooks); tiene que pasar sin errores
cd frontend && npm run format                # Prettier; un hook de Claude Code ya formatea cada archivo del front que se edita
```

## Trampas

- **Los tests necesitan Docker Desktop levantado**: Testcontainers crea un `postgres:15-alpine` efímero (uno por JVM) y Flyway
  aplica las migraciones reales. No hace falta ninguna base local. Tests de integración nuevos: anotar con `@IntegrationTest`
  (contexto completo + perfil `test` + `MockMvc`). La primera corrida baja la imagen (~3 min).
  Flyway migra con el superusuario del contenedor y la app se conecta con `prestapp_app`, como en prod (RLS aplica).
  `application-test.yml` apunta la base a un host inexistente a propósito: si `TestcontainersConfiguration` no se aplica,
  los tests fallan en vez de migrar la base local. No sacar ese candado.
- `testcontainers.version` está fijada en el `pom.xml` (1.21.4): la 1.19.x que trae Boot 3.3.0 usa la API 1.32 de Docker y
  Docker Desktop actual responde 400 ("Could not find a valid Docker environment"). No bajarla.
- El backend usa el puerto **8080**; si otro contenedor lo ocupa (ej. un WordPress local), pararlo o arrancar con `--server.port=8081`
  y ajustar el proxy de `frontend/vite.config.js`.
- En Windows, cortar `mvn spring-boot:run` o `npm run dev` desde un proceso padre puede dejar vivos el `java`/`node` hijos
  ocupando 8080/5173. Si el puerto queda tomado, matar el proceso dueño del puerto.
- Surefire fuerza `-Duser.timezone=America/Argentina/Buenos_Aires` en el `pom.xml`. No sacarlo: `@SpringBootTest` no ejecuta `main()`,
  y sin el flag la JVM en Windows manda el alias viejo `America/Buenos_Aires`, que Postgres rechaza (`FATAL: invalid value for parameter "TimeZone"`).
  Si corrés los tests desde el IDE sin Maven, agregá esa opción a la VM.
- Si sobreescribís `-DargLine` en la línea de comandos, reemplaza al del pom: incluí ahí también `-Duser.timezone=...`.
- Flyway migra y Hibernate hace `validate` (en runtime y en tests): una entidad sin su migración rompe el arranque y los tests.
- **Dos usuarios de base**: Flyway migra con el dueño (`DB_USERNAME`) y la app se conecta con `DB_APP_USERNAME` (`prestapp_app`,
  sin privilegios: Row Level Security le aplica). El callback `db/migration/afterMigrate.sql` lo crea en cada arranque si el dueño
  tiene CREATEROLE (el usuario de la imagen oficial de Postgres lo tiene); si no, el arranque falla y hay que crearlo una vez a mano:
  `CREATE ROLE prestapp_app LOGIN PASSWORD 'prestapp_app';`. Si la app se conecta con un usuario que saltea RLS, no arranca
  (`VerificarUsuarioDeBase`). Una migración que modifique **datos** de `clientes`, `prestamos`, `cuotas`, `pagos` o `usuarios`
  empieza con `SET app.prestamista_id = '0';` (con RLS forzado, sin eso no ve filas si el dueño no es superusuario).
- Perfil `local` (`backend/src/main/resources/application-local.yml`, gitignored): credenciales SMTP de Gmail. No se activa solo;
  sin él el arranque funciona igual, pero el envío de mails falla.
- Variables de entorno: ver `.env.example`. En desarrollo son opcionales (hay defaults en `application.yml`). Con el perfil
  `prod` (`application-prod.yml`) `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_APP_USERNAME`, `DB_APP_PASSWORD`, `JWT_SECRET`, `DOMINIO_BASE` y `MAIL_*` son
  obligatorias: si falta una, la app no arranca. `JWT_SECRET` necesita al menos 32 bytes o la app no arranca.
- `ADMIN_INITIAL_PASSWORD` (`app.admin.initial-password`): con ella se crea el SUPERADMIN (usuario `admin`, sin prestamista; entra por
  `admin.<DOMINIO_BASE>`, o en local por `http://localhost:5173/login?prestamista=admin` (el front manda el slug del `?prestamista=`), y administra prestamistas en `/api/v1/plataforma/prestamistas`), y se reemplaza la del admin heredado
  del prestamista `inicial` si todavía tiene una por defecto conocida (la de V5 o `admin123`). Una contraseña elegida nunca se pisa. Sin la variable, el arranque solo loguea un error.
  En local, ponela en `application-local.yml`. En tests vale `test-admin-pass`.
- Mails: armarlos con `MailsDelPrestamista` (remitente = nombre visible del prestamista, su firma, enlaces a `https://<slug>.<DOMINIO_BASE>`;
  sin dominio base, `app.url-portal`). Nunca un asunto o firma fijos.
- **Login por prestamista**: el prestamista sale del subdominio (`<slug>.<DOMINIO_BASE>`) o del campo `prestamista` (slug) del
  body de login y recuperación de contraseña; si vienen los dos, tienen que coincidir. En `localhost` no hay subdominio:
  se usa `PRESTAMISTA_POR_DEFECTO` (`app.tenancy.prestamista-por-defecto`, default `inicial`, el de V20), así que en
  desarrollo se entra como siempre. Para entrar a otro prestamista sin subdominio: `http://localhost:5173/login?prestamista=<slug>`
  (el front lo recuerda en la pestaña y lo manda en login y recuperación; `utils/prestamista.js`). En prod no hay default. En tests `DOMINIO_BASE` es `prestapp.test` (Host
  `<slug>.prestapp.test`). El subdominio `admin` es el panel de SUPERADMIN y está reservado (V22).
- **Zona horaria Argentina**: `PrestAppApplication` fija el TZ por defecto en `America/Argentina/Buenos_Aires`. "Hoy" y "ahora" salen del bean `Clock`
  (`RelojPorPrestamista`: zona del prestamista vigente, de su configuración; sin prestamista, `app.zona-horaria`): inyectarlo y usar `LocalDate.now(clock)`, nunca `LocalDate.now()` sin reloj. En tests, reemplazarlo
  con un `Clock` fijo `@Primary` en una fecha **pasada** (ver `RelojYReglasTest`): la mora del arranque corre con ese reloj sobre la base compartida. En el front, formatear fechas `yyyy-MM-dd` con
  `utils/formatters.js#formatDate` y no con `new Date(...)`, porque eso corre la fecha un día.
- `AdminInitializer` crea el admin y, **al arrancar**, marca cuotas vencidas como `EN_MORA` y recalcula estados de préstamos.
  `NotificationScheduler` corre cada hora, prestamista por prestamista (`PorCadaPrestamista`: solo ACTIVOS, cada uno con su
  contexto, su transacción y su zona): la mora en todos (es idempotente) y los recordatorios en los que son las 8 en su zona.
  En los tests, llamar a `JobsPorPrestamista` (sin ShedLock) en vez de al scheduler.
- Migraciones: `backend/src/main/resources/db/migration/V<n>__snake_case.sql`. No se editan las existentes (un hook lo bloquea): crear la siguiente `V<n+1>` (`/nueva-migracion`).
- Lombok: este proyecto **sí usa Lombok** en entidades, DTOs y servicios. Mantener ese estilo (excepción a la preferencia global).

## Git

- Una rama `PA-XXX` por ticket (siguiente número libre), commits `feat(PA-XXX): ...` / `fix(PA-XXX): ...` en español.
- Cada ticket es un issue de GitHub (con su milestone); el PR lleva `Closes #N`. Los PR se mergean solos (`gh pr merge <n> --auto --merge`) cuando pasan los checks y Claude Review aprueba;
  los que tocan `.claude/` o `.github/workflows/` esperan la aprobación de una persona.
- Cada PR lo revisa Claude (`.github/workflows/claude-review.yml`): comenta en línea y aprueba si no hay problemas bloqueantes.
  Nunca aprueba cambios en `.github/workflows/` ni en `.claude/`. Usa el secreto `CLAUDE_CODE_OAUTH_TOKEN` (suscripción Pro).
