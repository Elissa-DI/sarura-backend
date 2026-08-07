package com.sarura.user_management.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI userManagementOpenAPI() {

        return  new OpenAPI().info(
                new Info()
                        .title("User Management Service")
                        .description("User Management and Authentication APIs documentation")
                        .version("1.0")


        ).externalDocs(
                new ExternalDocumentation().description("User Management APIs")
        ).components(
                new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                )
        ).addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
