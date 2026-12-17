package com.prestapp.infrastructure.config;

import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.application.usecase.MoraUseCase;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Clock;

/**
 * Inicializador que asegura un usuario admin sin contraseña por defecto
 * y recalcula estados de préstamos al arrancar.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PrestamistaRepository prestamistaRepository;
    private final MoraUseCase moraUseCase;
    private final ConfiguracionPrestamistas configuraciones;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    static final String ADMIN_USERNAME = "admin";

    /** Hash que inserta la migración V5 para el admin inicial. */
    static final String HASH_ADMIN_MIGRACION_V5 = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    /**
     * Contraseña que versiones anteriores fijaban en cada arranque. Solo se usa para
     * detectar un admin que todavía la tiene y reemplazarla; nunca se asigna.
     */
    private static final String CONTRASENA_INSEGURA_HEREDADA = "admin123";

    /** Contraseña inicial del admin ({@code ADMIN_INITIAL_PASSWORD}); vacía si no se configuró. */
    @Value("${app.admin.initial-password:}")
    private String contrasenaInicialAdmin;

    @Override
    public void run(String... args) {
        // Al arrancar no hay usuario: el admin, la configuración y la mora se revisan en todos los prestamistas.
        try (ContextoPrestamista.Ambito ambito = ContextoPrestamista.plataforma()) {
            asegurarAdmin();
            configuraciones.completarFaltantes();
            recalcularEstadosPrestamos();
        }
    }

    /**
     * Garantiza que exista un admin sin una contraseña conocida públicamente.
     * <ul>
     *   <li>Si no existe, lo crea con {@code app.admin.initial-password}; si no está configurada, no lo crea.</li>
     *   <li>Si existe con una contraseña por defecto conocida (la de V5 o la heredada), la reemplaza por
     *       {@code app.admin.initial-password}; si no está configurada, solo advierte en el log.</li>
     *   <li>Si existe con cualquier otra contraseña, no la toca.</li>
     * </ul>
     */
    public void asegurarAdmin() {
        boolean hayContrasenaInicial = contrasenaInicialAdmin != null && !contrasenaInicialAdmin.isBlank();
        long prestamistaInicial = prestamistaRepository.findBySlug(Prestamista.SLUG_INICIAL)
                .orElseThrow(() -> new IllegalStateException("No existe el prestamista inicial (lo crea la migración V20)"))
                .getId();

        usuarioRepository.findByPrestamistaIdAndUsername(prestamistaInicial, ADMIN_USERNAME).ifPresentOrElse(
                admin -> {
                    if (!tieneContrasenaPorDefecto(admin)) {
                        return;
                    }
                    if (hayContrasenaInicial) {
                        admin.cambiarPassword(passwordEncoder.encode(contrasenaInicialAdmin));
                        usuarioRepository.save(admin);
                        log.warn("El admin tenía una contraseña por defecto conocida: se reemplazó por ADMIN_INITIAL_PASSWORD");
                    } else {
                        log.error("El admin tiene una contraseña por defecto conocida. "
                                + "Definí ADMIN_INITIAL_PASSWORD o cambiala desde la app antes de exponerla.");
                    }
                },
                () -> {
                    if (!hayContrasenaInicial) {
                        log.error("No existe el usuario admin y ADMIN_INITIAL_PASSWORD no está definida: no se crea");
                        return;
                    }
                    Usuario admin = Usuario.builder()
                            .prestamistaId(prestamistaInicial)
                            .username(ADMIN_USERNAME)
                            .password(passwordEncoder.encode(contrasenaInicialAdmin))
                            .rol(Rol.ADMIN)
                            .build();
                    usuarioRepository.save(admin);
                    log.info("Usuario admin creado con ADMIN_INITIAL_PASSWORD");
                }
        );
    }

    private boolean tieneContrasenaPorDefecto(Usuario admin) {
        return HASH_ADMIN_MIGRACION_V5.equals(admin.getPassword())
                || passwordEncoder.matches(CONTRASENA_INSEGURA_HEREDADA, admin.getPassword());
    }

    /**
     * Recalcula el estado de todos los préstamos activos y en mora
     * para corregir inconsistencias previas.
     */
    private void recalcularEstadosPrestamos() {
        moraUseCase.actualizarMora(LocalDate.now(clock));
    }
}
