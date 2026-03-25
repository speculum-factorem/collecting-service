package com.greenhouse.monitoring.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * JSON-формат, который ESP32 отправляет на сервер.
 * Все поля кроме macAddress опциональны — ESP32 отправляет только те датчики, которые подключены.
 */
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SensorDataRequest {

    @NotBlank(message = "MAC address is required")
    private String macAddress;

    private String firmwareVersion;

    // Температура
    private Double airTemperature;
    private Double soilTemperature;
    private Double leafTemperature;

    // Влажность
    private Double airHumidity;
    private Double soilMoisture;

    // Газы
    private Double co2Concentration;

    // Свет
    private Double lightIntensity;
    private Double parRadiation;

    // Питание растений
    private Double ph;
    private Double ec;

    // Вода
    private Double waterFlowRate;
    private Double waterPressure;
    private Double waterLevel;

    // Внешние условия
    private Double outsideTemperature;
    private Double outsideHumidity;
    private Double windSpeed;
}
