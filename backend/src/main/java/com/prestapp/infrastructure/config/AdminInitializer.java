package com.prestapp.infrastructure.config;

import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.infrastructure.external.JobsPorPrestamista;
import com.prestapp.infrastructure.tenant.ContextoPrestamista;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Al arrancar: crea el superadmin si falta, protege al admin heredado del prestamista inicial de una contraseña
 * conocida, completa la configuración de los prestamistas y recalcula la mora.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PrestamistaRepository prestamistaRepository;
    private final JobsPorPrestamista jobs;
    private final ConfiguracionPrestamistas configuraciones;
    private final PasswordEncoder passwordEncoder;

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
            asegurarSuperadmin();
            asegurarAdmin();
            configuraciones.completarFaltantes();
            recalcularEstadosPrestamos();
        }
    }

    /**
     * Crea el superadmin (usuario {@value #ADMIN_USERNAME}, sin prestamista) con {@code app.admin.initial-password}
     * si todavía no existe. Si existe, no lo toca; sin la variable, no lo crea y lo avisa en el log.
     */
    public void asegurarSuperadmin() {
        if (usuarioRepository.findSuperadmin(ADMIN_USERNAME).isPresent()) {
            return;
        }
        if (contrasenaInicialAdmin == null || contrasenaInicialAdmin.isBlank()) {
            log.error("No existe el superadmin y ADMIN_INITIAL_PASSWORD no está definida: no se crea");
            return;
        }
        usuarioRepository.crearSuperadmin(ADMIN_USERNAME, passwordEncoder.encode(contrasenaInicialAdmin));
        log.info("Superadmin creado con ADMIN_INITIAL_PASSWORD");
    }

    /**
     * Protege al admin del prestamista {@code inicial} (el de V5, que existe en toda base): si tiene una contraseña
     * conocida públicamente, la reemplaza. Ya no lo crea: el usuario de arranque es el superadmin.
     * <ul>
     *   <li>Si no existe, no hace nada.</li>
     *   <li>Si existe con una contraseña por defecto conocida (la de V5 o la heredada), la reemplaza por
     *       {@code app.admin.initial-password}; si no está configurada, solo advierte en el log.</li>
     *   <li>Si existe con cualquier otra contraseña, no la toca.</li>
     * </ul>
     */
    public void asegurarAdmin() {
        boolean hayContrasenaInicial = contrasenaInicialAdmin != null && !contrasenaInicialAdmin.isBlank();
        Long prestamistaInicial = prestamistaRepository.findBySlug(Prestamista.SLUG_INICIAL)
                .map(Prestamista::getId)
                .orElse(null);
        if (prestamistaInicial == null) {
            return;
        }

        usuarioRepository.findByPrestamistaIdAndUsername(prestamistaInicial, ADMIN_USERNAME).ifPresent(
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
                }
        );
    }

    private boolean tieneContrasenaPorDefecto(Usuario admin) {
        return HASH_ADMIN_MIGRACION_V5.equals(admin.getPassword())
                || passwordEncoder.matches(CONTRASENA_INSEGURA_HEREDADA, admin.getPassword());
    }

    /**
     * Marca la mora y recalcula el estado de los préstamos de cada prestamista activo (con su "hoy"), para corregir
     * inconsistencias previas.
     */
    private void recalcularEstadosPrestamos() {
        jobs.detectarMora();
    }
}
