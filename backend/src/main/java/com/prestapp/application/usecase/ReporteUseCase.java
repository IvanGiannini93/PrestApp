package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.ProximaCuotaResponse;
import com.prestapp.application.dto.response.ReporteCobranzaResponse;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Pago;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PagoRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Caso de uso para generación de reportes de cobranza.
 * <p>
 * Categoriza las cuotas de préstamos activos en pagadas, pendientes
 * y vencidas, calculando totales por categoría.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
public class ReporteUseCase {

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private final CuotaRepository cuotaRepository;
    private final PrestamoRepository prestamoRepository;
    private final PagoRepository pagoRepository;

    /**
     * Genera el reporte de cobranza con totales por categoría.
     * <p>
     * Clasifica las cuotas usando la fecha actual como referencia:
     * - Pagadas: cuotas con estado PAGADA
     * - Vencidas: cuotas con fecha de vencimiento pasada y sin pago
     * - Pendientes: cuotas sin pago y con fecha de vencimiento futura
     * </p>
     *
     * @return DTO con el reporte de cobranza
     */
    @Transactional(readOnly = true)
    public ReporteCobranzaResponse generarReporte() {
        List<Cuota> todasLasCuotas = cuotaRepository.findAllByPrestamoEstadoActivo();
        LocalDate hoy = LocalDate.now(ZONA);

        List<Cuota> pagadas = todasLasCuotas.stream()
                .filter(c -> c.getEstado() == EstadoCuota.PAGADA)
                .toList();

        List<Cuota> vencidas = todasLasCuotas.stream()
                .filter(c -> c.getEstado() != EstadoCuota.PAGADA
                        && c.getFechaVencimiento().isBefore(hoy))
                .toList();

        List<Cuota> pendientes = todasLasCuotas.stream()
                .filter(c -> c.getEstado() != EstadoCuota.PAGADA
                        && !c.getFechaVencimiento().isBefore(hoy))
                .toList();

        BigDecimal montoPagadas = sumarMontos(pagadas);
        BigDecimal montoVencidas = sumarMontos(vencidas);
        BigDecimal montoPendientes = sumarMontos(pendientes);

        return ReporteCobranzaResponse.builder()
                .cantidadPagadas(pagadas.size())
                .montoPagadas(montoPagadas)
                .cantidadVencidas(vencidas.size())
                .montoVencidas(montoVencidas)
                .cantidadPendientes(pendientes.size())
                .montoPendientes(montoPendientes)
                .montoTotal(montoPagadas.add(montoVencidas).add(montoPendientes))
                .build();
    }

