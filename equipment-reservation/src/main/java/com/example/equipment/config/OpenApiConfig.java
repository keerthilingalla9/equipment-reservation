package com.example.equipment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI equipmentOpenAPI() {

        return new OpenAPI()
                .info(new io.swagger.v3.oas.models.info.Info().title("Equipment Reservation API")
                        .description("Equipment inventory and reservation management").version("1.0"))

                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))

                .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }
}
