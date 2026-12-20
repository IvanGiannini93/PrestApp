# Guía de textos

Cómo se escribe en PrestApp: panel del prestamista, portal del cliente, panel de plataforma y mails. Sale del hallazgo H30
del diagnóstico (`diagnostico-v2.1.md`).

## Tono

- **Voseo**, siempre: «Escribí», «Elegí», «Probá de nuevo». Nunca «Ingrese», «Seleccione», «Intente» ni «usted».
- Frases cortas y concretas. Se le habla a quien usa la pantalla: «Cobraste la cuota 2», no «Pago registrado exitosamente».
- Sin jerga técnica: «Dirección web», no «Slug»; «Inicio», no «Home» ni «Dashboard».

## Mayúsculas

- Solo la primera palabra y los nombres propios: «Cambiar contraseña», «Nuevo préstamo», «Reglas de préstamo».
- Las fechas van en minúscula: «sábado 2 de enero», «19 de diciembre de 2026». Si una fecha abre la línea, solo su
  primera letra va en mayúscula (`first-letter:uppercase`): «Martes 22 de diciembre · cuota 4 de 10».

## Cantidades y montos

- Singular para 1: «1 cuota», «1 día de atraso». En el código, `cantidad(n, 'cuota')` de `utils/formatters.js`.
- Montos con `formatCurrency`: «$ 10.000,00». Porcentajes con espacio: «28 %».
- Fechas con `formatDate` (`dd/mm/aaaa`) o `formatFechaLarga` («sábado 2 de enero»). Nunca `new Date(...)` con una fecha
  `yyyy-MM-dd`: corre el día.

## El cliente

- Siempre **nombre y apellido** (`nombreDelCliente(prestamo)` o `nombreCompleto` del cliente). El comercio va aparte, debajo
  o entre paréntesis, nunca en lugar del nombre.

## Botones y estados

- El botón dice lo que hace: «Cobrar $ 10.000,00», «Crear préstamo», «Guardar». Nunca «Aceptar» ni «OK».
- Mientras guarda, el botón usa `cargando` (spinner) y conserva su texto: sin «Guardando...», «Creando...».
- Una acción irreversible nombra qué se pierde: «El enlace que ya creaste deja de servir».

## Errores y avisos

- Un error dice qué pasó y qué hacer: «No se pudieron cargar los préstamos» con «Reintentar». Nunca «Error al ...».
- Los errores de un campo van junto al campo («Escribí un email válido»), no arriba del formulario.
- El aviso de éxito confirma con el dato: «Creaste el préstamo de $ 10.000,00 para Ana Suárez».
- Los vacíos explican y ofrecen el paso siguiente: «Todavía no cobraste ninguna cuota».
