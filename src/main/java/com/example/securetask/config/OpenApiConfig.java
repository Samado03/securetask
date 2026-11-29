package com.example.securetask.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Documentation OpenAPI : bouton "Authorize" dans Swagger UI pour coller le jeton JWT. */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "SecureTask API",
        version = "1.0.0",
        description = "API REST sécurisée de gestion de tâches - projet final DevSecOps"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
