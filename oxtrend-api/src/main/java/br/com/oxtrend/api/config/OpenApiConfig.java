package br.com.oxtrend.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME_NAME = "bearerAuth";
    public static final String IOT_API_KEY_SCHEME_NAME = "iotApiKey";

    @Bean
    public OpenAPI oxtrendOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("OxTrend API — Monitoramento Inteligente de Gases")
                        .version("v1.0.0")
                        .description("""
                                API REST SaaS Multi-Tenant do projeto OxTrend (PIBITI/PIBIC 2026 - IFCE).
                                Responsável pela gestão de empresas, setores, usuários, ativos monitorados,
                                ingestão de telemetria IoT (AWS Lambda/ESP32) e alertas inteligentes com IA.
                                """)
                        .contact(new Contact()
                                .name("Equipe OxTrend — IFCE")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Cole aqui apenas o accessToken obtido em POST /api/v1/auth/login"))
                        .addSecuritySchemes(IOT_API_KEY_SCHEME_NAME, new SecurityScheme()
                                .name("X-OxTrend-Api-Key")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .description("Chave Machine-to-Machine utilizada pela AWS Lambda e pelo serviço de IA")));
    }
}
