package me.tuhin47.config.exception;

import me.tuhin47.config.exception.apierror.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void authenticationFailureReturnsJsonErrorWithUnauthorizedStatus() {
        ResponseEntity<Object> response = exceptionHandler.handleAuthenticationException(
            new BadCredentialsException("Invalid credentials"), null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        ApiError body = assertInstanceOf(ApiError.class, response.getBody());
        assertEquals(HttpStatus.UNAUTHORIZED, body.getStatus());
        assertEquals("Invalid user Data", body.getMessage());
    }
}