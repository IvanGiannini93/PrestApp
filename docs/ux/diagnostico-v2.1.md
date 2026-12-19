# PrestApp: diagnóstico UX/UI y propuesta

Revisión del 19/12/2026 sobre la v2.0.0, hecha recorriendo los tres roles en un entorno local con datos de demo.
Es la base de las milestones **«Rediseño visual (v2.1.0)»** (solo front) y **«Funcionalidades (v2.2.0)»** (backend).
Los IDs de hallazgo (H1–H31), de ticket (1.1–5.6) y de backend (B1–B10) se usan en los issues.

## Decisiones tomadas

- **Versiones:** v2.1.0 es solo front (entregas 1 a 5). Lo que necesita backend (B1–B10) va en v2.2.0. Donde un
  hallazgo es «parcial», v2.1.0 hace la versión posible con la API actual.
- **Sesión:** persistente en los tres roles (ticket 4.7), acotada por el vencimiento del token; «Cerrar sesión» la
  termina en todas las pestañas.
- **Pago parcial y fecha real del cobro (H16, B7):** cambian reglas de negocio; van en v2.2.0.
- **Orden de cobro:** si hay cuotas anteriores impagas, la app avisa y deja seguir (no bloquea).
- **Ganancia neta:** Reportes abre con la ganancia neta total (intereses de las cuotas ya cobradas).
- **Marca:** cinco colores probados para elegir, no un color libre.

## 1. Resumen ejecutivo

1. **Estado actual:** las operaciones de fondo funcionan (alta, préstamo, pago, anulación, invitación). Falla la capa
   que las muestra, sobre todo en el celular, donde trabajan el cliente y buena parte de los prestamistas.
2. **Mejora 1, layout para celular:** a 390 px la barra lateral ocupa 256 px y deja 134 px para el contenido. En el
   detalle de un préstamo, el botón «Pagar» queda fuera de la vista.
3. **Mejora 2, pantallas de inicio que respondan la pregunta del día:** al prestamista, a quién cobrarle hoy y quién
   está atrasado, con «Cobrar» ahí mismo. Al cliente, cuánto paga y cuándo.
4. **Mejora 3, avisos confiables:** un error al crear un cliente aparece tapado detrás del modal, registrar un pago no
   confirma nada y, si la API falla, Reportes muestra $ 0,00 como si fuera real.
5. **Orden:** primero tokens, layout y avisos; después las pantallas de inicio; al final la marca por prestamista.

## 2. Hallazgos priorizados

«Parcial» = hay una versión útil con la API actual y una mejor con datos nuevos.

