package com.supermarket.common.exception;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.storage.ImageStorage;
import com.supermarket.common.storage.StorageUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns every failure into an {@link ApiResponse} whose message tells the user, in the language of the
 * request (Accept-Language, else English), what is wrong. Internal details only go to the log.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateResource(DuplicateResourceException ex) {
        return error(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessValidation(BusinessValidationException ex) {
        return error(HttpStatus.BAD_REQUEST, ex);
    }

    @ExceptionHandler(UnauthorizedOperationException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorizedOperation(UnauthorizedOperationException ex) {
        return error(HttpStatus.FORBIDDEN, ex);
    }

    @ExceptionHandler(StorageUnavailableException.class)
    public ResponseEntity<ApiResponse<Void>> handleStorageUnavailable(StorageUnavailableException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, ex);
    }

    /** Above the multipart limit the request is cut off before any photo can be checked on its own. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        log.debug("Upload too large: {}", ex.getMessage());
        return error(HttpStatus.PAYLOAD_TOO_LARGE, ErrorMessage.UPLOAD_TOO_LARGE, ImageStorage.MAX_MEGABYTES);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingPart(MissingServletRequestPartException ex) {
        return error(HttpStatus.BAD_REQUEST, ErrorMessage.FILE_MISSING);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Login failed: invalid credentials");
        return error(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_BAD_CREDENTIALS);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisabled(DisabledException ex) {
        log.warn("Login failed: account disabled — {}", ex.getMessage());
        return error(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_DISABLED);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ApiResponse<Void>> handleLocked(LockedException ex) {
        log.warn("Login failed: account locked — {}", ex.getMessage());
        return error(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_ACCOUNT_LOCKED);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex) {
        log.warn("Authentication failed: {}", ex.getMessage());
        return error(HttpStatus.UNAUTHORIZED, ErrorMessage.AUTH_FAILED);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return error(HttpStatus.FORBIDDEN, ErrorMessage.ACCESS_DENIED);
    }

    /** Field messages are already in the request's language: the validator resolves them per request. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "",
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
        // The message the screens display says what is wrong; per-field details stay in data for forms
        String message = String.join("; ", new LinkedHashSet<>(errors.values()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.<Map<String, String>>builder()
                        .success(false)
                        .message(message)
                        .data(errors)
                        .build());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.debug("Invalid value '{}' for parameter '{}'", ex.getValue(), ex.getName());
        return error(HttpStatus.BAD_REQUEST, ErrorMessage.PARAMETER_INVALID, ex.getName());
    }

    /** A list sorted by a field that does not exist ({@code ?sort=name}): the only request-time source of this. */
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnknownSortField(PropertyReferenceException ex) {
        log.debug("Unknown sort field '{}'", ex.getPropertyName());
        return error(HttpStatus.BAD_REQUEST, ErrorMessage.PARAMETER_INVALID, "sort");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        return error(HttpStatus.BAD_REQUEST, ErrorMessage.PARAMETER_MISSING, ex.getParameterName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        log.debug("Malformed request body: {}", ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, ErrorMessage.REQUEST_BODY_INVALID);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.error("Data integrity violation: {}", ex.getMessage());
        String cause = ex.getMostSpecificCause().getMessage();
        boolean duplicate = cause != null && cause.contains("duplicate key");
        return error(HttpStatus.CONFLICT, duplicate ? ErrorMessage.DUPLICATE_VALUE : ErrorMessage.CONSTRAINT_VIOLATED);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(NoResourceFoundException ex) {
        log.debug("No handler found for: {}", ex.getMessage());
        return error(HttpStatus.NOT_FOUND, ErrorMessage.ENDPOINT_NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        // Full details go to the log only; users get a plain message without internals
        log.error("Unexpected [{}]: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.UNEXPECTED);
    }

    private static ResponseEntity<ApiResponse<Void>> error(HttpStatus status, LocalizedException ex) {
        return ResponseEntity.status(status).body(ApiResponse.error(ex.getMessage(LocaleContextHolder.getLocale())));
    }

    private static ResponseEntity<ApiResponse<Void>> error(HttpStatus status, ErrorMessage message, Object... args) {
        return ResponseEntity.status(status)
                .body(ApiResponse.error(ErrorMessages.format(message, LocaleContextHolder.getLocale(), args)));
    }
}
