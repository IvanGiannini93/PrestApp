package com.prestapp.application.usecase;

import com.prestapp.application.dto.request.ClienteRequest;
import com.prestapp.application.dto.response.ClienteResponse;
import com.prestapp.application.mapper.ClienteMapper;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.model.enums.AccesoCliente;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.InvitacionRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.application.service.GeneradorContrasenas;
import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.service.MailsDelPrestamista;
import com.prestapp.application.service.Invitaciones;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.DuplicateResourceException;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final MailsDelPrestamista mails;
    private final Invitaciones invitaciones;
    private final InvitacionRepository invitacionRepository;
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
        Long prestamistaId = currentUser.prestamistaRequerido();

        validarUnico(prestamistaId, request, null);

        Cliente cliente = clienteMapper.toEntity(request);
        cliente.setPrestamistaId(prestamistaId);
        Cliente saved = clienteRepository.save(cliente);

        // Crear usuario para el cliente
        crearUsuarioCliente(saved);

        return conAcceso(List.of(saved)).get(0);
    }

    /**
     * Edita los datos de un cliente. Si cambia el dato con el que entra al portal (su email o, sin email, su
     * documento), su usuario pasa a entrar con el nuevo; una sesión abierta se cierra y vuelve a entrar con él.
     * No manda mails: si se le agregó un email, el acceso se reenvía aparte.
     *
     * @param id      cliente
     * @param request datos nuevos (los mismos del alta)
     * @return el cliente actualizado
     * @throws ResourceNotFoundException si el cliente no existe
     * @throws DuplicateResourceException si otro cliente (u otro usuario) ya tiene ese documento o email
     */
    @Transactional
    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        Long prestamistaId = currentUser.prestamistaRequerido();
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", id));
        validarUnico(prestamistaId, request, id);

        clienteMapper.actualizar(cliente, request);
        String usuarioNuevo = usuarioDelPortal(cliente);
        usuarioRepository.findByPrestamistaIdAndClienteId(prestamistaId, id)
                .filter(usuario -> !usuario.getUsername().equals(usuarioNuevo))
                .ifPresent(usuario -> {
                    if (usuarioRepository.existsByPrestamistaIdAndUsername(prestamistaId, usuarioNuevo)) {
                        throw new DuplicateResourceException("Ya hay un usuario que entra con '" + usuarioNuevo + "'");
                    }
                    usuario.setUsername(usuarioNuevo);
                    usuarioRepository.save(usuario);
                    log.info("El cliente {} pasa a entrar al portal con otro usuario", id);
                });
        Cliente guardado = clienteRepository.save(cliente);
        return conAcceso(List.of(guardado)).get(0);
    }

    /**
     * El documento y el email (si hay) no pueden ser de otro cliente del prestamista.
     *
     * @param excluir cliente que se edita (null en un alta)
     */
    private void validarUnico(Long prestamistaId, ClienteRequest request, Long excluir) {
        String documento = request.getDocumento();
        if (excluir == null ? clienteRepository.existsByPrestamistaIdAndDocumento(prestamistaId, documento)
                : clienteRepository.existsByPrestamistaIdAndDocumentoAndIdNot(prestamistaId, documento, excluir)) {
            throw new DuplicateResourceException("Ya existe un cliente con el documento '" + documento + "'");
        }
        String email = ClienteMapper.emailOpcional(request.getEmail());
        if (email != null && (excluir == null ? clienteRepository.existsByPrestamistaIdAndEmail(prestamistaId, email)
                : clienteRepository.existsByPrestamistaIdAndEmailAndIdNot(prestamistaId, email, excluir))) {
            throw new DuplicateResourceException("Ya existe un cliente con el email '" + email + "'");
        }
    }

    /**
     * Con qué entra un cliente al portal: su email o, si no tiene, su documento.
     */
    private static String usuarioDelPortal(Cliente cliente) {
        return cliente.getEmail() != null ? cliente.getEmail() : cliente.getDocumento();
    }

    /**
     * Respuestas con el estado del acceso al portal de cada cliente, con dos consultas para toda la lista: sus
     * usuarios (último ingreso) y cuáles tienen alguna invitación.
     */
    private List<ClienteResponse> conAcceso(List<Cliente> clientes) {
        if (clientes.isEmpty()) {
            return List.of();
        }
        List<Long> ids = clientes.stream().map(Cliente::getId).toList();
        Map<Long, Usuario> usuarios = usuarioRepository.findByClienteIdIn(ids).stream()
                .collect(Collectors.toMap(Usuario::getClienteId, Function.identity(), (a, b) -> a));
        Set<Long> invitados = new HashSet<>(invitacionRepository.clientesInvitados(ids));
        return clientes.stream().map(cliente -> {
            Usuario usuario = usuarios.get(cliente.getId());
            AccesoCliente acceso = usuario != null && usuario.getUltimoAcceso() != null ? AccesoCliente.YA_ENTRO
                    : invitados.contains(cliente.getId()) ? AccesoCliente.INVITADO
                    : AccesoCliente.SIN_INVITAR;
            return clienteMapper.toResponse(cliente, acceso, usuario != null ? usuario.getUltimoAcceso() : null);
        }).toList();
    }

    /**
     * Obtiene la lista de todos los clientes registrados.
     *
     * @return lista de DTOs de clientes
     */
    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return conAcceso(clienteRepository.findAll());
    }

    /**
     * Obtiene clientes con paginación.
     *
     * @param pageable configuración de paginación
     * @return página de clientes
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<ClienteResponse> listarPaginado(org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Cliente> pagina = clienteRepository.findAll(pageable);
        return new org.springframework.data.domain.PageImpl<>(conAcceso(pagina.getContent()), pageable,
                pagina.getTotalElements());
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
        return conAcceso(List.of(cliente)).get(0);
    }

    /**
     * Crea un usuario con rol CLIENTE asociado al cliente registrado.
     * <p>
     * Username: email del cliente o, sin email, su documento. Contraseña: aleatoria, con cambio obligatorio en el
     * primer login; se le manda por mail solo si tiene email (si no, entra con el enlace de invitación de su ficha).
     * </p>
     *
     * @param cliente el cliente recién registrado
     */
    private void crearUsuarioCliente(Cliente cliente) {
        String username = usuarioDelPortal(cliente);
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
        if (cliente.getEmail() != null) {
            enviarCredenciales(cliente, username, password);
        }
    }

    /**
     * Genera una contraseña nueva para el usuario del cliente y se la envía por mail.
     * Sirve cuando el mail inicial no llegó o el cliente perdió el acceso.
     *
     * @param clienteId id del cliente
     * El mail sale en segundo plano, después de confirmar la transacción.
     *
     * @throws ResourceNotFoundException si el cliente o su usuario no existen
     * @throws BusinessException si el cliente no tiene email
     */
    @Transactional
    public void reenviarAcceso(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", clienteId));
        if (cliente.getEmail() == null) {
            throw new BusinessException("El cliente no tiene email: compartile el enlace de invitación desde su ficha "
                    + "(entra con su documento)");
        }
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndClienteId(cliente.getPrestamistaId(), clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario del cliente", clienteId));

        String password = generadorContrasenas.generar();
        usuario.fijarContrasenaTemporal(passwordEncoder.encode(password));
        usuarioRepository.save(usuario);
        enviarCredenciales(cliente, usuario.getUsername(), password);
    }

    /**
     * Programa el mail con usuario y contraseña temporal. Sale después del commit: si el alta hace rollback,
     * no se manda una contraseña que no quedó guardada. Si falla, queda en el log y se puede reenviar.
     */
    private void enviarCredenciales(Cliente cliente, String usuario, String password) {
        long prestamistaId = cliente.getPrestamistaId();
        String invitacion = invitaciones.crear(cliente).url();
        envioMail.enviarDespuesDelCommit(mails.mail(prestamistaId, cliente.getEmail(), "Tu acceso",
                "Para entrar por primera vez, abrí este enlace y elegí tu contraseña (sirve una sola vez y vence "
                        + "en unos días):\n" + invitacion + "\n\n"
                        + "También podés ingresar en " + mails.enlace(prestamistaId, "/login") + " con estos datos:\n\n"
                        + "Usuario: " + usuario + "\n"
                        + "Contraseña temporal: " + password + "\n\n"
                        + "Al ingresar por primera vez te vamos a pedir que la cambies."));
    }
}
