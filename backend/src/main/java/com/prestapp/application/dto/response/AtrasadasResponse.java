package com.prestapp.application.dto.response;

import org.springframework.data.domain.Page;

import java.math.BigDecimal;

/**
 * Préstamos atrasados, de a páginas, con el total atrasado de toda la cartera (no solo de la página).
 *
 * @param totalAtrasado suma de todas las cuotas en mora
 * @param pagina        préstamos atrasados, el de la cuota más vieja primero
 */
public record AtrasadasResponse(BigDecimal totalAtrasado, Page<PrestamoAtrasadoResponse> pagina) {
}