| ID | Pantalla / flujo | Problema | Rol | Impacto | Propuesta | Backend |
|---|---|---|---|---|---|---|
| H1 | Todas, a 390 px | La barra lateral mide siempre 256 px; quedan 134 px útiles: montos cortados, textos encimados | Admin, Cliente | Alto | Barra inferior en celular, lateral desde 1024 px | No |
| H2 | Detalle de préstamo, 390 px | De las cuotas se ve solo el número; «Pagar» no se ve pero «Cancelar Préstamo» sí | Admin | Alto | Cuotas en tarjetas, «Cobrar» siempre visible | No |
| H3 | Inicio del admin | Muestra $ vencidos pero no de quién; las filas de próximas cuotas no se pueden tocar | Admin | Alto | Secciones Atrasadas, Hoy, Próximos días, con «Cobrar» | Parcial |
| H4 | Inicio del cliente | La próxima cuota está detrás de un despliegue sin señal; «Monto Total» es el capital, no lo que debe | Cliente | Alto | Próxima cuota y saldo arriba | No |
| H5 | Historial del cliente | Se titula «Mis Préstamos» y no muestra ningún pago | Cliente | Alto | Pantalla «Pagos» con fecha y monto | Parcial (medio de pago) |
| H6 | Crear cliente | El error del servidor (documento repetido) queda tapado detrás del modal | Admin | Alto | Error dentro del formulario, junto al campo | No |
| H7 | Errores de carga | Con la API caída, Reportes muestra $ 0,00 y Home «No hay cuotas», sin aviso | Admin | Alto | Estado de error con «Reintentar»; nunca un cero inventado | No |
| H8 | Recuperar contraseña | El enlace del mail abre el paso 1 y no hay dónde poner el código | Todos | Alto | «Ya tengo un código»; después, enlace directo | Parcial |
| H9 | Marca | Login, recuperación y portal muestran el logo de PrestApp | Cliente | Alto | Marca por prestamista | Sí |
| H10 | Mora | Sin días de atraso ni teléfono en lista y detalle | Admin | Alto | «10 días de atraso», monto vencido, Llamar y WhatsApp | Parcial |
| H11 | Alta de prestamista | Si el email se carga mal, «Editar» no permite corregirlo | Superadmin | Alto | Confirmar el email antes de crear; después, editarlo | Parcial |
| H12 | Pagar y crear préstamo | No hay mensaje de éxito | Admin | Medio | «Cobraste $ X de Ana, cuota 1» con «Ver préstamo» | No |
| H13 | Avisos | Al irse, el aviso corre la tabla y se toca la fila equivocada | Admin, Superadmin | Medio | Avisos flotantes que no mueven el contenido | No |
| H14 | Configuración | El error al guardar aparece ~490 px arriba de lo visible | Admin | Medio | Error junto al campo, con desplazamiento y foco | No |
| H15 | Registrar pago | El modal no dice de quién es la cuota; deja pagar la 3 antes que la 1 sin avisar | Admin | Medio | «Cobrar cuota 1 a Ana Suárez» y aviso de anteriores impagas | No |
| H16 | Registrar pago | No permite fecha del cobro ni monto parcial | Admin | Medio | Campos opcionales Fecha y Monto | Sí (v2.2.0) |
| H17 | Lista de préstamos | «Cancelar», irreversible, pesa lo mismo que «Detalle»; la confirmación no dice cliente ni monto | Admin | Medio | Sacarlo de la lista; en el detalle, dentro de «Más acciones» | No |
| H18 | Búsqueda en préstamos | Tres campos; «maria» no encuentra a María; busca solo en la pestaña actual | Admin | Medio | Un buscador, sobre todos los estados | Parcial (tildes) |
| H19 | Ficha del cliente | No muestra préstamos, no permite crear uno ni editar; Clientes sin buscador | Admin | Medio | Ficha con página propia | Parcial (editar) |
| H20 | Invitación | No dice si el cliente entró; el botón principal regenera y anula sin confirmar | Admin | Medio | «Enviar por WhatsApp» principal; regenerar secundario | Parcial (estado) |
| H21 | Detalle de préstamo | No tiene URL propia | Admin | Medio | Ruta `/admin/prestamos/:id` | No |
| H22 | Crear préstamo | No aclara que la tasa es sobre el total; la vista previa no da fechas | Admin | Medio | Ayuda en el campo y resumen con fechas | No |
| H23 | Primer ingreso | Pide otra vez la temporal; saluda «Hola, Admin» y todo en cero, sin guía | Admin nuevo | Medio | No repetirla y 3 primeros pasos | Parcial (nombre) |
| H24 | Contraseñas | «¿Olvidaste…?» aparece tras fallar; mínimo de 6 se conoce por el error; no se puede ver lo escrito | Todos | Medio | Enlace visible, requisito a la vista, «Mostrar» | No |
| H25 | Contraste | Grises 2,54:1, amarillos 2,94:1, verdes 3,30:1 (AA pide 4,5:1) | Todos | Medio | Tokens de la sección 3 | No |
| H26 | Teclado y lectores | Filas solo con mouse; modales sin `role="dialog"` ni Escape | Todos | Medio | Corregir Modal, Table y Tabs | No |
| H27 | Sesión por pestaña | La sesión no pasa a una pestaña nueva | Todos | Medio | Sesión persistente entre pestañas | No |
| H28 | Tabla de prestamistas | A 980 px las acciones quedan fuera; botones de 16 px | Superadmin | Medio | Menú de acciones por fila | No |
| H29 | Mails | Texto plano; la bienvenida ofrece dos caminos a la vez | Cliente | Medio | Un solo camino, con botón | Sí |
| H30 | Textos | «Ingrese», «1 cuotas», «Home», «19 De Diciembre De 2026»; el mismo cliente con dos nombres | Todos | Bajo | Guía de textos y revisión | No |
| H31 | Reportes | Repite los totales de Home; no define ganancia neta ni período | Admin | Bajo | Abrir con ganancia e ingresos por mes | Parcial (período) |

