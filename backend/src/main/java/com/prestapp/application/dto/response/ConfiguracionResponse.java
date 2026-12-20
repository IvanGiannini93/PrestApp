package com.prestapp.application.dto.response;

import com.prestapp.domain.model.enums.ColorMarca;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Configuración del prestamista del admin.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionResponse {

    private BigDecimal montoMinimo;
    private BigDecimal montoMaximo;
    private BigDecimal tasaMinima;
    private BigDecimal tasaMaxima;
    private Integer plazoMinimo;
    private Integer plazoMaximo;
    private Integer diasGraciaMaximo;
    private String zonaHoraria;
    private String nombreVisible;
    private String firmaMails;
    private ColorMarca colorMarca;
    private String telefonoContacto;
    private String aliasPago;
}
