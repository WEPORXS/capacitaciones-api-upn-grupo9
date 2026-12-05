package com.upn.capacitaciones.api.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CapacitaLab API - Plataforma de Capacitación Segura con IA")
                        .version("1.0.0")
                        .description("Documentación OpenAPI 3 de recursos REST, parámetros, códigos de respuesta, paginación JPQL, transacciones ACID y seguridad OAuth2 JWT (RBAC: ADMIN, CREADOR, ALUMNO).")
                        .contact(new Contact()
                                .name("Grupo 09 · Ingeniería de Sistemas Computacionales (UPN)")
                                .email("admin@upn.edu.pe")))
                .servers(List.of(
                        new Server().url("http://localhost:8088").description("Servidor API REST Local (Spring Boot)")
                ))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Ingrese el token JWT obtenido en POST /api/v1/auth/login")));
    }
}
