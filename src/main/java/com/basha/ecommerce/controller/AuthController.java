package com.basha.ecommerce.controller;


import com.basha.ecommerce.dto.AuthResponse;
import com.basha.ecommerce.dto.LoginRequest;
import com.basha.ecommerce.dto.RefreshTokenRequest;
import com.basha.ecommerce.dto.RegistrationRequest;
import com.basha.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(
        name = "Authentication",
        description = "User registration and login APIs"
)
@RequestMapping("/api")
public class AuthController {

    private AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    @PostMapping("/auth/register")
    @Operation(
            summary = "Register new user",
            description = "Creates a new user account"
    )
    public AuthResponse register(@Valid @RequestBody RegistrationRequest request){

        return authService.register(request);
    }
    @PostMapping("/auth/login")
    @Operation(
            summary = "Login user",
            description = "Authenticates user and returns JWT token"
    )
    public AuthResponse login(@Valid @RequestBody LoginRequest request){
        return authService.login(request);
    }
    @PostMapping("/auth/refresh")
    @Operation(
            summary = "Refresh access token",
            description = "Generates a new access token using refresh token."
    )
    public AuthResponse refreshToken(
            @Valid
            @RequestBody RefreshTokenRequest request){

        return authService.refreshToken(request);
    }
}
