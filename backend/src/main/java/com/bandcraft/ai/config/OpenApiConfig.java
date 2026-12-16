package com.bandcraft.ai.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bandcraftOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("BandCraft AI REST API")
                        .version("0.1.0")
                        .description("Examiner-grade English Essay & IELTS Writing Grader API")
                        .contact(new Contact().name("BandCraft AI Engineering")));
    }
}
