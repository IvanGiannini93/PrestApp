package com.prestapp.web.exception;

import com.prestapp.application.dto.response.ApiResponse;
import com.prestapp.application.exception.AuthenticationFailedException;
import com.prestapp.application.exception.BusinessException;
import com.prestapp.application.exception.ConflictException;
import com.prestapp.application.exception.DuplicateResourceException;
import com.prestapp.application.exception.InvalidResetCodeException;
import com.prestapp.application.exception.PrestamistaSuspendidoException;
import com.prestapp.application.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Manejador global de excepciones.
 * <p>
 * Intercepta todas las excepciones lanzadas por los controladores
 * y las convierte en respuestas HTTP con formato consistente
 * usando {@link ApiResponse}.
 * </p>
 *
 * @author PrestApp Team
 * @version 1.0.0
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Maneja excepciones de recurso no encontrado.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        log.warn("Recurso no encontrado: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja excepciones de recurso duplicado.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 409
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateResource(DuplicateResourceException ex) {
        log.warn("Recurso duplicado: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja conflictos con el estado actual del recurso.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 409
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException ex) {
        log.warn("Conflicto: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja violaciones de restricciones de la base (por ejemplo, un valor único repetido que
     * llegó a la base por una carrera entre dos requests).
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 409
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Restricción de la base violada: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Los datos chocan con un registro existente. Revisá los datos e intentá de nuevo."));
    }

    /**
     * Maneja actualizaciones simultáneas del mismo registro (bloqueo optimista).
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 409
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        log.warn("Actualización concurrente: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Otro usuario modificó estos datos al mismo tiempo. Recargá e intentá de nuevo."));
    }

    /**
     * Maneja excepciones de reglas de negocio.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 400
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        log.warn("Error de negocio: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja logins rechazados: siempre 401 con el mismo mensaje.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 401
     */
    /**
     * Prestamista suspendido: 403 con el mensaje para el usuario.
     *
     * @param ex excepción
     * @return respuesta 403
     */
    @ExceptionHandler(PrestamistaSuspendidoException.class)
    public ResponseEntity<ApiResponse<Void>> handlePrestamistaSuspendido(PrestamistaSuspendidoException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationFailed(AuthenticationFailedException ex) {
        log.warn("Login rechazado");
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja códigos de recuperación rechazados: siempre 400 con el mismo mensaje.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 400
     */
    @ExceptionHandler(InvalidResetCodeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidResetCode(InvalidResetCodeException ex) {
        log.warn("Código de recuperación rechazado");
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ex.getMessage()));
    }

    /**
     * Maneja excepciones de argumentos ilegales.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 400
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        // El mensaje es interno (Java o una librería): se loguea, pero al cliente no se le muestra.
        log.warn("Argumento inválido", ex);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("La solicitud tiene datos inválidos"));
    }

    /**
     * Maneja URLs que no corresponden a ningún endpoint (antes caían en el handler genérico como 500).
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Recurso no encontrado"));
    }

    /**
     * Maneja parámetros de la URL con tipo incorrecto (por ejemplo, {@code ?page=abc}).
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Parámetro con tipo incorrecto: {}={}", ex.getName(), ex.getValue());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Valor inválido para '" + ex.getName() + "'"));
    }

    /**
     * Maneja excepciones de validación de Bean Validation.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 400 con lista de errores de validación
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toList();

        log.warn("Error de validación: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Error de validación", errors));
    }

    /**
     * Maneja excepciones de acceso denegado.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Acceso denegado: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("Acceso denegado"));
    }

    /**
     * Maneja la falta de usuario autenticado detectada dentro de la aplicación (ej. {@code CurrentUser}).
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 401
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error("La sesión no es válida o venció. Iniciá sesión de nuevo."));
    }

    /**
     * Maneja cualquier excepción no capturada por los handlers anteriores.
     *
     * @param ex excepción capturada
     * @return respuesta HTTP 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        log.error("Error interno del servidor: ", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Error interno del servidor"));
    }
}