### Lo que ya funciona y conviene conservar

- La vista previa con total y cuota al crear un préstamo.
- La anulación con motivo obligatorio y su registro en el historial de pagos.
- Los textos de confirmación al suspender y al reenviar el acceso.
- La invitación: nombra al prestamista, muestra el usuario y pide solo la contraseña.
- El slug que se completa solo al escribir el nombre del negocio.

## 3. Sistema de diseño

Regla central: **el color de marca identifica al prestamista y los colores de estado significan siempre lo mismo.**

### Color

Variables CSS leídas por Tailwind. Los componentes usan solo tokens, nunca un color directo.

| Token | Valor | Uso | Contraste |
|---|---|---|---|
| `marca` | #217A4B (por defecto) | Botón principal, ítem activo, encabezado del portal | 5,32:1 con blanco |
| `marca-fuerte` | #1B5E3B | Botón presionado, texto sobre `marca-suave` | 6,86:1 |
| `marca-suave` | #E8F4ED | Fondo del ítem activo | – |
| `texto` | #111827 | Títulos, montos, datos | 17,74:1 |
| `texto-secundario` | #4B5563 | Etiquetas y ayudas | 7,56:1 |
| `borde-campo` | #8A94A3 | Borde de campos | 3,07:1 |
| `fondo` / `superficie` | #F7F9F8 / #FFFFFF | Página / tarjetas | – |
| `foco` | #1D4ED8 | Contorno de foco de 2 px, igual para todas las marcas | 6,70:1 |
| `peligro` | #B91C1C | Acción irreversible | 6,47:1 con blanco |

**Montos:** siempre en `texto`; el color va en el badge o la etiqueta.

### Estados

Cada badge lleva texto e ícono, para no depender del color.

| Estado | Texto / fondo | Contraste | Cuándo |
|---|---|---|---|
| Pagada, Completado | #166534 / #DCFCE7 | 6,49:1 | Cuota o préstamo saldado |
| Pendiente | #374151 / #F3F4F6 | 9,37:1 | Vence más adelante: no pide atención |
| Vence hoy | #92400E / #FEF3C7 | 6,37:1 | Calculado con la fecha de vencimiento |
| Atrasada | #991B1B / #FEE2E2 | 6,80:1 | Con número: «10 días de atraso» |
| Activo | #1E40AF / #DBEAFE | 7,15:1 | Préstamo o prestamista en curso |
| Cancelado, Anulado, Suspendido | #374151 / #F3F4F6, con ícono | 9,37:1 | Fuera de circulación |

### Marca por prestamista

Colores a elegir (todos AA con texto blanco; sin rojo, naranja ni amarillo, que se confunden con los estados):
Verde #217A4B, Petróleo #0F766E, Azul #1D4ED8, Violeta #6D28D9, Grafito #334155.

| Elemento | Cliente | Prestamista |
|---|---|---|
| Nombre y logo | Login, portal, invitación, mails | Encabezado del panel |
| Color | Botones, encabezado, ítem activo | Igual |
| PrestApp | «Con tecnología de PrestApp», chico al pie | Pie del menú |
| Tipografía, espaciado, estados | Iguales para todos | Iguales para todos |

Sin logo: iniciales sobre el color de marca («PD» para Préstamos Demo). El superadmin conserva la marca PrestApp.
Color, logo y dato público por subdominio: B1/B2 (v2.2.0); en v2.1.0, iniciales y nombre (ticket 5.5).

### Tipografía

Inter servida desde la app, con la del sistema de respaldo, por sus cifras tabulares (alternativa: `tabular-nums`
sobre la actual).

| Rol | Tamaño / interlínea | Peso | Uso |
|---|---|---|---|
| Monto principal | 32 / 40 | 700 | Próxima cuota, total a cobrar hoy |
| Título de pantalla | 24 / 32 | 700 | Un `h1` por pantalla |
| Título de sección | 18 / 28 | 600 | Tarjetas y modales |
| Cuerpo | 16 / 24 | 400 | Texto y campos (menos de 16 px hace zoom en iOS) |
| Apoyo | 14 / 20 | 400–500 | Etiquetas, tablas, badges |
| Mínimo | 12 / 16 | 500 | Solo datos accesorios |

