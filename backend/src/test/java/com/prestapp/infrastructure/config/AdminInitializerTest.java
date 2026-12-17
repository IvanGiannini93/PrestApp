package com.prestapp.infrastructure.config;

import com.prestapp.TestDatos;
import com.prestapp.IntegrationTest;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica que el arranque nunca deja ni impone una contraseña conocida al admin.
 * En el perfil {@code test}, {@code app.admin.initial-password} vale {@code test-admin-pass}.
 */
@IntegrationTest
class AdminInitializerTest {

    @Autowired
    private AdminInitializer adminInitializer;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void reemplazaElHashPorDefectoDeLaMigracion() {
        Usuario admin = admin();
        admin.setPassword(AdminInitializer.HASH_ADMIN_MIGRACION_V5);
        usuarioRepository.save(admin);

        adminInitializer.asegurarAdmin();

        String hash = admin().getPassword();
        assertThat(hash).isNotEqualTo(AdminInitializer.HASH_ADMIN_MIGRACION_V5);
        assertThat(passwordEncoder.matches("test-admin-pass", hash)).isTrue();
    }

    @Test
    void noPisaUnaContrasenaElegidaPorElAdmin() {
        Usuario admin = admin();
        admin.setPassword(passwordEncoder.encode("una-contrasena-elegida"));
        usuarioRepository.save(admin);

        adminInitializer.asegurarAdmin();

        assertThat(passwordEncoder.matches("una-contrasena-elegida", admin().getPassword())).isTrue();
    }

    @Test
    void reemplazaLaContrasenaHeredadaAdmin123() {
        Usuario admin = admin();
        admin.setPassword(passwordEncoder.encode("admin123"));
        usuarioRepository.save(admin);

        adminInitializer.asegurarAdmin();

        String hash = admin().getPassword();
        assertThat(passwordEncoder.matches("admin123", hash)).isFalse();
        assertThat(passwordEncoder.matches("test-admin-pass", hash)).isTrue();
    }

    private Usuario admin() {
        return usuarioRepository.findByPrestamistaIdAndUsername(TestDatos.PRESTAMISTA_INICIAL, AdminInitializer.ADMIN_USERNAME).orElseThrow();
    }
}
