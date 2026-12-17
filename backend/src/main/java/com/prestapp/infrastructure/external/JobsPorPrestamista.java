package com.prestapp.infrastructure.external;

import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.infrastructure.tenant.PorCadaPrestamista;
import com.prestapp.infrastructure.tenant.PorCadaPrestamista.Resultado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.function.Predicate;

/**
 * Los procesos diarios, prestamista por prestamista (cada uno con su "hoy"). {@link NotificationScheduler} los
 * programa con ShedLock; los tests los llaman directo.
 */
@Component
@RequiredArgsConstructor
public class JobsPorPrestamista {

    /** Hora local (de cada prestamista) a la que salen los recordatorios. */
    public static final int HORA_RECORDATORIOS = 8;

    private final PorCadaPrestamista porCadaPrestamista;
    private final MoraUseCase moraUseCase;
    private final RecordatoriosDelPrestamista recordatorios;
    private final Clock clock;

    /**
     * Marca en mora las cuotas vencidas de todos los prestamistas activos. Es idempotente: se puede correr cada hora,
     * y cada prestamista toma su "hoy" apenas cambia el día en su zona.
     *
     * @return resultado de la pasada
     */
    public Resultado detectarMora() {
        return porCadaPrestamista.ejecutar("Mora", todos -> true,
                prestamista -> moraUseCase.actualizarMora(LocalDate.now(clock)));
    }

    /**
     * Manda los recordatorios de las cuotas que vencen mañana a los prestamistas activos a los que les toca.
     *
     * @param leToca si le toca a cada prestamista (se evalúa en su zona horaria)
     * @return resultado de la pasada
     */
    public Resultado enviarRecordatorios(Predicate<Prestamista> leToca) {
        return porCadaPrestamista.ejecutar("Recordatorios", leToca,
                prestamista -> recordatorios.enviar(LocalDate.now(clock).plusDays(1)));
    }

    /**
     * @return si en la zona del prestamista vigente son las {@value #HORA_RECORDATORIOS} (para el job horario)
     */
    public Predicate<Prestamista> sonLasOchoEnSuZona() {
        return prestamista -> LocalTime.now(clock).getHour() == HORA_RECORDATORIOS;
    }
}
