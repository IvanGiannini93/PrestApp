package com.prestapp.application.usecase;

import com.prestapp.application.dto.response.InvitacionPublicaResponse;
import com.prestapp.application.dto.response.InvitacionResponse;
import com.prestapp.application.dto.response.LoginResponse;
import com.prestapp.application.exception.PrestamistaSuspendidoException;
import com.prestapp.application.exception.ResourceNotFoundException;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.application.service.Invitaciones;
import com.prestapp.application.service.Sesiones;
import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Invitacion;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.InvitacionRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Invitaciones de clientes por enlace o QR.
 * <ul>
 *   <li>El admin genera una para un cliente suyo (anula las anteriores que no se usaron).</li>
 *   <li>Abrirla (público) dice de qué prestamista es: una app mobile, que es una sola para todos, lo guarda.</li>
 *   <li>Aceptarla (público) fija la contraseña del cliente y abre su sesión. Sirve una sola vez y vence.</li>
 * </ul>
 * Una invitación abierta en el subdominio de otro prestamista no existe: responde igual que una inválida.
 */
@Service
@RequiredArgsConstructor
public class InvitacionUseCase {

    /** Mismo mensaje para inexistente, usada, vencida o de otro prestamista: no da pistas. */
    static final String INVALIDA = "La invitación no existe, ya se usó o venció. Pedile una nueva a tu prestamista.";

    private final Invitaciones invitaciones;
    private final InvitacionRepository invitacionRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PrestamistaRepository prestamistaRepository;
    private final ConfiguracionPrestamistas configuraciones;
    private final PasswordEncoder passwordEncoder;
    private final Sesiones sesiones;

    /**
     * Genera una invitación nueva para un cliente del admin.
     *
     * @param clienteId cliente (del prestamista del admin)
     * @return enlace y vencimiento
     * @throws ResourceNotFoundException si el cliente no existe en su prestamista
     */
    @Transactional
    public InvitacionResponse generar(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", clienteId));
        return invitaciones.crear(cliente);
    }

    /**
     * Datos de una invitación vigente, para la pantalla de primer ingreso.
     *
     * @param token         token del enlace
     * @param slugDelPedido subdominio por el que se abrió ({@code null} sin subdominio: app mobile o desarrollo)
     * @return prestamista y usuario
     * @throws ResourceNotFoundException      si no existe, ya se usó, venció o es de otro prestamista
     * @throws PrestamistaSuspendidoException si su prestamista está suspendido
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public InvitacionPublicaResponse ver(String token, String slugDelPedido) {
        Invitacion invitacion = vigente(token, slugDelPedido);
        Prestamista prestamista = prestamistaRepository.findById(invitacion.getPrestamistaId()).orElseThrow();
        Cliente cliente = clienteRepository.findById(invitacion.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException(INVALIDA));
        Usuario usuario = usuarioDe(invitacion);
        return new InvitacionPublicaResponse(prestamista.getSlug(),
                configuraciones.de(prestamista.getId()).nombreVisible(), usuario.getUsername(),
                cliente.getResponsable(), invitacion.getExpiraEn());
    }

    /**
     * Primer ingreso: fija la contraseña elegida, marca la invitación como usada y abre la sesión.
     *
     * @param token         token del enlace
     * @param slugDelPedido subdominio por el que se abrió ({@code null} sin subdominio)
     * @param password      contraseña nueva
     * @return sesión del cliente
     * @throws ResourceNotFoundException      si no existe, ya se usó, venció o es de otro prestamista
     * @throws PrestamistaSuspendidoException si su prestamista está suspendido
     */
    @OperacionDePlataforma
    @Transactional
    public LoginResponse aceptar(String token, String slugDelPedido, String password) {
        Invitacion invitacion = vigente(token, slugDelPedido);
        Usuario usuario = usuarioDe(invitacion);
        if (invitacionRepository.marcarUsada(invitacion.getId(), invitaciones.ahora()) == 0) {
            throw new ResourceNotFoundException(INVALIDA);
        }
        usuario.cambiarPassword(passwordEncoder.encode(password));
        usuario.setDebeCambiarPassword(false);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);
        return sesiones.emitir(usuario);
    }

    private Invitacion vigente(String token, String slugDelPedido) {
        Invitacion invitacion = invitacionRepository.findByTokenHash(Invitaciones.hash(token == null ? "" : token))
                .orElseThrow(() -> new ResourceNotFoundException(INVALIDA));
        Prestamista prestamista = prestamistaRepository.findById(invitacion.getPrestamistaId())
                .orElseThrow(() -> new ResourceNotFoundException(INVALIDA));
        if (slugDelPedido != null && !slugDelPedido.equals(prestamista.getSlug())) {
            throw new ResourceNotFoundException(INVALIDA);
        }
        LocalDateTime ahora = invitaciones.ahora();
        if (!invitacion.vigente(ahora)) {
            throw new ResourceNotFoundException(INVALIDA);
        }
        if (prestamista.getEstado() == EstadoPrestamista.SUSPENDIDO) {
            throw new PrestamistaSuspendidoException();
        }
        return invitacion;
    }

    private Usuario usuarioDe(Invitacion invitacion) {
        return usuarioRepository.findByPrestamistaIdAndClienteId(invitacion.getPrestamistaId(),
                        invitacion.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException(INVALIDA));
    }
}
