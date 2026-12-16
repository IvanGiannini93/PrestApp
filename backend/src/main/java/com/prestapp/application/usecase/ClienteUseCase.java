package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.ClienteRequest;
import com.prestapp.application.dto.response.ClienteResponse;
import com.prestapp.application.mapper.ClienteMapper;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.application.service.GeneradorContrasenas;
import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.DuplicateResourceException;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Caso de uso para gestión de clientes.
 * <p>
 * Orquesta las operaciones de registro, consulta y validación
 * de clientes del sistema. Al registrar un cliente, crea automáticamente
 * un usuario con rol CLIENTE para que pueda acceder al portal.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ClienteUseCase {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteMapper clienteMapper;
    private final PasswordEncoder passwordEncoder;
    private final GeneradorContrasenas generadorContrasenas;
    private final EnvioMail envioMail;
    private final CurrentUser currentUser;

    /**
     * Registra un nuevo cliente en el sistema.
     * <p>
     * Valida que no exista otro cliente con el mismo documento o email
     * (puede haber homónimos).
     * Crea automáticamente un usuario con rol CLIENTE asociado.
     * El usuario usa el email del cliente y una contraseña aleatoria que se le envía por mail;
     * en el primer login tiene que cambiarla.
     * </p>
     *
     * @param request DTO con datos del cliente
     * @return DTO con datos del cliente registrado
     * @throws DuplicateResourceException si el documento o el email ya están registrados
     */
    @Transactional
    public ClienteResponse registrar(ClienteRequest request) {
        Long prestamistaId = prestamistaActual();

        if (clienteRepository.existsByPrestamistaIdAndDocumento(prestamistaId, request.getDocumento())) {
            throw new DuplicateResourceException(
                    "Ya existe un cliente con el documento '" + request.getDocumento() + "'"
            );
        }

        if (clienteRepository.existsByPrestamistaIdAndEmail(prestamistaId, request.getEmail())) {
            throw new DuplicateResourceException(
                    "Ya existe un cliente con el email '" + request.getEmail() + "'"
            );
        }

        Cliente cliente = clienteMapper.toEntity(request);
        cliente.setPrestamistaId(prestamistaId);
        Cliente saved = clienteRepository.save(cliente);

        // Crear usuario para el cliente
        crearUsuarioCliente(saved);

        return clienteMapper.toResponse(saved);
    }

    /**
     * Obtiene la lista de todos los clientes registrados.
     *
     * @return lista de DTOs de clientes
     */
    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return clienteRepository.findAll().stream()
                .map(clienteMapper::toResponse)
                .toList();
    }

    /**
     * Obtiene clientes con paginación.
     *
     * @param pageable configuración de paginación
     * @return página de clientes
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ClienteResponse> listarPaginado(org.springframework.data.domain.Pageable pageable) {
        return clienteRepository.findAll(pageable)
                .map(clienteMapper::toResponse);
    }

    /**
     * Obtiene un cliente por su ID.
     *
     * @param id identificador del cliente
     * @return DTO con datos del cliente
     * @throws ResourceNotFoundException si el cliente no existe
     */
    @Transactional(readOnly = true)
    public ClienteResponse obtenerPorId(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", id));
        return clienteMapper.toResponse(cliente);
    }

    /**
     * Crea un usuario con rol CLIENTE asociado al cliente registrado.
     * <p>
     * Username: email del cliente. Contraseña: aleatoria, enviada por mail, con cambio obligatorio
     * en el primer login.
     * </p>
     *
     * @param cliente el cliente recién registrado
     */
    private void crearUsuarioCliente(Cliente cliente) {
        String username = cliente.getEmail();
        String password = generadorContrasenas.generar();

        if (usuarioRepository.existsByPrestamistaIdAndUsername(cliente.getPrestamistaId(), username)) {
            log.warn("Ya existe un usuario con username '{}', no se crea duplicado", username);
            return;
        }

        Usuario usuario = Usuario.builder()
                .prestamistaId(cliente.getPrestamistaId())
                .username(username)
                .password(passwordEncoder.encode(password))
                .rol(Rol.CLIENTE)
                .clienteId(cliente.getId())
                .debeCambiarPassword(true)
                .build();

        usuarioRepository.save(usuario);
        log.info("Usuario creado para el cliente {}", cliente.getId());
        enviarCredenciales(username, password);
    }

    /**
     * Genera una contraseña nueva para el usuario del cliente y se la envía por mail.
     * Sirve cuando el mail inicial no llegó o el cliente perdió el acceso.
     *
     * @param clienteId id del cliente
     * El mail sale en segundo plano, después de confirmar la transacción.
     *
     * @throws ResourceNotFoundException si el cliente o su usuario no existen
     */
    @Transactional
    public void reenviarAcceso(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", clienteId));
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(cliente.getPrestamistaId(), cliente.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario del cliente", clienteId));

        String password = generadorContrasenas.generar();
        usuario.cambiarPassword(passwordEncoder.encode(password));
        usuario.setDebeCambiarPassword(true);
        usuarioRepository.save(usuario);
        enviarCredenciales(usuario.getUsername(), password);
    }

    /**
     * Prestamista del usuario que hace el request: los clientes nuevos quedan a su nombre.
     * Provisorio: cuando el token lleve el prestamista, sale de {@code CurrentUser} sin ir a la base.
     */
    private Long prestamistaActual() {
        return usuarioRepository.findByUsername(currentUser.username())
                .map(Usuario::getPrestamistaId)
                .orElseThrow(() -> new BusinessException("El usuario actual no pertenece a ningún prestamista"));
    }

    /**
     * Programa el mail con usuario y contraseña temporal. Sale después del commit: si el alta hace rollback,
     * no se manda una contraseña que no quedó guardada. Si falla, queda en el log y se puede reenviar.
     */
    private void enviarCredenciales(String email, String password) {
        envioMail.enviarDespuesDelCommit(email,
                "PrestApp - Tu acceso",
                "Ya podés consultar tus préstamos en PrestApp.\n\n"
                        + "Usuario: " + email + "\n"
                        + "Contraseña temporal: " + password + "\n\n"
                        + "Al ingresar por primera vez te vamos a pedir que la cambies.");
    }
}
