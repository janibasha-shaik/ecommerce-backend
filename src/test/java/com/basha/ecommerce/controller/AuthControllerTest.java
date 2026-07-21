package com.basha.ecommerce.controller;

import com.basha.ecommerce.dto.AuthResponse;
import com.basha.ecommerce.dto.LoginRequest;
import com.basha.ecommerce.dto.RefreshTokenRequest;
import com.basha.ecommerce.dto.RegistrationRequest;
import com.basha.ecommerce.exception.UserAlreadyExistsException;
import com.basha.ecommerce.security.CustomUserDetailsService;
import com.basha.ecommerce.security.JwtAuthenticationFilter;
import com.basha.ecommerce.security.JwtService;
import com.basha.ecommerce.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private AuthService authService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerShouldReturnAuthResponseWhenValidDataProvided() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("password123")
                .build();

        AuthResponse authResponse = new AuthResponse(
                "access_token_here",
                "refresh_token_here"
        );

        when(authService.register(any(RegistrationRequest.class))).thenReturn(authResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access_token_here"))
                .andExpect(jsonPath("$.refreshToken").value("refresh_token_here"));

        verify(authService).register(any(RegistrationRequest.class));
    }

    @Test
    void registerShouldThrowExceptionWhenEmailAlreadyExists() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("password123")
                .build();

        when(authService.register(any(RegistrationRequest.class)))
                .thenThrow(new UserAlreadyExistsException("User already exists with email: user@example.com"));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isConflict());

        verify(authService).register(any(RegistrationRequest.class));
    }

    @Test
    void registerShouldReturn400WhenEmailIsBlank() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("")
                .password("password123")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void registerShouldReturn400WhenEmailIsInvalid() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("invalid-email")
                .password("password123")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void registerShouldReturn400WhenPasswordIsBlank() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void registerShouldReturn400WhenPasswordLessThan6Characters() throws Exception {
        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("pass")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void loginShouldReturnAuthResponseWhenValidCredentialsProvided() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .email("user@example.com")
                .password("password123")
                .build();

        AuthResponse authResponse = new AuthResponse(
                "access_token_here",
                "refresh_token_here"
        );
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access_token_here"))
                .andExpect(jsonPath("$.refreshToken").value("refresh_token_here"));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void loginShouldThrowExceptionWhenInvalidCredentialsProvided() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .email("user@example.com")
                .password("wrongpassword")
                .build();

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid email or password"));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isUnauthorized());

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void loginShouldReturn400WhenEmailIsBlank() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .email("")
                .password("password123")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void loginShouldReturn400WhenPasswordIsBlank() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .email("user@example.com")
                .password("")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void loginShouldReturn400WhenPasswordLessThan6Characters() throws Exception {
        LoginRequest request = LoginRequest.builder()
                .email("user@example.com")
                .password("pass")
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
    @Test
    void refreshTokenShouldReturnNewAccessToken() throws Exception {

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh_token_here");

        AuthResponse response = new AuthResponse(
                "new_access_token",
                "refresh_token_here"
        );

        when(authService.refreshToken(any(RefreshTokenRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new_access_token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh_token_here"));

        verify(authService).refreshToken(any(RefreshTokenRequest.class));
    }
    @Test
    void refreshTokenShouldReturn401WhenRefreshTokenIsInvalid() throws Exception {

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("invalid-token");

        when(authService.refreshToken(any(RefreshTokenRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid refresh token"));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(authService).refreshToken(any(RefreshTokenRequest.class));
    }
    @Test
    void refreshTokenShouldReturn400WhenRefreshTokenIsBlank() throws Exception {

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("");

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
}
