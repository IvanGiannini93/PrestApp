package com.prestapp.infrastructure.tenant;

import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Recorre los prestamistas ACTIVOS (los suspendidos no se procesan) y ejecuta una tarea para cada uno dentro de su
 * contexto ({@link ContextoPrestamista#de}): Hibernate, RLS y el reloj ("hoy" en su zona) quedan en ese prestamista.
 * <p>
 * Cada tarea abre su propia transacción (un use case {@code @Transactional}): por eso esto no se llama dentro de una
 * transacción abierta. El error de un prestamista se loguea y no corta a los demás. Mientras procesa, el MDC
 * {@value #MDC_PRESTAMISTA} lleva el prestamista, que el patrón de log agrega a cada línea.
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PorCadaPrestamista {

    /** Clave del MDC con el prestamista en proceso (con el formato que se agrega a la línea de log). */
    public static final String MDC_PRESTAMISTA = "prestamista";

    private final PrestamistaRepository prestamistaRepository;

    /**
     * Resultado de una pasada.
     *
     * @param procesados prestamistas en los que la tarea terminó bien
     * @param fallidos   prestamistas en los que la tarea falló
     */
    public record Resultado(int procesados, int fallidos) {
    }

    /**
     * @param tarea  nombre de la tarea, para el log
     * @param leToca si le toca a cada prestamista ahora (se evalúa dentro de su contexto: el reloj está en su zona)
     * @param accion lo que se hace con cada prestamista al que le toca
     * @return cuántos se procesaron y cuántos fallaron
     */
    public Resultado ejecutar(String tarea, Predicate<Prestamista> leToca, Consumer<Prestamista> accion) {
        int procesados = 0;
        int fallidos = 0;
        for (Prestamista prestamista : activos()) {
            try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.de(prestamista.getId());
                 MDC.MDCCloseable mdc = MDC.putCloseable(MDC_PRESTAMISTA,
                         " [prestamista=" + prestamista.getSlug() + "]")) {
                if (!leToca.test(prestamista)) {
                    continue;
                }
                accion.accept(prestamista);
                procesados++;
            } catch (RuntimeException e) {
                fallidos++;
                log.error("{}: falló para el prestamista {} (id {})", tarea, prestamista.getSlug(),
                        prestamista.getId(), e);
            }
        }
        log.info("{}: {} prestamistas procesados, {} con error", tarea, procesados, fallidos);
        return new Resultado(procesados, fallidos);
    }

    private List<Prestamista> activos() {
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.plataforma()) {
            return prestamistaRepository.findAll().stream()
                    .filter(prestamista -> prestamista.getEstado() == EstadoPrestamista.ACTIVO)
                    .toList();
        }
    }
}
