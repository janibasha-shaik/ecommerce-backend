package com.basha.ecommerce.service;

import com.basha.ecommerce.dto.AuthResponse;
import com.basha.ecommerce.dto.LoginRequest;
import com.basha.ecommerce.dto.RefreshTokenRequest;
import com.basha.ecommerce.dto.RegistrationRequest;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.exception.UserAlreadyExistsException;
import com.basha.ecommerce.repository.UserRepository;
import com.basha.ecommerce.security.JwtService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class AuthService {

     private final JwtService jwtService;
     private final UserRepository userRepository;
     private final PasswordEncoder passwordEncoder;
     public AuthService(JwtService jwtService, UserRepository userRepository, PasswordEncoder passwordEncoder) {
         this.jwtService = jwtService;
         this.userRepository = userRepository;
         this.passwordEncoder = passwordEncoder;
     }
    public AuthResponse refreshToken(RefreshTokenRequest request){

        String refreshToken = request.getRefreshToken();



        String email = jwtService.extractUsername(refreshToken);
        if(!jwtService.isTokenValid(refreshToken,email)){
            throw new BadCredentialsException("Invalid refresh token");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid refresh token"));

        String newAccessToken =
                jwtService.generateAccessToken(user.getEmail());

        return new AuthResponse(newAccessToken, refreshToken);
    }
    @Transactional
    public AuthResponse register(RegistrationRequest request){
        String email = request.getEmail()
                .trim()
                .toLowerCase();
         if(userRepository.existsByEmail(email)){
             throw new UserAlreadyExistsException("Email Already Exists");

         }
         String password= passwordEncoder.encode(request.getPassword());
         User user=new User();
         user.setEmail(email);
         user.setPassword(password);
         user.setRole(Role.USER);


         User savedUser = userRepository.save(user);
         log.info("Registration successful Email={}",savedUser.getEmail());
        String accessToken =
                jwtService.generateAccessToken(savedUser.getEmail());

        String refreshToken =
                jwtService.generateRefreshToken(savedUser.getEmail());

        return new AuthResponse(accessToken, refreshToken);

    }
    public AuthResponse login(LoginRequest request){
         String email = request.getEmail()
                 .trim()
                 .toLowerCase();

         User user = userRepository.findByEmail(email)
                            .orElseThrow(()->

                              new BadCredentialsException("Invalid email or password"));
         if(!passwordEncoder.matches(request.getPassword(),user.getPassword())){
             log.warn("Invalid login attempt Email={}",request.getEmail());
             throw new BadCredentialsException("Invalid email or password");
         }
         log.info("Login successful Email={}",user.getEmail());
        String accessToken =
                jwtService.generateAccessToken(user.getEmail());

        String refreshToken =
                jwtService.generateRefreshToken(user.getEmail());

        return new AuthResponse(accessToken, refreshToken);

    }
}
