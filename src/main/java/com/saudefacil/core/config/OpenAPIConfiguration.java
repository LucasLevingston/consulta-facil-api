package com.saudefacil.core.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Saúde Fácil API", version = "1.0.0", description = "API para agendamento de consultas e atendimentos de saúde com autenticação JWT", contact = @Contact(name = "Saúde Fácil Team", email = "suporte@example.com")), servers = {
        @Server(url = "http://localhost:8080/api/v1", description = "Local Development Server"),
        @Server(url = "/v1", description = "Este servidor")
})
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT", description = "JWT token para autenticação")
public class OpenAPIConfiguration {
}