### Espaciado, radios, sombras y cortes

| Grupo | Escala | Regla |
|---|---|---|
| Espaciado | 4, 8, 12, 16, 24, 32, 48 px | 16 px de margen en celular, 32 px en escritorio |
| Radios | 8, 12, 9999 px | Campos y botones, tarjetas y modales, badges |
| Sombras | Ninguna, baja, alta | Tarjetas con borde; baja para menús; alta para modales y avisos |
| Alto de toque | 44 px mínimo, 48 px la acción principal | |
| Cortes | 640, 1024 px | Hasta 1023: barra inferior. Desde 1024: barra lateral |

### Íconos

Lucide (`lucide-react`), trazo 2 px, tamaños 20 y 24.

| Uso | Ícono | Uso | Ícono |
|---|---|---|---|
| Inicio | `House` | Cobrar | `HandCoins` |
| Clientes | `Users` | Atrasada | `TriangleAlert` |
| Préstamos | `Banknote` | Vence hoy | `Clock` |
| Reportes | `ChartColumn` | Pagada | `CircleCheck` |
| Configuración | `Settings` | Invitación | `QrCode` |

### Componentes

| Componente | Variantes | Estados y reglas |
|---|---|---|
| Button | principal, secundario, texto, peligro; sm, md, lg | Cargando, deshabilitado, foco. Un solo principal por vista. Reemplaza los botones circulares |
| Input | Texto, monto, porcentaje, fecha, selección, contraseña | Ayuda, error (`aria-describedby`), deshabilitado. Monto con separador de miles |
| Table | Tabla desde 1024 px, tarjetas debajo | Esqueleto, vacío con acción, sin resultados, error con «Reintentar» |
| Modal | confirmación, formulario | Uno solo: `role="dialog"`, foco adentro, Escape, botones fijos; hoja completa en celular |
| StatusBadge | Los seis estados | Un único mapa estado → texto, color, ícono |
| Tabs | Con contador | Deslizables en celular, `role="tab"`, pestaña en la URL |
| Alerta | info, éxito, aviso, error | Mensajes que deben quedarse |
| Pagination | Numérica; «Cargar más» en celular | Conserva filtros en la URL |
| Layout | panel, portal, acceso | Una sola lista de navegación para barra lateral e inferior |
| Aviso (nuevo) | Éxito, error, con acción | Flotante, `role="status"`, 6 s, no mueve contenido |
| Tarjeta de cuota (nuevo) | Admin, cliente | Persona, monto, vencimiento relativo, acción |
| Estado vacío (nuevo) | Primera vez, sin resultados | Explica y ofrece el siguiente paso |
| Esqueleto (nuevo) | Tarjeta, fila, monto | Aparece después de 300 ms |
| Menú de acciones (nuevo) | Por fila, por pantalla | Contiene lo irreversible, separado del resto |

### Extensibilidad

- **App mobile:** tokens en un archivo de datos que sirve a Tailwind hoy y a React Native mañana.
- **Notificaciones:** mismos estados y tarjeta de cuota; cada préstamo necesita su URL.
- **Más reportes:** filtro de período, dato principal, gráfico y tabla.
- **Control:** página interna `/ui` con cada componente y regla de lint contra colores directos.

## 4. Propuesta por pantalla

Cada pantalla abre con la tarea más frecuente de su rol: cobrar (prestamista), saber cuánto y cuándo pagar (cliente),
dar acceso (superadmin).

### Cliente: Inicio

```
+--------------------------------------+
| [PD] Préstamos Demo            (MF)  |
+--------------------------------------+
| Hola, María                          |
| TU PRÓXIMA CUOTA                     |
| $ 28.750                             |
| Vence el sábado 2 de enero           |
| Cuota 3 de 6 - faltan 14 días        |
+--------------------------------------+
| Te falta pagar           $ 115.000   |
| [#######-------------]  2 de 6       |
+--------------------------------------+
| Próximas cuotas                      |
| 4   sáb 9 de enero        $ 28.750   |
| 5   sáb 16 de enero       $ 28.750   |
+--------------------------------------+
|    Inicio      Pagos      Cuenta     |
+--------------------------------------+
```

