package com.prestapp.infrastructure.config;

import com.prestapp.domain.model.Cuota;
import com.prestapp.domain.model.Prestamo;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.EstadoCuota;
import com.prestapp.domain.model.enums.EstadoPrestamo;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.CuotaRepository;
import com.prestapp.domain.repository.PrestamoRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Inicializador que asegura un usuario admin sin contraseña por defecto
 * y recalcula estados de préstamos al arrancar.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PrestamoRepository prestamoRepository;
    private final CuotaRepository cuotaRepository;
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
        asegurarAdmin();
        recalcularEstadosPrestamos();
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

        usuarioRepository.findByUsername(ADMIN_USERNAME).ifPresentOrElse(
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
        LocalDate hoy = LocalDate.now(java.time.ZoneId.of("America/Argentina/Buenos_Aires"));

        // Primero: marcar cuotas vencidas como EN_MORA
        List<Cuota> cuotasVencidas = cuotaRepository.findByFechaVencimientoBeforeAndEstado(hoy, EstadoCuota.PENDIENTE);
        if (!cuotasVencidas.isEmpty()) {
            for (Cuota cuota : cuotasVencidas) {
                cuota.setEstado(EstadoCuota.EN_MORA);
            }
            cuotaRepository.saveAll(cuotasVencidas);
            log.info("Se marcaron {} cuotas como EN_MORA al arrancar", cuotasVencidas.size());
        }

        // Segundo: recalcular estado de préstamos
        List<Prestamo> prestamos = prestamoRepository.findAllByEstado(EstadoPrestamo.EN_MORA);
        prestamos.addAll(prestamoRepository.findAllByEstado(EstadoPrestamo.ACTIVO));

        int corregidos = 0;
        for (Prestamo prestamo : prestamos) {
            List<Cuota> cuotas = cuotaRepository.findByPrestamoId(prestamo.getId());

            boolean todasPagadas = cuotas.stream()
                    .allMatch(c -> c.getEstado() == EstadoCuota.PAGADA);
            boolean hayEnMora = cuotas.stream()
                    .anyMatch(c -> c.getEstado() == EstadoCuota.EN_MORA);

            EstadoPrestamo estadoCorrecto;
            if (todasPagadas) {
                estadoCorrecto = EstadoPrestamo.COMPLETADO;
            } else if (hayEnMora) {
                estadoCorrecto = EstadoPrestamo.EN_MORA;
            } else {
                estadoCorrecto = EstadoPrestamo.ACTIVO;
            }

            if (prestamo.getEstado() != estadoCorrecto) {
                log.info("Corrigiendo préstamo #{}: {} -> {}", prestamo.getId(), prestamo.getEstado(), estadoCorrecto);
                prestamo.setEstado(estadoCorrecto);
                prestamoRepository.save(prestamo);
                corregidos++;
            }
        }

        if (corregidos > 0) {
            log.info("Se corrigieron {} préstamos con estado inconsistente", corregidos);
        }
    }
}
