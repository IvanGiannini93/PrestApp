package com.prestapp.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un préstamo atrasado para el inicio del admin: quién debe, cuánto y desde cuándo, y la cuota a cobrar primero (la
 * más vieja: el cobro va de a una).
 *
 * @param prestamoId       préstamo
 * @param clienteId        cliente
 * @param clienteNombre    nombre del cliente (el mismo que en el resto de la app)
 * @param clienteTelefono  teléfono, para llamar o escribir por WhatsApp
 * @param cuotasAtrasadas  cuántas cuotas tiene en mora
 * @param totalAtrasado    lo que falta de las cuotas en mora (descontados los pagos parciales)
 * @param cuotaId          cuota en mora más vieja
 * @param numeroCuota      su número
 * @param montoCuota       su monto
 * @param saldoCuota       lo que falta de ella
 * @param fechaVencimiento su vencimiento
 * @param diasDeAtraso     días desde ese vencimiento, en la zona del prestamista
 */
public record PrestamoAtrasadoResponse(Long prestamoId, Long clienteId, String clienteNombre, String clienteTelefono,
                                       long cuotasAtrasadas, BigDecimal totalAtrasado, Long cuotaId,
                                       Integer numeroCuota, BigDecimal montoCuota, BigDecimal saldoCuota,
                                       LocalDate fechaVencimiento,
                                       long diasDeAtraso) {
}
