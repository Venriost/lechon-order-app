package com.lechon.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(title = "Lechon Ordering API", version = "0.1.0",
        description = "Payment, ID verification, delivery and GPS are SIMULATED demo flows. No money moves, no real identity checks, no device location."),
    security = @SecurityRequirement(name = "supabase-jwt"))
@SecurityScheme(name = "supabase-jwt", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
