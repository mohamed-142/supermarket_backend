package com.supermarket.common.exception;

import com.supermarket.common.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void resourceNotFound_returns404() {
        assertError(handler.handleResourceNotFound(new ResourceNotFoundException("missing")), HttpStatus.NOT_FOUND, "missing");
    }

    @Test
    void duplicateResource_returns409() {
        assertError(handler.handleDuplicateResource(new DuplicateResourceException("dup")), HttpStatus.CONFLICT, "dup");
    }

    @Test
    void businessValidation_returns400() {
        assertError(handler.handleBusinessValidation(new BusinessValidationException("bad")), HttpStatus.BAD_REQUEST, "bad");
    }

    @Test
    void unauthorizedOperation_returns403() {
        assertError(handler.handleUnauthorizedOperation(new UnauthorizedOperationException("not yours")),
                HttpStatus.FORBIDDEN, "not yours");
    }

    @Test
    void badCredentials_returns401WithGenericMessage() {
        assertError(handler.handleBadCredentials(new BadCredentialsException("x")),
                HttpStatus.UNAUTHORIZED, "Invalid username or password.");
    }

    @Test
    void disabledAccount_returns401() {
        assertError(handler.handleDisabled(new DisabledException("x")), HttpStatus.UNAUTHORIZED, "disabled");
    }

    @Test
    void lockedAccount_returns401() {
        assertError(handler.handleLocked(new LockedException("x")), HttpStatus.UNAUTHORIZED, "locked");
    }

    @Test
    void otherAuthenticationFailure_returns401() {
        assertError(handler.handleAuthentication(new InsufficientAuthenticationException("no token")),
                HttpStatus.UNAUTHORIZED, "no token");
    }

    @Test
    void accessDenied_returns403() {
        assertError(handler.handleAccessDenied(new AccessDeniedException("denied")),
                HttpStatus.FORBIDDEN, "do not have permission");
    }

    @Test
    void typeMismatch_returns400NamingTheParameter() throws Exception {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sampleEndpoint", Long.class), 0);
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException("abc", Long.class, "id", parameter, null);

        assertError(handler.handleTypeMismatch(ex), HttpStatus.BAD_REQUEST, "'id' must be of type Long");
    }

    @Test
    void typeMismatch_unknownRequiredType_returns400() throws Exception {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("sampleEndpoint", Long.class), 0);
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException("abc", null, "id", parameter, null);

        assertError(handler.handleTypeMismatch(ex), HttpStatus.BAD_REQUEST, "unknown");
    }

    @Test
    void missingParameter_returns400() {
        assertError(handler.handleMissingParam(new MissingServletRequestParameterException("from", "LocalDate")),
                HttpStatus.BAD_REQUEST, "'from'");
    }

    @Test
    void unreadableBody_returns400() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("bad json", new MockHttpInputMessage(new byte[0]));

        assertError(handler.handleUnreadableMessage(ex), HttpStatus.BAD_REQUEST, "malformed");
    }

    @Test
    void duplicateKeyViolation_returns409WithUniqueMessage() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("x",
                new SQLException("ERROR: duplicate key value violates unique constraint"));

        assertError(handler.handleDataIntegrityViolation(ex), HttpStatus.CONFLICT, "same unique value");
    }

    @Test
    void otherConstraintViolation_returns409WithGenericMessage() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("x",
                new SQLException("violates check constraint"));

        assertError(handler.handleDataIntegrityViolation(ex), HttpStatus.CONFLICT, "constraint violated");
    }

    @Test
    void unknownEndpoint_returns404() {
        assertError(handler.handleNoResourceFound(new NoResourceFoundException(HttpMethod.GET, "/api/nope")),
                HttpStatus.NOT_FOUND, "does not exist");
    }

    @Test
    void unexpectedException_returns500WithoutLeakingInternals() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleGeneral(new IllegalStateException("boom"));

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
        assertThat(response.getBody().getMessage()).doesNotContain("IllegalStateException").doesNotContain("boom");
    }

    private static void assertError(ResponseEntity<ApiResponse<Void>> response, HttpStatus status, String messagePart) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).contains(messagePart);
    }

    @SuppressWarnings("unused")
    private void sampleEndpoint(Long id) {
    }
}
