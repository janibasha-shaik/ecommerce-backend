package com.basha.ecommerce.dto;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse{
   private String accessToken;
    private String refreshToken;
}
