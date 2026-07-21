package com.basha.ecommerce.integration;

import com.basha.ecommerce.dto.LoginRequest;
import com.basha.ecommerce.dto.RegistrationRequest;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    private static final String AUTH_URL = "/api/auth";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    private String asJson(Object object) throws Exception {
        return objectMapper.writeValueAsString(object);
    }

    @Test
    void registerShouldCreateUserSuccessfully() throws Exception {

        RegistrationRequest request = RegistrationRequest.builder()
                .email("newuser@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()));

        assertEquals(1, userRepository.count());

        User savedUser = userRepository.findByEmail("newuser@example.com")
                .orElseThrow();

        assertAll(
                () -> assertEquals("newuser@example.com", savedUser.getEmail()),
                () -> assertEquals(Role.USER, savedUser.getRole()),
                () -> assertNotEquals("password123", savedUser.getPassword())
        );
    }

    @Test
    void registerShouldReturnConflictWhenEmailAlreadyExists() throws Exception {

        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(request)))
                .andExpect(status().isOk());

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void loginShouldAuthenticateSuccessfully() throws Exception {

        RegistrationRequest registrationRequest = RegistrationRequest.builder()
                .email("login@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(registrationRequest)))
                .andExpect(status().isOk());

        LoginRequest loginRequest = LoginRequest.builder()
                .email("login@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()));
    }

    @Test
    void loginShouldReturnUnauthorizedWhenPasswordIsIncorrect() throws Exception {

        RegistrationRequest registrationRequest = RegistrationRequest.builder()
                .email("user@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(registrationRequest)))
                .andExpect(status().isOk());

        LoginRequest loginRequest = LoginRequest.builder()
                .email("user@example.com")
                .password("wrongpassword")
                .build();

        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginShouldReturnUnauthorizedWhenUserDoesNotExist() throws Exception {

        LoginRequest loginRequest = LoginRequest.builder()
                .email("nouser@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerShouldReturnBadRequestWhenEmailIsInvalid() throws Exception {

        RegistrationRequest request = RegistrationRequest.builder()
                .email("invalid-email")
                .password("password123")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(request)))
                .andExpect(status().isBadRequest());

        assertEquals(0, userRepository.count());
    }

    @Test
    void registerShouldReturnBadRequestWhenPasswordIsBlank() throws Exception {

        RegistrationRequest request = RegistrationRequest.builder()
                .email("user@example.com")
                .password("")
                .build();

        mockMvc.perform(post(AUTH_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(asJson(request)))
                .andExpect(status().isBadRequest());

        assertEquals(0, userRepository.count());
    }
}
