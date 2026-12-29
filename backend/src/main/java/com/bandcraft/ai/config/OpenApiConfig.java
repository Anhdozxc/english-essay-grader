package com.bandcraft.ai.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bandcraftOpenApi() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste JWT accessToken obtained from /api/auth/login or /api/auth/register")))
                .info(new Info()
                        .title("BandCraft AI REST API")
                        .version("0.2.0")
                        .description("Examiner-grade English Essay & IELTS Writing Grader API")
                        .contact(new Contact().name("BandCraft AI Engineering")));
    }
}
