package com.company.MiniBankWebAppByUsingRest.auth.controller;

import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.security.AuthenticationRequest;
import com.company.MiniBankWebAppByUsingRest.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginRestControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private LoginRestController loginRestController;

    @Test
    void createAuthenticationToken_ShouldReturnJwt_WhenCredentialsValid() {
        AuthenticationRequest request = new AuthenticationRequest();
        request.setUsername("john_doe");
        request.setPassword("secret123");

        Authentication authenticated = new UsernamePasswordAuthenticationToken("john_doe", null);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authenticated);
        when(jwtUtil.generateToken("john_doe")).thenReturn("jwt-token");

        ResponseEntity<ApiResponse<String>> response = loginRestController.createAuthenticationToken(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("jwt-token", response.getBody().getObj());
        verify(jwtUtil).generateToken("john_doe");
    }

    @Test
    void createAuthenticationToken_ShouldThrowInvalidAuthenticationException_WhenBadCredentials() {
        AuthenticationRequest request = new AuthenticationRequest();
        request.setUsername("john_doe");
        request.setPassword("wrong");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        InvalidAuthenticationException ex = assertThrows(InvalidAuthenticationException.class,
                () -> loginRestController.createAuthenticationToken(request));

        assertEquals("Invalid username or password.", ex.getMessage());
        verify(jwtUtil, never()).generateToken(anyString());
    }
}
