package com.prestapp.application.mapper;

import com.prestapp.application.dto.response.PagoClienteResponse;
import com.prestapp.application.dto.response.PagoResponse;
import com.prestapp.domain.model.Pago;
import org.springframework.stereotype.Component;

/**
 * Convierte pagos en su DTO de respuesta.
 */
@Component
public class PagoMapper {

    /**
     * Convierte un pago en su DTO.
     *
     * @param pago pago (con la cuota cargada o accesible en la transacción)
     * @return DTO del pago
     */
    public PagoResponse toResponse(Pago pago) {
        return PagoResponse.builder()
                .id(pago.getId())
                .cuotaId(pago.getCuota().getId())
                .numeroCuota(pago.getCuota().getNumeroCuota())
                .monto(pago.getMonto())
                .fechaPago(pago.getFechaPago())
                .medioPago(pago.getMedioPago().name())
                .registradoPor(pago.getRegistradoPor())
                .createdAt(pago.getCreatedAt())
                .anulado(Boolean.TRUE.equals(pago.getAnulado()))
                .motivoAnulacion(pago.getMotivoAnulacion())
                .anuladoPor(pago.getAnuladoPor())
                .anuladoAt(pago.getAnuladoAt())
                .build();
    }

    /**
     * El pago como lo ve el cliente (sin usuarios internos).
     *
     * @param pago pago, con su cuota y préstamo accesibles
     * @return DTO para el portal
     */
    public PagoClienteResponse toClienteResponse(Pago pago) {
        return new PagoClienteResponse(pago.getId(), pago.getCuota().getPrestamo().getId(),
                pago.getCuota().getNumeroCuota(), pago.getCuota().getPrestamo().getPlazo(), pago.getMonto(),
                pago.getFechaPago(), pago.getMedioPago().name(), Boolean.TRUE.equals(pago.getAnulado()),
                pago.getMotivoAnulacion());
    }
}
