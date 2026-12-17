package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.CrearPrestamistaRequest;
import com.prestapp.application.dto.response.PrestamistaPlataformaResponse;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.DuplicateResourceException;
import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.application.service.GeneradorContrasenas;
import com.prestapp.application.service.MailsDelPrestamista;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.MetricasPlataformaRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Alta de un prestamista: el prestamista, su configuración por defecto y su admin, que recibe por mail una
 * contraseña temporal. Hoy la usa el SUPERADMIN; un registro propio, a futuro, reutilizaría este caso de uso.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CrearPrestamistaUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionPrestamistas configuraciones;
    private final MetricasPlataformaRepository metricas;
    private final GeneradorContrasenas generadorContrasenas;
    private final PasswordEncoder passwordEncoder;
    private final MailsDelPrestamista mails;
    private final EnvioMail envioMail;

    /**
     * Crea el prestamista. El mail de bienvenida sale después del commit: si el alta falla, no se manda.
     *
     * @param request nombre, slug y mail del admin
     * @return el prestamista creado, con sus métricas (en cero)
     * @throws BusinessException          si el slug está reservado
     * @throws DuplicateResourceException si ya hay un prestamista con ese slug
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse crear(CrearPrestamistaRequest request) {
        String slug = request.getSlug().trim().toLowerCase(Locale.ROOT);
        if (Prestamista.SLUGS_RESERVADOS.contains(slug)) {
            throw new BusinessException("El slug '" + slug + "' está reservado: elegí otro");
        }
        if (prestamistaRepository.findBySlug(slug).isPresent()) {
            throw new DuplicateResourceException("Ya existe un prestamista con el slug '" + slug + "'");
        }

        Prestamista prestamista = prestamistaRepository.saveAndFlush(Prestamista.builder()
                .nombre(request.getNombre().trim())
                .slug(slug)
                .build());
        long prestamistaId = prestamista.getId();
        configuraciones.crearPorDefecto(prestamistaId);

        String email = request.getEmailAdmin().trim().toLowerCase(Locale.ROOT);
        String password = generadorContrasenas.generar();
        usuarioRepository.save(Usuario.builder()
                .prestamistaId(prestamistaId)
                .username(email)
                .password(passwordEncoder.encode(password))
                .rol(Rol.ADMIN)
                .debeCambiarPassword(true)
                .build());
        envioMail.enviarDespuesDelCommit(
                mails.bienvenidaAdmin(prestamistaId, email, request.getNombreResponsable(), email, password));
        log.info("Prestamista {} creado (id {})", slug, prestamistaId);

        return PrestamistaPlataformaResponse.de(metricas.de(prestamistaId), mails.enlace(slug, "/login"));
    }
}
