package com.company.MiniBankWebAppByUsingRest.security;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuth2LoginSuccessHandlerTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private Authentication authentication;

    @Mock
    private OAuth2User oAuth2User;

    @Test
    void onAuthenticationSuccess_ShouldRedirectWithToken_WhenEmailPresent() throws Exception {
        OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(jwtUtil, "http://localhost:8081");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(authentication.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn("user@example.com");
        when(jwtUtil.generateToken("user@example.com")).thenReturn("jwt-token-123");

        handler.onAuthenticationSuccess(request, response, authentication);

        assertEquals(
                "http://localhost:8081/minibankrestclient/customer.html?token=jwt-token-123",
                response.getRedirectedUrl()
        );
    }

    @Test
    void onAuthenticationSuccess_ShouldReturnUnauthorized_WhenEmailMissing() throws Exception {
        OAuth2LoginSuccessHandler handler = new OAuth2LoginSuccessHandler(jwtUtil, "http://localhost:8081");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(authentication.getPrincipal()).thenReturn(oAuth2User);
        when(oAuth2User.getAttribute("email")).thenReturn(null);

        handler.onAuthenticationSuccess(request, response, authentication);

        assertEquals(HttpServletResponse.SC_UNAUTHORIZED, response.getStatus());
        verify(jwtUtil, never()).generateToken(anyString());
    }
}
