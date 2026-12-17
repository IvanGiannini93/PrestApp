package com.prestapp.application.usecase;

import com.prestapp.application.tenant.OperacionDePlataforma;
import com.prestapp.application.dto.request.LoginRequest;
import com.prestapp.application.dto.response.LoginResponse;
import com.prestapp.application.dto.response.PerfilResponse;
import com.prestapp.application.security.CurrentUser;
import com.prestapp.domain.model.Cliente;
import com.prestapp.domain.model.Prestamista;
import com.prestapp.domain.model.enums.EstadoPrestamista;
import com.prestapp.domain.model.enums.Rol;
import com.prestapp.domain.model.Usuario;
import com.prestapp.domain.repository.ClienteRepository;
import com.prestapp.domain.repository.PrestamistaRepository;
import com.prestapp.domain.repository.UsuarioRepository;
import com.prestapp.application.port.EmisorTokens;
import com.prestapp.application.port.EnvioMail;
import com.prestapp.application.service.ConfiguracionPrestamistas;
import com.prestapp.application.service.MailsDelPrestamista;
import com.prestapp.application.exception.AuthenticationFailedException;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.InvalidResetCodeException;
import com.prestapp.application.exception.PrestamistaSuspendidoException;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Caso de uso de autenticación.
 * <p>
 * Gestiona el proceso de login incluyendo validación de credenciales,
 * control de intentos fallidos, bloqueo temporal de cuentas y
 * generación de tokens JWT.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@Service
@RequiredArgsConstructor
public class AuthUseCase {

    private final UsuarioRepository usuarioRepository;
    private final PrestamistaRepository prestamistaRepository;
    private final ClienteRepository clienteRepository;
    private final EmisorTokens emisorTokens;
    private final PasswordEncoder passwordEncoder;
    private final EnvioMail envioMail;
    private final MailsDelPrestamista mails;
    private final ConfiguracionPrestamistas configuraciones;
    private final LoginAttemptService loginAttemptService;
    private final CurrentUser currentUser;
    private final Clock clock;

    static final int LARGO_CODIGO = 8;
    static final int MAX_INTENTOS_CODIGO = 5;
    static final int MINUTOS_VALIDEZ_CODIGO = 15;
    /** Sin 0/O ni 1/I para que el código se pueda tipear sin confusiones. */
    private static final String ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Hash contra el que se compara cuando el usuario no existe, para que la respuesta tarde lo mismo. */
    private volatile String hashFicticio;

    /**
     * Autentica un usuario con sus credenciales.
     * <p>
     * Valida las credenciales, verifica el bloqueo de cuenta,
     * gestiona los intentos fallidos y genera un token JWT si
     * la autenticación es exitosa. Usuario inexistente, contraseña incorrecta
     * y cuenta bloqueada responden igual.
     * </p>
     *
     * @param slugPrestamista prestamista al que entra (subdominio o slug explícito, ya resuelto por el controller)
     * @param request DTO con username y password
     * @return respuesta con token JWT y rol del usuario
     * @throws AuthenticationFailedException si las credenciales son inválidas o la cuenta está bloqueada
     * @throws PrestamistaSuspendidoException si el prestamista está suspendido
     */
    @OperacionDePlataforma
    @Transactional
    public LoginResponse login(String slugPrestamista, LoginRequest request) {
        Usuario usuario = esPanelDePlataforma(slugPrestamista)
                ? usuarioRepository.findSuperadmin(request.getUsername()).orElse(null)
                : usuarioRepository.findByPrestamistaIdAndUsername(
                        prestamistaDelAcceso(slugPrestamista).getId(), request.getUsername()).orElse(null);

        if (usuario == null) {
            passwordEncoder.matches(request.getPassword(), hashFicticio());
            throw new AuthenticationFailedException();
        }

        if (usuario.estaBloqueado(LocalDateTime.now(clock))) {
            throw new AuthenticationFailedException();
        }

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            loginAttemptService.registrarIntentoFallido(usuario.getId());
            throw new AuthenticationFailedException();
        }

        resetFailedAttempts(usuario);
        usuario.setUltimoAcceso(LocalDateTime.now(clock));
        usuarioRepository.save(usuario);

