package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.EditarPrestamistaRequest;
import com.prestapp.application.dto.response.PrestamistaPlataformaResponse;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.service.GeneradorContrasenas;
import com.prestapp.application.service.MailsDelPrestamista;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.MetricasPlataformaRepository;
import com.prestapp.domain.repository.MetricasPlataformaRepository.MetricasPrestamista;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Panel de la plataforma (SUPERADMIN): lista los prestamistas con sus métricas, los edita, los suspende, los
 * reactiva y le reenvía el acceso a su admin. Nunca expone datos de los clientes.
 * <p>
 * Suspender corta el acceso de todos los usuarios del prestamista: el login responde 403 y los tokens abiertos dejan
 * de valer en el siguiente pedido (el filtro JWT revisa el estado del prestamista). Al reactivar vuelven a entrar.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlataformaUseCase {

    private final PrestamistaRepository prestamistaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MetricasPlataformaRepository metricas;
    private final MailsDelPrestamista mails;
    private final GeneradorContrasenas generadorContrasenas;
    private final PasswordEncoder passwordEncoder;
    private final EnvioMail envioMail;

    /**
     * @return todos los prestamistas con sus métricas
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public List<PrestamistaPlataformaResponse> listar() {
        return metricas.listar().stream().map(this::respuesta).toList();
    }

    /**
     * Cambia el nombre del prestamista (el slug no se edita).
     *
     * @param prestamistaId prestamista
     * @param request       nombre nuevo
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse editar(long prestamistaId, EditarPrestamistaRequest request) {
        Prestamista prestamista = buscar(prestamistaId);
        prestamista.setNombre(request.getNombre().trim());
        prestamistaRepository.saveAndFlush(prestamista);
        return respuesta(metricas.de(prestamistaId));
    }

    /**
     * Suspende al prestamista: ninguno de sus usuarios entra ni sigue operando, y los jobs lo saltean.
     *
     * @param prestamistaId prestamista
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse suspender(long prestamistaId) {
        return cambiarEstado(prestamistaId, EstadoPrestamista.SUSPENDIDO);
    }

    /**
     * Reactiva al prestamista: sus usuarios vuelven a entrar.
     *
     * @param prestamistaId prestamista
     * @return el prestamista actualizado
     */
    @OperacionDePlataforma
    @Transactional
    public PrestamistaPlataformaResponse reactivar(long prestamistaId) {
        return cambiarEstado(prestamistaId, EstadoPrestamista.ACTIVO);
    }

    /**
     * Le genera una contraseña temporal nueva al admin del prestamista (el más antiguo) y se la manda por mail, como
     * en el alta. Sus sesiones abiertas dejan de valer y al entrar tiene que cambiarla.
     *
     * @param prestamistaId prestamista
     * @throws BusinessException si no tiene admin o su usuario no es un mail
     */
    @OperacionDePlataforma
    @Transactional
    public void reenviarAccesoAdmin(long prestamistaId) {
        buscar(prestamistaId);
        Usuario admin = usuarioRepository.findAdmins(prestamistaId).stream().findFirst()
                .orElseThrow(() -> new BusinessException("El prestamista no tiene un admin"));
        if (!admin.getUsername().contains("@")) {
            throw new BusinessException("El usuario del admin (" + admin.getUsername()
                    + ") no es un mail: no se le puede enviar el acceso");
        }

        String password = generadorContrasenas.generar();
        admin.cambiarPassword(passwordEncoder.encode(password));
        admin.setDebeCambiarPassword(true);
        usuarioRepository.save(admin);
        envioMail.enviarDespuesDelCommit(
                mails.bienvenidaAdmin(prestamistaId, admin.getUsername(), null, admin.getUsername(), password));
        log.info("Acceso reenviado al admin del prestamista {}", prestamistaId);
    }

    private PrestamistaPlataformaResponse cambiarEstado(long prestamistaId, EstadoPrestamista estado) {
        Prestamista prestamista = buscar(prestamistaId);
        prestamista.setEstado(estado);
        prestamistaRepository.saveAndFlush(prestamista);
        log.info("Prestamista {} pasa a {}", prestamista.getSlug(), estado);
        return respuesta(metricas.de(prestamistaId));
    }

    private PrestamistaPlataformaResponse respuesta(MetricasPrestamista fila) {
        return PrestamistaPlataformaResponse.de(fila, mails.enlace(fila.slug(), "/login"));
    }

    private Prestamista buscar(long prestamistaId) {
        return prestamistaRepository.findById(prestamistaId)
                .orElseThrow(() -> new ResourceNotFoundException("Prestamista", prestamistaId));
    }
}
