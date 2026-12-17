---
paths: ["**/*.java"]
---

# Backend (Java / Spring)

## Capas (paquete `com.prestapp`)
- `domain/` (modelo JPA, enums, interfaces `*Repository`, servicios de dominio puros como `CuotaCalculatorService`) no importa nada de las otras capas.
  `CapasTest` lo verifica, junto con que `application` no importe `web` ni `infrastructure`.
- `application/` (DTOs `dto/request` y `dto/response`, `mapper/`, `usecase/*UseCase`, `exception/`) depende de `domain`, nunca de `web`
  ni de `infrastructure`: lo que necesita de afuera lo pide con una interfaz en `application/port` (`EnvioMail`, `EmisorTokens`;
  también `application/security/CurrentUser`) que implementa `infrastructure`.
- `infrastructure/persistence/Jpa*Repository` es una interfaz que extiende `JpaRepository<E, Long>` **y** el repo de dominio.
  Una query nueva se declara en la interfaz de `domain/repository` y, si hace falta `@Query`, se sobreescribe en la `Jpa*`.
- `web/controller`: controllers delgados que llaman a un `*UseCase` y nada más. Rutas bajo `/api/v1/...`.

## Convenciones
- Lombok: `@RequiredArgsConstructor` para inyección por constructor, `@Slf4j`, entidades con `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`.
  DTOs request con `@Getter @Setter` + Bean Validation; response con `@Builder`.
- Mappers: clases `@Component` escritas a mano con builders (no hay MapStruct).
- Toda respuesta va envuelta en `ApiResponse<T>`: `ResponseEntity.ok(ApiResponse.success(data, "mensaje"))`,
  `201` para altas. Los mensajes al usuario se escriben en español.
- Errores: lanzar (desde `application/exception`) `ResourceNotFoundException` (404), `DuplicateResourceException` / `ConflictException` (409) o `BusinessException` (400). `GlobalExceptionHandler` los traduce a
  `ApiResponse.error(...)`. No capturar en el controller.
  No usar `IllegalArgumentException` como error de negocio (su mensaje no llega al cliente). Texto → enum con
  `ValorEnum.parsear(Tipo.class, valor, "campo")` (o `ValorEnum.buscar`, que devuelve `Optional`, para un mensaje propio o
  valores restringidos), nunca `Enum.valueOf` sobre datos del request.
- Javadoc en clases y métodos públicos (estilo existente, en español).
- `@Transactional` en los métodos de use case que escriben. `open-in-view` está apagado: las relaciones LAZY se leen solo dentro de un use case
  `@Transactional` (los de lectura, `readOnly = true`). En listados, traer las `@ManyToOne` con `@EntityGraph` / `JOIN FETCH`;
  las colecciones salen en lote (`default_batch_fetch_size: 100`). Páginas con `Paginacion.de(page, size, máximo)`.
- Reportes: los totales se calculan en la base (`ReporteRepository`, SQL con `SUM` / `COUNT ... GROUP BY` en `JdbcReporteRepository`).
  No cargar listas de entidades para sumarlas o contarlas en Java.
- Montos con `BigDecimal`, fechas con `LocalDate`. "Hoy" y "ahora" solo con el `Clock` inyectado (`LocalDate.now(clock)`; es
  `RelojPorPrestamista`, en la zona del prestamista vigente); los `@PrePersist` de auditoría son la única excepción.
- Reglas de préstamo (montos, tasas, plazos, días de gracia): son de cada prestamista (`configuracion_prestamista`, leídas con
  `ConfiguracionPrestamistas` / `ReglasVigentes`, con caché) y se validan con `@ReglasPrestamoValidas` en `PrestamoRequest`.
  `app.prestamos.*` (`ReglasPrestamo`) es solo la plantilla de un prestamista nuevo. No fijar esos límites con anotaciones ni constantes.
- Lógica que ya tiene dueño (no reimplementarla):
  - Contraseñas de un usuario: `Usuario.fijarContrasenaElegida` (cambio, recuperación, invitación),
    `fijarContrasenaTemporal` (alta, reenvío), `desbloquear`, `invalidarCodigoRecuperacion`.
  - Secretos aleatorios para un mail: `GeneradorContrasenas` (`generar()`, `codigoRecuperacion()`).
  - Hosts y URLs por subdominio: solo `DominioBase` (`subdominio(host)`, `esElDominio`, `url(slug, ruta)`). Slugs recibidos:
    `Prestamista.normalizarSlug`.
  - Mails: armarlos con `MailsDelPrestamista` (remitente, firma y enlaces del prestamista).
  - Sesión de un usuario autenticado (token + datos): `Sesiones.emitir`.

## Multi-tenant
Aislamiento entre prestamistas en tres capas independientes: filtro de Hibernate, Row Level Security en Postgres y filtro
explícito en el SQL propio. La suite `AislamientoEntrePrestamistasTest` verifica que cada capa alcanza sola.
- Toda fila de `clientes`, `prestamos`, `cuotas`, `pagos`, `usuarios`, `configuracion_prestamista` e `invitaciones` tiene
  `prestamistaId` (tabla `prestamistas`, V20).
  Al crear, se copia del padre (cliente → préstamo → cuotas → pago; cliente → su usuario); nunca sale del request.
