package com.prestapp.infrastructure.external;

import com.prestapp.application.service.RecordatorioMail;
import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.repository.CuotaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Recordatorios de las cuotas que vencen mañana, para el prestamista del contexto (lo llama
 * {@link JobsPorPrestamista} dentro de {@code PorCadaPrestamista}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecordatoriosDelPrestamista {

    private final CuotaRepository cuotaRepository;
    private final EmailService emailService;
    private final RecordatorioMail recordatorioMail;

    /**
     * @param manana fecha de vencimiento de las cuotas a recordar ("mañana" del prestamista)
     * @return cantidad de mails enviados
     */
    @Transactional(readOnly = true)
    public int enviar(LocalDate manana) {
        List<Cuota> cuotasProximas = cuotaRepository.findByFechaVencimientoAndEstado(manana, EstadoCuota.PENDIENTE);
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
            if (emailService.sendEmail(email, recordatorioMail.asunto(), recordatorioMail.cuerpo(cuota))) {
                enviados++;
            } else {
                log.error("Falla de envío - Cliente: {}, Cuota: {}, Canal: email",
                        prestamo.getCliente().getId(), cuota.getId());
                fallidos++;
            }
        }
        log.info("Recordatorios: {} enviados, {} fallidos", enviados, fallidos);
        return enviados;
    }
}
