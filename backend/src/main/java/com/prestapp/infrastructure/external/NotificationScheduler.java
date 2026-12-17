package com.prestapp.infrastructure.external;

import com.prestapp.application.tenant.OperacionDePlataforma;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Programa los procesos diarios ({@link JobsPorPrestamista}), prestamista por prestamista.
 * <p>
 * Los dos jobs corren cada hora porque cada prestamista tiene su zona horaria:
 * <ul>
 *   <li>Mora (minuto 1 de cada hora): marca las cuotas vencidas como EN_MORA en todos los prestamistas activos. Es
 *       idempotente, así que cada uno toma su "hoy" apenas cambia el día en su zona.</li>
 *   <li>Recordatorios (en punto): a los prestamistas activos en cuya zona son las
 *       {@value JobsPorPrestamista#HORA_RECORDATORIOS}.</li>
 * </ul>
 * ShedLock evita que dos instancias corran el mismo job a la vez. No llevan {@code @Transactional}: cada prestamista
 * se procesa en su propia transacción.
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final JobsPorPrestamista jobs;

    /**
     * Detección de mora de todos los prestamistas activos.
     */
    @OperacionDePlataforma
    @Scheduled(cron = "0 1 * * * *")
    @SchedulerLock(name = "detectarMora", lockAtLeastFor = "PT1M", lockAtMostFor = "PT50M")
    public void detectarMora() {
        log.info("Iniciando job de detección de mora...");
        jobs.detectarMora();
    }

    /**
     * Recordatorios de vencimiento de los prestamistas activos en cuya zona son las 8.
     */
    @OperacionDePlataforma
    @Scheduled(cron = "0 0 * * * *")
    @SchedulerLock(name = "enviarRecordatorios", lockAtLeastFor = "PT5M", lockAtMostFor = "PT50M")
    public void enviarRecordatorios() {
        log.info("Iniciando job de recordatorios de vencimiento...");
        jobs.enviarRecordatorios(jobs.sonLasOchoEnSuZona());
    }
}
