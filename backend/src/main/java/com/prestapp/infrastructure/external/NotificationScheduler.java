package com.prestapp.infrastructure.external;

import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.application.service.RecordatorioMail;
import com.prestapp.application.usecase.MoraUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Scheduler para tareas programadas del sistema.
 * <p>
 * Ejecuta dos jobs diarios:
 * <ul>
 *   <li>Detección de mora: marca cuotas vencidas como EN_MORA (00:01)</li>
 *   <li>Recordatorios: envía notificaciones de vencimiento próximo (08:00)</li>
 * </ul>
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {


    private final CuotaRepository cuotaRepository;
    private final MoraUseCase moraUseCase;
    private final EmailService emailService;
    private final RecordatorioMail recordatorioMail;
    private final Clock clock;

    /**
     * Job de detección de mora.
     * <p>
     * Se ejecuta diariamente a las 00:01. Busca cuotas pendientes
     * cuya fecha de vencimiento ya pasó y las marca como EN_MORA.
     * Actualiza el estado del préstamo correspondiente.
     * </p>
     */
    @OperacionDePlataforma
    @Scheduled(cron = "0 1 0 * * *")
    @SchedulerLock(name = "detectarMora", lockAtLeastFor = "PT1M", lockAtMostFor = "PT30M")
    public void detectarMora() {
        log.info("Iniciando job de detección de mora...");
        moraUseCase.actualizarMora(LocalDate.now(clock));
    }

    /**
     * Job de recordatorios de vencimiento.
     * <p>
     * Se ejecuta diariamente a las 08:00. Busca cuotas pendientes
     * que vencen mañana y envía un email de recordatorio al cliente.
     * Registra las fallas de envío en los logs.
     * </p>
     */
    @OperacionDePlataforma
    @Scheduled(cron = "0 0 8 * * *")
    @SchedulerLock(name = "enviarRecordatorios", lockAtLeastFor = "PT5M", lockAtMostFor = "PT1H")
    @Transactional(readOnly = true)
    public void enviarRecordatorios() {
        log.info("Iniciando job de recordatorios de vencimiento...");
        LocalDate manana = LocalDate.now(clock).plusDays(1);

        List<Cuota> cuotasProximas = cuotaRepository.findByFechaVencimientoAndEstado(
                manana, EstadoCuota.PENDIENTE);

        if (cuotasProximas.isEmpty()) {
            log.info("No hay cuotas con vencimiento mañana");
            return;
        }

        int enviados = 0;
        int fallidos = 0;

        for (Cuota cuota : cuotasProximas) {
            Prestamo prestamo = cuota.getPrestamo();
            String email = prestamo.getCliente().getEmail();

            if (email == null || email.isBlank()) {
                log.warn("Cliente {} sin email válido. Cuota #{} no notificada",
                        prestamo.getCliente().getId(), cuota.getId());
                fallidos++;
                continue;
            }

            boolean sent = emailService.sendEmail(email, recordatorioMail.asunto(), recordatorioMail.cuerpo(cuota));
            if (sent) {
                enviados++;
            } else {
                log.error("Falla de envío - Cliente: {}, Cuota: {}, Canal: email",
                        prestamo.getCliente().getId(), cuota.getId());
                fallidos++;
            }
        }

        log.info("Job de recordatorios completado: {} enviados, {} fallidos", enviados, fallidos);
    }

}
