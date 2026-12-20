package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.AtrasadasResponse;
import com.prestapp.application.dto.response.CobroSemanalResponse;
import com.prestapp.application.dto.response.GananciaMensualResponse;
import com.prestapp.application.dto.response.PrestamoAtrasadoResponse;
import com.prestapp.application.dto.response.ProximaCuotaResponse;
import com.prestapp.application.mapper.ClienteMapper;
import com.prestapp.application.dto.response.ReporteCobranzaResponse;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.repository.AtrasoDePrestamo;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.ReporteRepository;
import com.prestapp.domain.repository.ReporteRepository.IngresoMensual;
import com.prestapp.domain.repository.ReporteRepository.ResumenCobranza;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reportes del dashboard. Los totales se calculan en la base ({@link ReporteRepository}); acá solo se arman
 * los períodos y las respuestas.
 */
@Service
@RequiredArgsConstructor
public class ReporteUseCase {

    private static final String[] MESES = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
    private static final int MESES_GANANCIAS = 6;
    private static final int MAXIMO_PROXIMAS = 50;
    private static final int MAXIMO_SEMANAS = 52;

    private final CuotaRepository cuotaRepository;
    private final ReporteRepository reporteRepository;
    private final Clock clock;
    private final CurrentUser currentUser;

    /**
     * Reporte de cobranza de los préstamos vigentes (activos o en mora), con la fecha de hoy como referencia:
     * pagadas, vencidas (impagas con vencimiento pasado) y pendientes (impagas que vencen desde hoy).
     *
     * @return cantidades y montos por categoría
     */
    @Transactional(readOnly = true)
    public ReporteCobranzaResponse generarReporte() {
        ResumenCobranza resumen = reporteRepository.resumenCobranza(currentUser.prestamistaRequerido(), LocalDate.now(clock));
        return ReporteCobranzaResponse.builder()
                .cantidadPagadas((int) resumen.pagadas().cantidad())
                .montoPagadas(resumen.pagadas().monto())
                .cantidadVencidas((int) resumen.vencidas().cantidad())
                .montoVencidas(resumen.vencidas().monto())
                .cantidadPendientes((int) resumen.pendientes().cantidad())
                .montoPendientes(resumen.pendientes().monto())
                .montoTotal(resumen.pagadas().monto().add(resumen.vencidas().monto()).add(resumen.pendientes().monto()))
                .build();
    }

    /**
     * Próximas cuotas a cobrar: impagas, de préstamos vigentes, que vencen desde hoy.
     *
     * @param limit cantidad máxima (entre 1 y {@value #MAXIMO_PROXIMAS})
     * @return cuotas ordenadas por fecha de vencimiento, con datos del cliente
     */
    @Transactional(readOnly = true)
    public List<ProximaCuotaResponse> proximasCuotas(int limit) {
        return cuotaRepository.findProximasAVencer(LocalDate.now(clock),
                        PageRequest.of(0, Math.clamp(limit, 1, MAXIMO_PROXIMAS))).stream()
                .map(this::toProximaCuotaResponse)
                .toList();
    }

    /**
     * Préstamos atrasados, de a páginas (dos consultas por página, sin importar el tamaño de la cartera), con el total
     * atrasado de toda la cartera.
     *
     * @param pagina página pedida (ya acotada)
     * @return el total y la página, el préstamo de la cuota más vieja primero
     */
    @Transactional(readOnly = true)
    public AtrasadasResponse atrasadas(Pageable pagina) {
        Page<AtrasoDePrestamo> atrasos = cuotaRepository.findAtrasos(pagina);
        // La cuota más vieja de cada préstamo de la página (la lista viene por vencimiento: la primera de cada uno).
        List<Long> ids = atrasos.map(AtrasoDePrestamo::prestamoId).getContent();
        Map<Long, Cuota> masVieja = (ids.isEmpty() ? List.<Cuota>of() : cuotaRepository.findEnMoraDePrestamos(ids)).stream()
                .collect(Collectors.toMap(c -> c.getPrestamo().getId(), Function.identity(), (primera, otra) -> primera));
        LocalDate hoy = LocalDate.now(clock);
        // Si una cuota se cobró entre las dos consultas, su préstamo puede quedar sin cuota en mora: se saltea.
        List<PrestamoAtrasadoResponse> filas = atrasos.stream()
                .filter(atraso -> masVieja.containsKey(atraso.prestamoId()))
                .map(atraso -> {
                    Cuota cuota = masVieja.get(atraso.prestamoId());
                    Cliente cliente = cuota.getPrestamo().getCliente();
                    return new PrestamoAtrasadoResponse(atraso.prestamoId(), cliente.getId(),
                            ClienteMapper.nombreCompleto(cliente), cliente.getTelefono(), atraso.cuotas(), atraso.total(),
                            cuota.getId(), cuota.getNumeroCuota(), cuota.getMonto(), cuota.saldo(), cuota.getFechaVencimiento(),
                            ChronoUnit.DAYS.between(cuota.getFechaVencimiento(), hoy));
                })
                .toList();
        return new AtrasadasResponse(cuotaRepository.totalEnMora(),
                new PageImpl<>(filas, atrasos.getPageable(), atrasos.getTotalElements()));
    }

