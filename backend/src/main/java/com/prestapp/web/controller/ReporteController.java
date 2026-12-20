package com.prestapp.web.controller;

import com.prestapp.application.dto.response.AtrasadasResponse;
import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.dto.response.CobroSemanalResponse;
import com.prestapp.application.dto.response.GananciaMensualResponse;
import com.prestapp.application.dto.response.ProximaCuotaResponse;
import com.prestapp.application.dto.response.ReporteCobranzaResponse;
import com.prestapp.application.usecase.ReporteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST para reportes.
 * <p>
 * Expone el endpoint de reporte de cobranza.
 * Acceso restringido a usuarios con rol ADMIN.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteUseCase reporteUseCase;

    /**
     * Genera el reporte de cobranza con totales por categoría.
     *
     * @return reporte con cuotas pagadas, pendientes y vencidas
     */
    @GetMapping("/cobranza")
    public ResponseEntity<ApiResponse<ReporteCobranzaResponse>> reporteCobranza() {
        ReporteCobranzaResponse response = reporteUseCase.generarReporte();
        return ResponseEntity.ok(ApiResponse.success(response, "Reporte de cobranza generado exitosamente"));
    }

    /**
     * Obtiene las próximas cuotas a cobrar.
     *
     * @param limit cantidad máxima (default 5)
     * @return lista de próximas cuotas con datos del cliente
     */
    @GetMapping("/proximas-cuotas")
    public ResponseEntity<ApiResponse<List<ProximaCuotaResponse>>> proximasCuotas(
            @RequestParam(defaultValue = "5") int limit) {
        List<ProximaCuotaResponse> response = reporteUseCase.proximasCuotas(limit);
        return ResponseEntity.ok(ApiResponse.success(response, "Próximas cuotas obtenidas"));
    }

    /**
     * Préstamos atrasados (con cuotas en mora), de a páginas: cliente, teléfono, días de atraso y la cuota a cobrar
     * primero, más el total atrasado de toda la cartera.
     *
     * @param page página (desde 0)
     * @param size tamaño (hasta 50)
     * @return total atrasado y página de préstamos atrasados
     */
    @GetMapping("/atrasadas")
    public ResponseEntity<ApiResponse<AtrasadasResponse>> atrasadas(@RequestParam(defaultValue = "0") int page,
                                                                    @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                reporteUseCase.atrasadas(Paginacion.de(page, size, Paginacion.MAXIMO_ATRASADAS)), "Atrasadas obtenidas"));
    }

    /**
     * Obtiene contadores de préstamos por estado.
     *
     * @return mapa con estado -> cantidad
     */
    @GetMapping("/contadores-prestamos")
    public ResponseEntity<ApiResponse<Map<String, Long>>> contadoresPrestamos() {
        Map<String, Long> contadores = reporteUseCase.contadoresPorEstado();
        return ResponseEntity.ok(ApiResponse.success(contadores, "Contadores obtenidos"));
    }

    /**
     * Obtiene datos de cobros por semana para gráficos.
     *
     * @param weeks cantidad de semanas (default 12)
     * @return lista de cobros semanales con cobrado, esperado y acumulado
     */
    @GetMapping("/cobros-semanal")
    public ResponseEntity<ApiResponse<List<CobroSemanalResponse>>> cobrosSemanal(
            @RequestParam(defaultValue = "12") int weeks) {
        List<CobroSemanalResponse> response = reporteUseCase.cobrosSemanal(weeks);
        return ResponseEntity.ok(ApiResponse.success(response, "Cobros semanales obtenidos"));
    }

    /**
     * Obtiene ganancias mensuales (bruto y neto) de los últimos 6 meses.
     */
    @GetMapping("/ganancias-mensuales")
    public ResponseEntity<ApiResponse<List<GananciaMensualResponse>>> gananciasMensuales() {
        List<GananciaMensualResponse> response = reporteUseCase.gananciasMensuales();
        return ResponseEntity.ok(ApiResponse.success(response, "Ganancias mensuales obtenidas"));
    }
}
