package com.greenhouse.monitoring.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Конфигурация polling-а ESP32 устройств.
 * Задаётся в application.yml:
 *
 * esp32:
 *   poller:
 *     enabled: true
 *     interval-ms: 15000
 *     devices:
 *       - url: http://localhost:8081
 *         name: MockESP32-1
 */
@Component
@ConfigurationProperties(prefix = "esp32.poller")
@Getter @Setter
public class PollerProperties {

    private boolean enabled = true;
    private long intervalMs = 15_000;
    private List<DeviceEndpoint> devices = new ArrayList<>();

    @Getter @Setter
    public static class DeviceEndpoint {
        /** Базовый URL устройства, например http://192.168.1.100 */
        private String url;
        /** Отображаемое имя для логов */
        private String name = "ESP32";
    }
}
