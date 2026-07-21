package com.basha.ecommerce.service;

import com.basha.ecommerce.dto.AuthResponse;
import com.basha.ecommerce.dto.LoginRequest;
import com.basha.ecommerce.dto.RegistrationRequest;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.exception.UserAlreadyExistsException;
import com.basha.ecommerce.repository.UserRepository;
import com.basha.ecommerce.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "test@example.com";
    private static final String RAW_PASSWORD = "password123";
    private static final String ENCODED_PASSWORD = "encodedPassword";
    private static final String ACCESS_TOKEN = "access-token";
    private static final String REFRESH_TOKEN = "refresh-token";

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Captor
   private ArgumentCaptor<User> captor;

    @InjectMocks
    private AuthService authService;

    private RegistrationRequest registrationRequest;
    private LoginRequest loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        registrationRequest = new RegistrationRequest();
        registrationRequest.setEmail(EMAIL);
        registrationRequest.setPassword(RAW_PASSWORD);

        loginRequest = new LoginRequest();
        loginRequest.setEmail(EMAIL);
        loginRequest.setPassword(RAW_PASSWORD);

        user = new User();
        user.setEmail(EMAIL);
        user.setPassword(ENCODED_PASSWORD);
        user.setRole(Role.USER);
    }

    @Test
    @DisplayName("register - should register user, encode password and return token")
    void registerShouldSuccessfullyRegister() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(jwtService.generateAccessToken(EMAIL)).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(EMAIL)).thenReturn(REFRESH_TOKEN);

        AuthResponse response = authService.register(registrationRequest);

        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.getAccessToken());
        assertEquals(REFRESH_TOKEN, response.getRefreshToken());


        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals(EMAIL, saved.getEmail());
        assertEquals(ENCODED_PASSWORD, saved.getPassword());
        assertEquals(Role.USER, saved.getRole());

        verify(passwordEncoder).encode(RAW_PASSWORD);
        verify(jwtService).generateAccessToken(EMAIL);
        verify(jwtService).generateRefreshToken(EMAIL);
        verifyNoMoreInteractions(userRepository, passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("register - should throw when user already exists")
    void registerShouldThrowExceptionWhenUserAlreadyExists() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> authService.register(registrationRequest));
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("login - should authenticate and return token")
    void loginShouldSuccessfullyAuthenticateUser() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);
        when(jwtService.generateAccessToken(EMAIL)).thenReturn(ACCESS_TOKEN);
        when(jwtService.generateRefreshToken(EMAIL)).thenReturn(REFRESH_TOKEN);

        AuthResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals(ACCESS_TOKEN, response.getAccessToken());
        assertEquals(REFRESH_TOKEN, response.getRefreshToken());

        verify(passwordEncoder).matches(RAW_PASSWORD, ENCODED_PASSWORD);
        verify(jwtService).generateAccessToken(EMAIL);
        verify(jwtService).generateRefreshToken(EMAIL);
        verifyNoMoreInteractions(userRepository, passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("login - should throw BadCredentialsException when email not found")
    void loginShouldThrowExceptionWhenInvalidEmail() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> authService.login(loginRequest));
        verify(jwtService, never()).generateAccessToken(anyString());
        verify(jwtService, never()).generateRefreshToken(anyString());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    @DisplayName("login - should throw BadCredentialsException when password mismatch")
    void loginShouldThrowExceptionWhenInvalidPassword() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(loginRequest));
        verify(jwtService, never()).generateAccessToken(anyString());
        verify(jwtService, never()).generateRefreshToken(anyString());
        verify(passwordEncoder).matches(RAW_PASSWORD, ENCODED_PASSWORD);
    }
}