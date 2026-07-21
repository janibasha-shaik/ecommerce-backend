package com.basha.ecommerce.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {

        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("E-Commerce Backend API")
                        .version("v1.0.0")
                        .description("""
                                A production-style Spring Boot REST API for an E-Commerce platform.

                                Features:
                                • JWT Authentication & Authorization
                                • Product Management
                                • Shopping Cart Management
                                • Order Management
                                • Bean Validation
                                • Global Exception Handling
                                • Unit, Controller & Integration Testing
                                """)
                        .contact(new Contact()
                                .name("Jani Basha")
                                .email("bashashaikh7788@gmail.com")
                                .url("https://github.com/janibasha-shaik"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}