- Arriba: monto y fecha de la próxima cuota; si hay una atrasada, ocupa ese lugar («Atrasada, 10 días»).
- «Monto Total» pasa al detalle como «Te prestaron»; se va el banner con la fecha de hoy.
- Con más de un préstamo: arriba la cuota más próxima de todos; abajo, una tarjeta por préstamo.
- Datos: `GET /mi-prestamo` (saldo) y `GET /mi-prestamo/{id}` (cuotas).

### Cliente: Pagos y Cuenta

- **Pagos** reemplaza a Historial: lista por fecha («Cuota 2, $ 28.750, pagada el…»); terminados y cancelados al final,
  plegados.
- **Cuenta** reúne datos personales, contraseña y cierre de sesión.

### Admin: Inicio

```
+--------------------------------------+
| [PD] Préstamos Demo        (buscar)  |
+--------------------------------------+
| Para cobrar hoy           $ 41.700   |
+--------------------------------------+
| ATRASADAS (1)            $ 125.000   |
| Carlos Rodríguez         $ 125.000   |
| Kiosco El Sol - 10 días de atraso    |
| [ WhatsApp ]            [ Cobrar ]   |
+--------------------------------------+
| HOY (2)                              |
| Jorge Pereyra             $ 24.000   |
| Taller Pereyra - cuota 1 de 4        |
|                         [ Cobrar ]   |
+--------------------------------------+
| PRÓXIMOS 7 DÍAS              (ver)   |
+--------------------------------------+
| Inicio  Clientes  (+)  Préstamos Más |
+--------------------------------------+
```

- Total a cobrar hoy, después atrasadas y hoy; «Cobrar» abre el modal sin salir.
- Cobrado y pendiente acumulados pasan a Reportes. El botón (+) reemplaza a los tres círculos.
- En escritorio: atrasadas y hoy en dos columnas.
- Con la API actual: próximas cuotas ya trae `cuotaId`; atrasadas desde los préstamos en mora. Carteras grandes: B3.

### Admin: cobrar una cuota

```
+--------------------------------------+
| Cobrar cuota                    (x)  |
| Ana Suárez - cuota 1 de 8            |
| $ 17.700            Vence hoy        |
| ¿Cómo te pagó?                       |
| (*) Efectivo  ( ) Transf.  ( ) Otro  |
| [       Registrar $ 17.700        ]  |
+--------------------------------------+
```

- 2 toques desde Inicio (hoy son 4 o 5). Medio de pago a la vista.
- Al confirmar: «Cobraste $ 17.700 de Ana Suárez», con «Ver préstamo».
- Cuotas anteriores impagas: «La cuota 1 sigue impaga. ¿Cobrás la 3 igual?».

### Admin: Préstamos

- Un buscador (nombre, comercio o documento) que busca en todos los estados mientras se escribe.
- Filtros En curso, Atrasados, Terminados, Cancelados; deslizables en celular.
- Fila: cliente y comercio, saldo, avance «3 de 10», estado; se toca entera. Sin «Cancelar».

### Admin: detalle de préstamo

```
+--------------------------------------+
| < Préstamos                     (:)  |
| Carlos Rodríguez                     |
| Kiosco El Sol    ! 10 días de atraso |
| [ Llamar ]             [ WhatsApp ]  |
+--------------------------------------+
| Debe          Pagó        Prestado   |
| $ 375.000     0 de 3      $ 300.000  |
+--------------------------------------+
| 1  9 dic   $ 125.000  Atrasada       |
|                         [ Cobrar ]   |
| 2  19 ene  $ 125.000  Pendiente      |
+--------------------------------------+
| Historial de pagos              (v)  |
+--------------------------------------+
```

- Nombre completo. «Cobrar» destacado solo en la cuota que corresponde.
- Plegado: tasa, creación, historial. Menú (:) con «Cancelar préstamo» y confirmación que nombra cliente, saldo y cuotas.

### Admin: nuevo préstamo

- Página en celular, modal en escritorio; botón y resumen fijos abajo.
- Selector de cliente con búsqueda y «Crear cliente nuevo».
- «Interés total (%)»: «Se aplica una vez sobre el monto. $ 40.000 al 20 % son $ 48.000».
- Resumen: «4 cuotas semanales de $ 12.000, del 28 de diciembre al 18 de enero. Ganás $ 8.000».
- Límites de Configuración solo si el valor se pasa. Días de gracia en «Más opciones».