    private ProximaCuotaResponse toProximaCuotaResponse(Cuota cuota) {
        Cliente cliente = cuota.getPrestamo().getCliente();
        return ProximaCuotaResponse.builder()
                .cuotaId(cuota.getId())
                .prestamoId(cuota.getPrestamo().getId())
                .clienteId(cliente.getId())
                .clienteNombre(ClienteMapper.nombreCompleto(cliente))
                .clienteDocumento(cliente.getDocumento())
                .clienteTelefono(cliente.getTelefono())
                .numeroCuota(cuota.getNumeroCuota())
                .monto(cuota.getMonto())
                .saldo(cuota.saldo())
                .fechaVencimiento(cuota.getFechaVencimiento())
                .estado(cuota.getEstado().name())
                .frecuencia(cuota.getPrestamo().getFrecuencia().name())
                .totalCuotas(cuota.getPrestamo().getPlazo())
                .build();
    }


    /**
     * Cantidad de préstamos por estado.
     *
     * @return todos los estados, en el orden del enum (0 si no hay préstamos en ese estado)
     */
    @Transactional(readOnly = true)
    public Map<String, Long> contadoresPorEstado() {
        Map<EstadoPrestamo, Long> porEstado = reporteRepository.prestamosPorEstado(currentUser.prestamistaRequerido());
        Map<String, Long> contadores = new LinkedHashMap<>();
        for (EstadoPrestamo estado : EstadoPrestamo.values()) {
            contadores.put(estado.name(), porEstado.getOrDefault(estado, 0L));
        }
        return contadores;
    }

    /**
     * Cobros de las últimas semanas (la última termina dentro de 6 días): cobrado = pagos vigentes;
     * esperado = cuotas no canceladas que vencen en la semana. Préstamos en cualquier estado.
     *
     * @param weeks cantidad de semanas (entre 1 y {@value #MAXIMO_SEMANAS})
     * @return una fila por semana, con el acumulado cobrado
     */
    @Transactional(readOnly = true)
    public List<CobroSemanalResponse> cobrosSemanal(int weeks) {
        long prestamista = currentUser.prestamistaRequerido();
        int semanas = Math.clamp(weeks, 1, MAXIMO_SEMANAS);
        LocalDate inicio = LocalDate.now(clock).minusWeeks(semanas - 1L);
        LocalDate fin = inicio.plusWeeks(semanas).minusDays(1);

        Map<Integer, BigDecimal> cobrado = reporteRepository.cobradoPorSemana(prestamista, inicio, fin);
        Map<Integer, BigDecimal> esperado = reporteRepository.esperadoPorSemana(prestamista, inicio, fin);

        List<CobroSemanalResponse> resultado = new ArrayList<>();
        BigDecimal acumulado = BigDecimal.ZERO;
        for (int i = 0; i < semanas; i++) {
            BigDecimal cobradoSemana = cobrado.getOrDefault(i, BigDecimal.ZERO);
            acumulado = acumulado.add(cobradoSemana);
            resultado.add(CobroSemanalResponse.builder()
                    .semana("Sem " + (i + 1))
                    .cobrado(cobradoSemana)
                    .esperado(esperado.getOrDefault(i, BigDecimal.ZERO))
                    .acumulado(acumulado)
                    .build());
        }
        return resultado;
    }

    /**
     * Ingresos de los últimos 6 meses (incluido el actual): bruto = pagos vigentes; neto = la parte de interés.
     * Préstamos en cualquier estado: completar un préstamo no cambia meses pasados.
     *
     * @return una fila por mes, del más viejo al actual
     */
    @Transactional(readOnly = true)
    public List<GananciaMensualResponse> gananciasMensuales() {
        long prestamista = currentUser.prestamistaRequerido();
        LocalDate mesActual = LocalDate.now(clock).withDayOfMonth(1);
        LocalDate desde = mesActual.minusMonths(MESES_GANANCIAS - 1L);
        LocalDate hasta = mesActual.withDayOfMonth(mesActual.lengthOfMonth());

        Map<LocalDate, IngresoMensual> porMes = reporteRepository.ingresosPorMes(prestamista, desde, hasta);

        List<GananciaMensualResponse> resultado = new ArrayList<>();
        for (LocalDate mes = desde; !mes.isAfter(mesActual); mes = mes.plusMonths(1)) {
            IngresoMensual ingreso = porMes.getOrDefault(mes, IngresoMensual.VACIO);
            resultado.add(GananciaMensualResponse.builder()
                    .mes(MESES[mes.getMonthValue() - 1])
                    .bruto(ingreso.bruto())
                    .neto(ingreso.neto())
                    .build());
        }
        return resultado;
    }
}
