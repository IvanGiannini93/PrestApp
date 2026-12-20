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
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Convierte las excepciones de los controllers en respuestas {@link ApiResponse} con el código HTTP que corresponde.
 * Los mensajes de las excepciones de la aplicación ({@code application/exception}) son para el usuario; los de Java o
 * de librerías se loguean y no se muestran.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * @param ex recurso inexistente (o de otro prestamista)
     * @return 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        log.warn("Recurso no encontrado: {}", ex.getMessage());
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * @param ex recurso duplicado o en conflicto con su estado actual
     * @return 409
     */
    @ExceptionHandler({DuplicateResourceException.class, ConflictException.class})
    public ResponseEntity<ApiResponse<Void>> handleConflict(RuntimeException ex) {
        log.warn("Conflicto: {}", ex.getMessage());
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Restricción de la base violada (por ejemplo, un valor único repetido que llegó a la base por una carrera entre
     * dos requests).
     *
     * @param ex excepción de la base
     * @return 409
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Restricción de la base violada: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Los datos chocan con un registro existente. Revisá los datos e intentá de nuevo.");
    }

    /**
     * @param ex actualización simultánea del mismo registro (bloqueo optimista)
     * @return 409
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        log.warn("Actualización concurrente: {}", ex.getMessage());
        return error(HttpStatus.CONFLICT, "Otro usuario modificó estos datos al mismo tiempo. Recargá e intentá de nuevo.");
    }

    /**
     * @param ex regla de negocio incumplida
     * @return 400
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        log.warn("Error de negocio: {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * @param ex archivo más grande que el tope de multipart (antes de llegar al caso de uso)
     * @return 400
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return error(HttpStatus.BAD_REQUEST, "El archivo es demasiado grande");
    }

    /**
     * @param ex pedido multipart mal armado o sin el archivo
     * @return 400
     */
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ApiResponse<Void>> handleMultipart(Exception ex) {
        return error(HttpStatus.BAD_REQUEST, "Falta el archivo o el pedido no es válido");
    }

    /**
     * @param ex prestamista suspendido
     * @return 403
     */
    @ExceptionHandler(PrestamistaSuspendidoException.class)
    public ResponseEntity<ApiResponse<Void>> handlePrestamistaSuspendido(PrestamistaSuspendidoException ex) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /**
     * @param ex login rechazado (siempre el mismo mensaje)
     * @return 401
     */
    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationFailed(AuthenticationFailedException ex) {
        log.warn("Login rechazado");
        return error(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /**
     * @param ex código de recuperación rechazado (siempre el mismo mensaje)
     * @return 400
     */
    @ExceptionHandler(InvalidResetCodeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidResetCode(InvalidResetCodeException ex) {
        log.warn("Código de recuperación rechazado");
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * @param ex argumento ilegal: su mensaje es interno (Java o una librería), se loguea pero no se muestra
     * @return 400
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Argumento inválido", ex);
        return error(HttpStatus.BAD_REQUEST, "La solicitud tiene datos inválidos");
    }

    /**
     * @param ex URL que no corresponde a ningún endpoint
     * @return 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Recurso no encontrado");
    }

    /**
     * @param ex parámetro de la URL con tipo incorrecto (por ejemplo, {@code ?page=abc})
     * @return 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Parámetro con tipo incorrecto: {}={}", ex.getName(), ex.getValue());
        return error(HttpStatus.BAD_REQUEST, "Valor inválido para '" + ex.getName() + "'");
    }

    /**
     * @param ex cuerpo que no se puede leer: JSON mal formado, vacío o que no es UTF-8
     * @return 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Cuerpo del pedido ilegible: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.BAD_REQUEST, "El cuerpo del pedido no es válido");
    }

    /**
     * @param ex método HTTP que el endpoint no acepta
     * @return 405
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido");
    }

    /**
     * @param ex {@code Content-Type} que el endpoint no acepta
     * @return 415
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado");
    }

    /**
     * @param ex errores de Bean Validation
     * @return 400 con la lista de errores
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .toList();
        log.warn("Error de validación: {}", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error("Error de validación", errors));
    }

    /**
     * @param ex acceso denegado por rol
     * @return 403
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Acceso denegado: {}", ex.getMessage());
        return error(HttpStatus.FORBIDDEN, "Acceso denegado");
    }

    /**
     * @param ex falta de usuario autenticado detectada dentro de la aplicación (ej. {@code CurrentUser})
     * @return 401
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex) {
        return error(HttpStatus.UNAUTHORIZED, "La sesión no es válida o venció. Iniciá sesión de nuevo.");
    }

    /**
     * @param ex cualquier otra excepción
     * @return 500, sin detalles
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        log.error("Error interno del servidor: ", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    private static ResponseEntity<ApiResponse<Void>> error(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(ApiResponse.error(mensaje));
    }
}
