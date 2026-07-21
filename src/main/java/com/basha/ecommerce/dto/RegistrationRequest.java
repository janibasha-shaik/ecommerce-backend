package com.basha.ecommerce.dto;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegistrationRequest {


    @NotBlank
    @Email
    private String email;
    @Size(min = 6)
    @NotBlank
    private String password;
}
