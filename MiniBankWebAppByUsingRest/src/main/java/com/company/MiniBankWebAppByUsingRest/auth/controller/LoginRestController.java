package com.company.MiniBankWebAppByUsingRest.auth.controller;

import com.company.MiniBankByUsingSpring.exception.InvalidAuthenticationException;
import com.company.MiniBankWebAppByUsingRest.common.dto.ApiResponse;
import com.company.MiniBankWebAppByUsingRest.security.AuthenticationRequest;
import com.company.MiniBankWebAppByUsingRest.security.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginRestController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public LoginRestController(AuthenticationManager authenticationManager, JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/api/authenticate")
    public ResponseEntity<ApiResponse<String>> createAuthenticationToken(
            @Valid @RequestBody AuthenticationRequest authRequest) {
        final Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            authRequest.getUsername(),
                            authRequest.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            throw new InvalidAuthenticationException("Invalid username or password.", e);
        }

        final String jwt = jwtUtil.generateToken(authentication.getName());

        return ResponseEntity.ok(ApiResponse.of(jwt, "JWT is created!"));
    }
}
