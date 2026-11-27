package com.udea.clima.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI climaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Clima API")
                .description("API RESTful para consultar y registrar el clima de ciudades. "
                        + "Usa HATEOAS (HAL), versionamiento por URI (/api/v1, /api/v2), "
                        + "paginación y cache con Redis.")
                .version("v1, v2")
                .contact(new Contact().name("Equipo 1 - Arquitectura de Software UdeA"))
                .license(new License().name("MIT")));
    }

    @Bean
    public GroupedOpenApi apiV1() {
        return GroupedOpenApi.builder().group("v1").pathsToMatch("/api/v1/**").build();
    }

    @Bean
    public GroupedOpenApi apiV2() {
        return GroupedOpenApi.builder().group("v2").pathsToMatch("/api/v2/**").build();
    }
}
