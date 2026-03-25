package com.greenhouse.mock.controller;

import com.greenhouse.mock.config.DeviceProperties;
import com.greenhouse.mock.model.SensorReading;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Random;

/**
 * Симулирует HTTP-интерфейс ESP32.
 *
 * GET /sensor-data  — текущие показания всех датчиков (кроме света)
 * GET /status       — состояние устройства
 */
@RestController
@RequestMapping
@RequiredArgsConstructor
@Slf4j
public class SensorController {

    private final DeviceProperties props;
    private final Random random = new Random();

    /**
     * Основной endpoint — возвращает показания датчиков.
     * Каждый вызов генерирует значения, слегка колеблющиеся вокруг базовых,
     * имитируя реальный физический процесс.
     */
    @GetMapping("/sensor-data")
    public ResponseEntity<SensorReading> getSensorData() {
        DeviceProperties.Base b = props.getBase();

        SensorReading reading = SensorReading.builder()
                .macAddress(props.getMacAddress())
                .firmwareVersion(props.getFirmwareVersion())

                // Температура ±0.5°C
                .airTemperature(round(jitter(b.getAirTemperature(), 0.5)))
                .soilTemperature(round(jitter(b.getSoilTemperature(), 0.3)))
                .leafTemperature(round(jitter(b.getLeafTemperature(), 0.4)))

                // Влажность ±3%
                .airHumidity(round(clamp(jitter(b.getAirHumidity(), 3.0), 0, 100)))
                .soilMoisture(round(clamp(jitter(b.getSoilMoisture(), 2.0), 0, 100)))

                // CO2 ±50 ppm
                .co2Concentration(round(clamp(jitter(b.getCo2Concentration(), 50.0), 300, 2000)))

                // Питательный раствор
                .ph(round(clamp(jitter(b.getPh(), 0.1), 4.0, 9.0)))
                .ec(round(clamp(jitter(b.getEc(), 0.1), 0.1, 5.0)))

                // Вода
                .waterFlowRate(round(clamp(jitter(b.getWaterFlowRate(), 0.2), 0.0, 10.0)))
                .waterPressure(round(clamp(jitter(b.getWaterPressure(), 0.1), 0.5, 5.0)))
                .waterLevel(round(clamp(jitter(b.getWaterLevel(), 1.0), 0, 100)))

                // Внешние условия
                .outsideTemperature(round(jitter(b.getOutsideTemperature(), 1.0)))
                .outsideHumidity(round(clamp(jitter(b.getOutsideHumidity(), 3.0), 0, 100)))
                .windSpeed(round(clamp(jitter(b.getWindSpeed(), 0.5), 0.0, 30.0)))

                .build();

        log.debug("Sensor data requested → airTemp={}, CO2={}, pH={}",
                reading.getAirTemperature(),
                reading.getCo2Concentration(),
                reading.getPh());

        return ResponseEntity.ok(reading);
    }

    /**
     * Статус устройства — упрощённый healthcheck.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(Map.of(
                "mac", props.getMacAddress(),
                "firmware", props.getFirmwareVersion(),
                "status", "ONLINE",
                "uptimeSeconds", System.currentTimeMillis() / 1000
        ));
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    /** Добавляет случайное отклонение ±amplitude. */
    private double jitter(double base, double amplitude) {
        return base + (random.nextDouble() * 2 - 1) * amplitude;
    }

    /** Ограничивает значение в диапазоне [min, max]. */
    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Округляет до 2 знаков. */
    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
