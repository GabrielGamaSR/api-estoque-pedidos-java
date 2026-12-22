package br.com.gabrielgama.estoque.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentação OpenAPI: Swagger UI em /swagger-ui.html, JSON em /v3/api-docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI openAPI() {
        return new OpenAPI()
                // URL relativa: o Swagger chama a mesma origem (https na demo,
                // localhost no dev), sem mixed content.
                .servers(List.of(new Server().url("/")))
                .info(new Info()
                        .title("API de Estoque e Pedidos")
                        .description("Produtos, estoque e pedidos com total calculado no servidor. "
                                + "Leitura pública (GET); escrita protegida por JWT — faça login em "
                                + "POST /api/auth/login e use o botão Authorize com o token retornado.")
                        .version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token obtido em POST /api/auth/login")));
    }
}
