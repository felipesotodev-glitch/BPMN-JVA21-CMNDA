package com.bpmn.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bpmnOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BPMN Approval System API")
                        .description(
                                "Sistema BPMN de aprobaciones con 6 etapas, dashboard en tiempo real via WebSocket.\n\n"
                                        + "Etapas del proceso:\n"
                                        + "1. Validacion Automatica (ServiceTask)\n"
                                        + "2. Revision Inicial (UserTask)\n"
                                        + "3. Aprobacion Supervisor (UserTask)\n"
                                        + "4. Validacion Tecnica (ServiceTask)\n"
                                        + "5. Aprobacion Gerencia (UserTask)\n"
                                        + "6. Registro Final (ServiceTask)")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("BPMN Team")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local")));
    }
}
