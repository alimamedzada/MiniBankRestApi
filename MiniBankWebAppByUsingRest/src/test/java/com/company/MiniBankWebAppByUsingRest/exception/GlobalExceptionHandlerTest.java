package com.company.MiniBankWebAppByUsingRest.exception;

import com.company.MiniBankByUsingSpring.accounts.exception.InsufficientBalanceException;
import com.company.MiniBankByUsingSpring.accounts.exception.InvalidAccountException;
import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankByUsingSpring.transaction.exception.IdempotencyConflictException;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("GET", "/minibankrest/accounts/123");
    }

    @Test
    void handleUnauthorized_ShouldReturn401() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleUnauthorized(
                new InvalidAuthenticationException("Invalid username or password."), request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals(401, response.getBody().getErrorCode());
        assertEquals("Invalid username or password.", response.getBody().getErrorMessage());
        assertEquals("/minibankrest/accounts/123", response.getBody().getPath());
    }

    @Test
    void handleAccessDenied_ShouldReturn403() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleAccessDenied(
                new AccessDeniedException("You do not have permission to access this account."), request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(403, response.getBody().getErrorCode());
    }

    @Test
    void handleNotFound_ShouldReturn404() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleNotFound(
                new InvalidAccountException("Account not found!"), request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().getErrorCode());
    }

    @Test
    void handleBadRequest_ShouldReturn400() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleBadRequest(
                new InsufficientBalanceException("Insufficient balance."), request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getErrorCode());
    }

    @Test
    void handleOptimisticLock_ShouldReturn409() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleOptimisticLock(
                new OptimisticLockException("Row was updated"), request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getErrorCode());
        assertEquals("Concurrent modification detected. Please retry the operation.",
                response.getBody().getErrorMessage());
    }

    @Test
    void handleDataIntegrityViolation_ShouldReturn409WithoutLeakingSql() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException("duplicate key value violates unique constraint uk_username"),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getErrorCode());
        assertFalse(response.getBody().getErrorMessage().contains("uk_username"));
    }

    @Test
    void handleIdempotencyConflict_ShouldReturn409() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleConflict(
                new IdempotencyConflictException("Idempotency-Key was already used with a different request payload."),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().getErrorCode());
    }

    @Test
    void handleUnexpectedException_ShouldReturn500WithSafeMessage() {
        ResponseEntity<ErrorResponseDTO> response = handler.handleUnexpectedException(
                new RuntimeException("Sensitive internal stack detail"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().getErrorCode());
        assertEquals("An unexpected error occurred.", response.getBody().getErrorMessage());
    }
}
