package com.greenhouse.monitoring.config;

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
    public OpenAPI greenhouseOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Greenhouse Monitoring API")
                        .description("Сервер сбора данных с теплицы на базе ESP32. " +
                                "Периодически опрашивает ESP32-устройства через GET и сохраняет показания в PostgreSQL.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Greenhouse Monitoring")
                                .email("admin@greenhouse.local")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local")));
    }
}
