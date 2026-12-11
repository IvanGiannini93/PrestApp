package com.prestapp.application.usecase;

import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Registra los intentos fallidos de login y bloquea la cuenta al llegar al máximo.
 * <p>
 * Corre en su propia transacción ({@code REQUIRES_NEW}): el login rechazado lanza una
 * excepción que hace rollback de la transacción del login, y el contador tiene que
 * quedar guardado igual.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    @Value("${app.security.max-failed-attempts}")
    private int maxFailedAttempts;

    @Value("${app.security.lock-duration-minutes}")
    private int lockDurationMinutes;

    /**
     * Suma un intento fallido al usuario y lo bloquea si alcanzó el máximo.
     * Si había un bloqueo ya vencido, el conteo empieza de nuevo.
     *
     * @param usuarioId id del usuario que falló el login
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarIntentoFallido(Long usuarioId) {
        usuarioRepository.findById(usuarioId).ifPresent(usuario -> {
            LocalDateTime ahora = LocalDateTime.now(clock);
            if (bloqueoVencido(usuario, ahora)) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(null);
            }

            int intentos = usuario.getIntentosFallidos() + 1;
            usuario.setIntentosFallidos(intentos);
            if (intentos >= maxFailedAttempts) {
                usuario.setBloqueadoHasta(ahora.plusMinutes(lockDurationMinutes));
            }
            usuarioRepository.save(usuario);
        });
    }

    private boolean bloqueoVencido(Usuario usuario, LocalDateTime ahora) {
        return usuario.getBloqueadoHasta() != null && !ahora.isBefore(usuario.getBloqueadoHasta());
    }
}
