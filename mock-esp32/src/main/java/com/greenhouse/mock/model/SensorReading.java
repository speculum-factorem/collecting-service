package com.greenhouse.mock.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

/**
 * JSON-ответ ESP32 на GET /sensor-data.
 * Поля освещённости (lightIntensity, parRadiation) отсутствуют намеренно —
 * симулируем ESP32 без датчиков света.
 */
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SensorReading {

    private String macAddress;
    private String firmwareVersion;

    // Температура
    private Double airTemperature;       // °C
    private Double soilTemperature;      // °C
    private Double leafTemperature;      // °C

    // Влажность
    private Double airHumidity;          // %
    private Double soilMoisture;         // %

    // Газы
    private Double co2Concentration;     // ppm

    // Питание растений (НЕТ lightIntensity / parRadiation)
    private Double ph;
    private Double ec;                   // mS/cm

    // Вода
    private Double waterFlowRate;        // л/мин
    private Double waterPressure;        // бар
    private Double waterLevel;           // %

    // Внешние условия
    private Double outsideTemperature;   // °C
    private Double outsideHumidity;      // %
    private Double windSpeed;            // м/с
}