### Admin: Clientes y ficha

- Lista con buscador, orden alfabético, nombre con comercio.
- Ficha con URL propia: deuda total, préstamos, Llamar, WhatsApp, «Nuevo préstamo» con el cliente elegido.
- Invitación: «Enviar por WhatsApp» arriba, después QR y copiar; regenerar pide confirmación.
- Alta: ofrecer «Invitar al portal» y «Crear préstamo».

### Admin: Reportes y Configuración

- Reportes: ganancia neta total («intereses ya cobrados») y la del mes, ingresos por mes, composición en barra.
- Configuración: «Mi negocio», «Reglas de préstamo» y «Mails», cada una con su Guardar; zona horaria en lista;
  vista previa de la firma.

### Admin nuevo: primer ingreso

```
+--------------------------------------+
| Te damos la bienvenida a             |
| Créditos del Sur                     |
| 1 Revisá tus montos y tasas      >   |
| 2 Cargá tu primer cliente        >   |
| 3 Creá el primer préstamo        >   |
+--------------------------------------+
```

- Reemplaza a los importes en $ 0,00 hasta que haya un préstamo; los pasos se marcan solos.
- La contraseña temporal recién ingresada no se vuelve a pedir.

### Acceso: login, invitación y recuperación

- Login: marca del prestamista, «Email o usuario», «Mostrar», «Olvidé mi contraseña» siempre visible.
- Recuperación: usuario precargado y «Ya tengo un código»; al terminar, el login confirma el cambio.
- Invitación: conservar la estructura y sumar el requisito de 6 caracteres.

### Superadmin: Prestamistas

- Buscador y «Nuevo prestamista»; primero los que nunca entraron («Todavía no entró», con «Reenviar acceso» visible).
- Menú de acciones por fila; tarjetas en celular.
- Alta: «Dirección web» en lugar de «Slug», con vista previa; confirmar el email antes de crear.
- Privacidad: solo cantidades, nunca montos ni nombres de clientes.

## 5. Plan de implementación

Las entregas 1 y 2 desbloquean el resto. Tamaños relativos (S, M, L).