    /**
     * Suma los montos de una lista de cuotas.
     *
     * @param cuotas lista de cuotas
     * @return suma total de montos
     */
    private BigDecimal sumarMontos(List<Cuota> cuotas) {
        return cuotas.stream()
                .map(Cuota::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Obtiene las próximas N cuotas a cobrar (pendientes, ordenadas por fecha).
     *
     * @param limit cantidad máxima de cuotas a devolver
     * @return lista de próximas cuotas con datos del cliente
     */
    @Transactional(readOnly = true)
    public List<ProximaCuotaResponse> proximasCuotas(int limit) {
        List<Cuota> todasLasCuotas = cuotaRepository.findAllByPrestamoEstadoActivo();
        LocalDate hoy = LocalDate.now(ZONA);

        return todasLasCuotas.stream()
                .filter(c -> c.getEstado() != EstadoCuota.PAGADA)
                .filter(c -> !c.getFechaVencimiento().isBefore(hoy))
                .sorted(Comparator.comparing(Cuota::getFechaVencimiento))
                .limit(limit)
                .map(this::toProximaCuotaResponse)
                .toList();
    }

    /**
     * Convierte una cuota a DTO de próxima cuota con datos del cliente.
     */
    private ProximaCuotaResponse toProximaCuotaResponse(Cuota cuota) {
        return ProximaCuotaResponse.builder()
                .cuotaId(cuota.getId())
                .clienteNombre(cuota.getPrestamo().getCliente().getRazonSocial())
                .clienteDocumento(cuota.getPrestamo().getCliente().getDocumento())
                .numeroCuota(cuota.getNumeroCuota())
                .monto(cuota.getMonto())
                .fechaVencimiento(cuota.getFechaVencimiento())
                .estado(cuota.getEstado().name())
                .frecuencia(cuota.getPrestamo().getFrecuencia().name())
                .totalCuotas(cuota.getPrestamo().getPlazo())
                .build();
    }

    /**
     * Obtiene contadores de préstamos agrupados por estado.
     *
     * @return mapa con estado -> cantidad
     */
    @Transactional(readOnly = true)
    public Map<String, Long> contadoresPorEstado() {
        Map<String, Long> contadores = new LinkedHashMap<>();
        for (EstadoPrestamo estado : EstadoPrestamo.values()) {
            long count = prestamoRepository.findAllByEstado(estado).size();
            contadores.put(estado.name(), count);
        }
        return contadores;
    }

    /**
     * Obtiene datos de cobros agrupados por semana (últimas 8 semanas).
     *
     * @return lista de cobros por semana con cobrado, esperado y acumulado
     */
    @Transactional(readOnly = true)
    public List<com.prestapp.application.dto.response.CobroSemanalResponse> cobrosSemanal(int weeks) {
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate inicio = hoy.minusWeeks(weeks - 1);
        LocalDate fin = inicio.plusWeeks(weeks).minusDays(1);

        // Cobrado = pagos vigentes; esperado = cuotas que vencen en la semana. Préstamos en cualquier estado
        // (un préstamo completado o cancelado no borra lo que se cobró).
        List<Pago> pagos = pagoRepository.findVigentesEntre(inicio, fin);
        List<Cuota> cuotas = cuotaRepository.findByFechaVencimientoBetweenAndEstadoNot(inicio, fin, EstadoCuota.CANCELADA);

        List<com.prestapp.application.dto.response.CobroSemanalResponse> resultado = new java.util.ArrayList<>();
        BigDecimal acumulado = BigDecimal.ZERO;

        for (int i = 0; i < weeks; i++) {
            LocalDate semanaInicio = inicio.plusWeeks(i);
            LocalDate semanaFin = semanaInicio.plusDays(6);

            final LocalDate si = semanaInicio;
            final LocalDate sf = semanaFin;

            BigDecimal cobrado = pagos.stream()
                    .filter(p -> !p.getFechaPago().isBefore(si) && !p.getFechaPago().isAfter(sf))
                    .map(Pago::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal esperado = cuotas.stream()
                    .filter(c -> !c.getFechaVencimiento().isBefore(si)
                            && !c.getFechaVencimiento().isAfter(sf))
                    .map(Cuota::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            acumulado = acumulado.add(cobrado);

            String label = String.format("Sem %d", i + 1);
            resultado.add(com.prestapp.application.dto.response.CobroSemanalResponse.builder()
                    .semana(label)
                    .cobrado(cobrado)
                    .esperado(esperado)
                    .acumulado(acumulado)
                    .build());
        }

        return resultado;
    }

    /**
     * Obtiene ganancias mensuales (bruto y neto) de los últimos 6 meses.
     *
     * @return lista de ganancias por mes
     */
    @Transactional(readOnly = true)
    public List<com.prestapp.application.dto.response.GananciaMensualResponse> gananciasMensuales() {
        String[] mesesNombres = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDate desde = hoy.minusMonths(5).withDayOfMonth(1);

        // Ingresos = pagos vigentes, de préstamos en cualquier estado: completar un préstamo no cambia meses pasados.
        List<Pago> pagos = pagoRepository.findVigentesEntre(desde, hoy.withDayOfMonth(hoy.lengthOfMonth()));

        List<com.prestapp.application.dto.response.GananciaMensualResponse> result = new java.util.ArrayList<>();

        for (int i = 5; i >= 0; i--) {
            LocalDate mes = hoy.minusMonths(i);
            int mesNum = mes.getMonthValue();
            int anio = mes.getYear();

            BigDecimal bruto = BigDecimal.ZERO;
            BigDecimal neto = BigDecimal.ZERO;

            for (Pago pago : pagos) {
                if (pago.getFechaPago().getMonthValue() == mesNum && pago.getFechaPago().getYear() == anio) {
                    bruto = bruto.add(pago.getMonto());
                    BigDecimal tasa = pago.getCuota().getPrestamo().getTasaInteres();
                    BigDecimal proporcionInteres = tasa.divide(
                            tasa.add(BigDecimal.valueOf(100)), 10, java.math.RoundingMode.HALF_UP);
                    neto = neto.add(pago.getMonto().multiply(proporcionInteres)
                            .setScale(2, java.math.RoundingMode.HALF_UP));
                }
            }

            result.add(com.prestapp.application.dto.response.GananciaMensualResponse.builder()
                    .mes(mesesNombres[mesNum - 1])
                    .bruto(bruto)
                    .neto(neto)
                    .build());
        }

        return result;
    }
}