- La unicidad es por prestamista (documento, email, username): buscar y validar con `...ByPrestamistaIdAnd...`.
- Prestamista del request: `currentUser.prestamistaRequerido()` (o `prestamistaId()`, null solo para SUPERADMIN), firmado en
  el token (claim `pid`). Nunca por parámetro.
- **Filtro de Hibernate**: esas entidades tienen `@TenantId` e implementan `PerteneceAPrestamista` (salvo
  `ConfiguracionPrestamista`, cuyo id es el prestamista: se busca siempre por prestamista explícito, con RLS por debajo). El prestamista de la sesión
  sale del usuario autenticado o, fuera de un request, de `ContextoPrestamista`. Sin ninguno, todo SQL falla
  (`ExigirPrestamistaStatementInspector`) en vez de leer todo.
- `EntityManager.find` no aplica el filtro: `findById` está redefinido con `@Query` JPQL en cada `Jpa*Repository`. Una entidad
  nueva con prestamista necesita lo mismo, más `@TenantId`, `PerteneceAPrestamista`, su política RLS (migración) y su tabla en
  `TABLAS_CON_PRESTAMISTA` de `AislamientoEntrePrestamistasTest` (si falta, o falta el RLS, falla
  `todaTablaConPrestamistaEstaCubierta`).
- **Fuera de un request autenticado** (jobs, arranque, login y recuperación de contraseña): marcar el método del use case con
  `@OperacionDePlataforma` (cruza prestamistas a propósito) o, en infraestructura, abrir
  `try (var ambito = ContextoPrestamista.plataforma())` / `ContextoPrestamista.de(id)`. El contexto se abre **antes** de la
  transacción: la sesión y la conexión toman el prestamista al abrirse, y cambiarlo dentro de una transacción abierta no
  cambia el de la conexión (un job que recorra prestamistas abre una transacción por prestamista).
- **RLS**: la app se conecta con `prestapp_app` (sin privilegios); `DataSourceConPrestamista` fija `app.prestamista_id` en cada
  conexión (`'0'` = plataforma, vacío = sin filas). Una tabla nueva con `prestamista_id` lleva `ENABLE` + `FORCE ROW LEVEL
  SECURITY` y la política `prestamista_aislado` (ver V21).
- **SQL propio** (`JdbcTemplate`, consultas nativas): filtrar `prestamista_id = :prestamistaId` en **cada tabla** que lee,
  además de RLS (ver `JdbcReporteRepository`). Preferir JPQL, que filtra Hibernate.
- **Endpoint nuevo**: agregar su caso `@Aisla("MÉTODO /ruta")` en `AislamientoEntrePrestamistasTest` (404 sobre recursos de
  otro prestamista, sin cambios en su base; o listados solo con lo propio). Si no, el test de cobertura falla.
- Tests: `@IntegrationTest` abre el contexto de plataforma en el hilo del test (para preparar y verificar con repositorios);
  los requests con token igual se filtran por su usuario. `@SinContextoPorDefecto` prueba sin contexto, como en prod.
  `TestDatos.nuevoPrestamista()` da un prestamista vacío con el token de su admin.

## Invariantes de negocio (no romper)
- Suma de cuotas = monto total (capital × (1 + tasa/100)). Las cuotas se redondean hacia abajo a 2 decimales y **el residuo va a la última**.
- Fechas de cuotas: `FrecuenciaPago.fechaCuota(fechaInicio, i)` + días de gracia, con i = 1..n (la cuota 1 cae en `fechaInicio`).
  DIARIA / SEMANAL / QUINCENAL suman 1 / 7 / 14 días por cuota; MENSUAL usa meses calendario desde `fechaInicio`
  (31/01 → 28/02 → 31/03). Las fechas se calculan solo al crear el préstamo: nunca recalcular las de préstamos existentes.
- Estado y saldo del préstamo salen de sus cuotas, solo con `Prestamo.recalcularEstadoYSaldo()` (saldo = cuotas impagas; todas `PAGADA` → `COMPLETADO`;
  alguna `EN_MORA` → `EN_MORA`; si no, `ACTIVO`; `CANCELADO` no cambia). No setear estado ni saldo a mano. La mora la marca `MoraUseCase`.
- Pagar una cuota ya `PAGADA` se rechaza con 409.
- Pagos solo por `PagoUseCase`: cada pago deja un registro en `pagos` (medio, usuario); un pago no se borra, se anula con motivo.
  Al pagar o anular se bloquea primero el préstamo y después la cuota (`findByIdParaActualizar`), siempre en ese orden.
- Usuario del request: solo con `CurrentUser` (`application/security`), inyectado en el use case: `username()`, `rol()`, `prestamistaId()`, `clienteId()`.
  Los controllers no leen `@AuthenticationPrincipal`. Portal cliente: todo se filtra por `currentUser.clienteId()`
  en `PortalClienteUseCase`. Nunca recibir el clienteId por parámetro.
- Login: 5 intentos fallidos bloquean 15 min (`app.security.*`). JWT admin 60 min, cliente 30 min.
- Mails: los de un request (acceso, recuperación) con `EmailService.enviarDespuesDelCommit` (asincrónico, solo si la transacción confirma);
  `sendEmail` (sincrónico, con reintentos) solo en jobs. Todo `@Scheduled` nuevo lleva `@SchedulerLock` (ShedLock, tabla `shedlock`).