| Ticket | Alcance | Listo cuando | Tamaño | Depende de |
|---|---|---|---|---|
| 1.1 Tokens | Variables CSS y Tailwind | Ningún componente común usa colores directos | M | – |
| 1.2 Íconos | Lucide en lugar de emojis | No quedan emojis | S | – |
| 1.3 Button e Input | Variantes, estados, error por campo, contraseña visible, monto con miles | 44 px y etiqueta en todos | M | 1.1 |
| 1.4 Modal único | Foco, Escape, botones fijos, hoja en celular | Se usa solo con teclado | M | 1.3 |
| 1.5 Avisos y Alerta | Aviso flotante y errores en el formulario | Documento repetido junto al campo; los avisos no mueven la tabla | M | 1.1 |
| 1.6 Carga, vacío y error | Esqueleto, Estado vacío, «Reintentar» | Con la API caída nada muestra $ 0,00 ni «No hay» | M | 1.1 |
| 1.7 StatusBadge | Mapa único, «Vence hoy», días de atraso | Mismo texto y color en todas las pantallas | S | 1.1, 1.2 |
| 1.8 Página `/ui` | Catálogo de componentes | Cubre todos los de la sección 3 | S | 1.3–1.7 |
| 2.1 Layout adaptable | Barra inferior hasta 1023 px, lateral desde 1024 | A 390 px sin desplazamiento horizontal | L | 1.1, 1.2 |
| 2.2 Table a tarjetas | Tarjetas debajo de 1024 px, filas accesibles | Todo se opera a 390 px | L | 1.6 |
| 2.3 URLs propias | Préstamo, cliente, pestañas y filtros en la ruta | Recargar y volver atrás conservan la pantalla | M | – |
| 2.4 Menú Cuenta | Perfil, contraseña y cierre juntos | Una sola entrada en los tres roles | S | 2.1 |
| 3.1 Inicio del cliente | Próxima cuota, saldo, próximas | Visibles a 390 px sin tocar | M | 2.1 |
| 3.2 Pagos del cliente | Cuotas pagadas con fecha | María ve sus cuotas pagadas | S | 3.1 |
| 3.3 Modal Cobrar | Cliente, cuota, medio, aviso de orden, éxito | Nombra al cliente y confirma | M | 1.4, 1.5 |
| 3.4 Inicio del admin | Atrasadas, hoy, próximas, con «Cobrar» | Se cobra una cuota de hoy en 2 toques | L | 2.1, 3.3 |
| 3.5 Detalle de préstamo | Nombre, contacto, días de atraso, cancelar en el menú | «Cobrar» visible a 390 px | M | 2.2, 2.3, 3.3 |
| 4.1 Lista de préstamos | Un buscador, filtros, saldo | «Carlos» se encuentra aunque esté en mora | M | 2.2, 2.3 |
| 4.2 Clientes y ficha | Buscador, página propia, préstamos, contacto | Desde la ficha se crea un préstamo | L | 2.2, 2.3 |
| 4.3 Nuevo préstamo | Selector con búsqueda, interés explicado, resumen | Se crea un cliente sin salir del flujo | M | 1.3, 1.4 |
| 4.4 Invitación | WhatsApp, copiar, QR; regenerar con confirmación | El botón principal no anula nada | S | 4.2 |
| 4.5 Login y recuperación | Voseo, enlace visible, «Ya tengo un código» | Se completa desde el enlace del mail | M | 1.3 |
| 4.6 Primer ingreso | Sin repetir la temporal, 3 pasos | Un admin nuevo llega a su primer préstamo | M | 3.4, 4.3 |
| 4.7 Sesión persistente | Sobrevive al cierre de pestaña, en todos los roles | Cerrar sesión cierra todas las pestañas | S | – |
| 5.1 Reportes | Ganancia neta primero, barra en lugar de anillo | No repite los totales de Inicio | M | 1.6 |
| 5.2 Configuración | Secciones, zona en lista, error junto al campo | Un error al guardar siempre se ve | M | 1.3, 1.5 |
| 5.3 Superadmin | Buscador, menú de acciones, email confirmado | Todo entra a 980 y 390 px | M | 2.2 |
| 5.4 Textos | Voseo, plurales, fechas, un nombre por cliente | Sin «Ingrese», «Home» ni «1 cuotas» | S | – |
| 5.5 Marca provisoria | Iniciales y nombre en panel y portal | El prestamista pesa más que PrestApp | S | 2.1 |
| 5.6 Accesibilidad | Teclado, lector, contraste | WCAG 2.2 AA en pagos y acceso | M | Todas |

### Requiere backend (v2.2.0)

| ID | Cambio | Habilita |
|---|---|---|
| B1 | Dato público por subdominio: nombre, color, logo, si existe | Marca en el login; aviso de subdominio inexistente |
| B2 | Color y logo en la configuración | Marca completa en panel, portal y mails |
| B3 | Cuotas vencidas con días de atraso, teléfono, `clienteId` y `prestamoId` | Inicio del admin con carteras grandes |
| B4 | Próxima cuota en el listado de préstamos | Ordenar por vencimiento |
| B5 | Editar el email del admin de un prestamista | Corregir altas mal cargadas |
| B6 | Búsqueda sin tildes, en un solo campo | «maria» encuentra a María |
| B7 | Fecha real del cobro y pago parcial | Cobros de ayer o incompletos (cambia reglas de negocio) |
| B8 | Estado de la invitación y edición de clientes | Saber quién ya entró; corregir datos |
| B9 | Enlace de recuperación con código y mails con formato | Recuperar en un paso desde el celular |
| B10 | Contacto y alias de pago del prestamista; pagos visibles para el cliente | «Cómo pagar», «Escribirle», comprobante |

## Alcance de la revisión

- Tres roles, primer ingreso, recuperación e invitación, en una ventana de 980 px. Los 390 px se evaluaron con copias
  estáticas de las pantallas principales: falta probar gestos y teclado en un teléfono real.
- No se revisó el código ni la documentación de la API: lo marcado «requiere backend» se confirma en cada ticket.
- Sin probar: lector de pantalla, impresión del QR, cancelación de un préstamo y listas de más de una página.