        return emitirSesion(usuario);
    }

    /**
     * Arma la respuesta de sesión (token + datos del usuario) para un usuario autenticado.
     */
    private LoginResponse emitirSesion(Usuario usuario) {
        boolean debeCambiar = Boolean.TRUE.equals(usuario.getDebeCambiarPassword());
        String token = emisorTokens.emitir(
                usuario.getUsername(),
                usuario.getRol(),
                usuario.getPrestamistaId(),
                usuario.getClienteId(),
                debeCambiar,
                usuario.getCredencialesVersion()
        );

        return LoginResponse.builder()
                .token(token)
                .rol(usuario.getRol().name())
                .username(usuario.getUsername())
                .displayName(obtenerDisplayName(usuario))
                .debeCambiarPassword(debeCambiar)
                .prestamista(usuario.getPrestamistaId() == null ? null
                        : configuraciones.de(usuario.getPrestamistaId()).nombreVisible())
                .build();
    }

    private String hashFicticio() {
        if (hashFicticio == null) {
            hashFicticio = passwordEncoder.encode("usuario-inexistente");
        }
        return hashFicticio;
    }

    /**
     * Reinicia el contador de intentos fallidos tras un login exitoso.
     *
     * @param usuario el usuario autenticado exitosamente
     */
    private void resetFailedAttempts(Usuario usuario) {
        if (usuario.getIntentosFallidos() > 0) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
            usuarioRepository.save(usuario);
        }
    }

    /**
     * Cambia la contraseña del usuario autenticado.
     *
     * @param request  DTO con contraseña actual y nueva
     * @return sesión nueva (el token anterior puede tener el cambio de contraseña pendiente)
     * @throws BusinessException si la contraseña actual es incorrecta o la nueva es igual
     */
    @OperacionDePlataforma
    @Transactional
    public LoginResponse cambiarPassword(com.prestapp.application.dto.request.CambiarPasswordRequest request) {
        Usuario usuario = usuarioActual();

        if (!passwordEncoder.matches(request.getCurrentPassword(), usuario.getPassword())) {
            throw new BusinessException("La contraseña actual es incorrecta");
        }
        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new BusinessException("La nueva contraseña tiene que ser distinta de la actual");
        }

        usuario.cambiarPassword(passwordEncoder.encode(request.getNewPassword()));
        usuario.setDebeCambiarPassword(false);
        usuarioRepository.save(usuario);
        return emitirSesion(usuario);
    }

    /**
     * Solicita la recuperación de contraseña.
     * <p>
     * Genera un código aleatorio de {@value #LARGO_CODIGO} caracteres con {@link SecureRandom},
     * guarda solo su hash con una expiración de {@value #MINUTOS_VALIDEZ_CODIGO} minutos y lo envía
     * por email. Si el usuario no existe no hace nada, para no revelarlo.
     * </p>
     *
     * @param slugPrestamista prestamista del usuario
     * @param username nombre de usuario que solicita la recuperación
     */
    @OperacionDePlataforma
    @Transactional
    public void solicitarRecuperacion(String slugPrestamista, String username) {
        if (esPanelDePlataforma(slugPrestamista)) {
            return;
        }
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(
                prestamistaDelAcceso(slugPrestamista).getId(), username).orElse(null);
        if (usuario == null) {
            return;
        }

        String codigo = generarCodigoRecuperacion();
        usuario.setResetToken(passwordEncoder.encode(codigo));
        usuario.setResetTokenExpiry(LocalDateTime.now(clock).plusMinutes(MINUTOS_VALIDEZ_CODIGO));
        usuario.setResetTokenIntentos(0);
        usuarioRepository.save(usuario);

        String email = obtenerEmailUsuario(usuario);
        if (email != null) {
            // Sale en segundo plano y después del commit: la respuesta no depende del SMTP
            // (tampoco su demora, que permitiría distinguir usuarios existentes).
            long prestamistaId = usuario.getPrestamistaId();
            envioMail.enviarDespuesDelCommit(mails.mail(prestamistaId, email, "Recuperación de contraseña",
                    "Tu código de recuperación es: " + codigo
                            + "\n\nIngresalo en " + mails.enlace(prestamistaId, "/recuperar-password")
                            + "\n\nEste código expira en " + MINUTOS_VALIDEZ_CODIGO + " minutos y sirve una sola vez."));
        }
    }

    /**
     * Resetea la contraseña con el código de recuperación del usuario.
     * <p>
     * El código se valida contra ese usuario, es de un solo uso y se invalida después de
     * {@value #MAX_INTENTOS_CODIGO} intentos fallidos. Cualquier rechazo responde con el mismo mensaje.
     * Los intentos fallidos se guardan aunque la operación termine en error ({@code noRollbackFor}).
     * </p>
     *
     * @param slugPrestamista prestamista del usuario
     * @param username    usuario que pidió la recuperación
     * @param codigo      código recibido por email
     * @param newPassword nueva contraseña
     * @throws InvalidResetCodeException si el código es inválido, venció o se agotaron los intentos
     */
    @OperacionDePlataforma
    @Transactional(noRollbackFor = InvalidResetCodeException.class)
    public void resetearPassword(String slugPrestamista, String username, String codigo, String newPassword) {
        if (esPanelDePlataforma(slugPrestamista)) {
            throw new InvalidResetCodeException();
        }
        Usuario usuario = usuarioRepository.findByPrestamistaIdAndUsername(
                        prestamistaDelAcceso(slugPrestamista).getId(), username)
                .orElseThrow(InvalidResetCodeException::new);

        if (usuario.getResetToken() == null
                || usuario.getResetTokenExpiry() == null
                || usuario.getResetTokenExpiry().isBefore(LocalDateTime.now(clock))) {
            throw new InvalidResetCodeException();
        }

        String codigoNormalizado = codigo == null ? "" : codigo.trim().toUpperCase();
        if (!passwordEncoder.matches(codigoNormalizado, usuario.getResetToken())) {
            int intentos = usuario.getResetTokenIntentos() + 1;
            usuario.setResetTokenIntentos(intentos);
            if (intentos >= MAX_INTENTOS_CODIGO) {
                invalidarCodigoRecuperacion(usuario);
            }
            usuarioRepository.save(usuario);
            throw new InvalidResetCodeException();
        }

        usuario.cambiarPassword(passwordEncoder.encode(newPassword));
        usuario.setDebeCambiarPassword(false);
        invalidarCodigoRecuperacion(usuario);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);
    }

    private void invalidarCodigoRecuperacion(Usuario usuario) {
        usuario.setResetToken(null);
        usuario.setResetTokenExpiry(null);
        usuario.setResetTokenIntentos(0);
    }

    private String generarCodigoRecuperacion() {
        StringBuilder codigo = new StringBuilder(LARGO_CODIGO);
        for (int i = 0; i < LARGO_CODIGO; i++) {
            codigo.append(ALFABETO_CODIGO.charAt(RANDOM.nextInt(ALFABETO_CODIGO.length())));
        }
        return codigo.toString();
    }

    /**
     * Obtiene el email del usuario (directo si es el username, o del cliente asociado).
     */
    private String obtenerEmailUsuario(Usuario usuario) {
        // Si el username parece un email, usarlo directamente
        if (usuario.getUsername().contains("@")) {
            return usuario.getUsername();
        }
        // Para admin u otros, no tenemos email directo
        return null;
    }

    /**
     * Obtiene el perfil del usuario logueado. Si es cliente, incluye sus datos (nombre o razón social,
     * documento, teléfono, email).
     *
     * @return perfil del usuario
     */
    @OperacionDePlataforma
    @Transactional(readOnly = true)
    public PerfilResponse obtenerPerfil() {
        Usuario usuario = usuarioActual();

        Cliente cliente = usuario.getClienteId() != null
                ? clienteRepository.findById(usuario.getClienteId()).orElse(null)
                : null;
        if (cliente == null) {
            return new PerfilResponse(usuario.getUsername(), usuario.getRol().name(), usuario.getCreatedAt(),
                    null, null, null, null, null, null, null);
        }
        return new PerfilResponse(usuario.getUsername(), usuario.getRol().name(), usuario.getCreatedAt(),
                cliente.getNombre(), cliente.getApellido(), cliente.getRazonSocial(), cliente.getResponsable(),
                cliente.getDocumento(), cliente.getTelefono(), cliente.getEmail());
    }

    /**
     * Obtiene el nombre para mostrar del usuario.
     * Para clientes devuelve el nombre del responsable, para admin devuelve "Admin".
     */
    private String obtenerDisplayName(Usuario usuario) {
        if (usuario.getRol() == Rol.SUPERADMIN) {
            return "Plataforma";
        }
        if (usuario.getClienteId() != null) {
            return clienteRepository.findById(usuario.getClienteId())
                    .map(c -> c.getResponsable())
                    .orElse(usuario.getUsername());
        }
        return "Admin";
    }

    /**
     * El usuario del request: el de su prestamista o, sin prestamista, el superadmin. Para el superadmin hace falta
     * el contexto de plataforma ({@code @OperacionDePlataforma} en el método; para los demás no cambia nada,
     * porque manda el prestamista del token).
     */
    private Usuario usuarioActual() {
        Long prestamistaId = currentUser.prestamistaId();
        return (prestamistaId == null
                ? usuarioRepository.findSuperadmin(currentUser.username())
                : usuarioRepository.findByPrestamistaIdAndUsername(prestamistaId, currentUser.username()))
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    /**
     * Prestamista al que se entra: tiene que existir y estar activo (su estado es público: no revela nada de sus
     * usuarios).
     */
    private Prestamista prestamistaDelAcceso(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new BusinessException("Falta indicar el prestamista");
        }
        Prestamista prestamista = prestamistaRepository.findBySlug(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("No existe el prestamista '" + slug + "'"));
        if (prestamista.getEstado() == EstadoPrestamista.SUSPENDIDO) {
            throw new PrestamistaSuspendidoException();
        }
        return prestamista;
    }

    /**
     * El subdominio del panel de la plataforma: ahí solo entra SUPERADMIN, que todavía no existe (#75), así que
     * nadie entra.
     */
    private static boolean esPanelDePlataforma(String slug) {
        return Prestamista.SLUG_PLATAFORMA.equalsIgnoreCase(slug);
    }
}
