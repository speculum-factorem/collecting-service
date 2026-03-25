package com.greenhouse.monitoring.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sensor_data", indexes = {
    @Index(name = "idx_sensor_data_device_timestamp", columnList = "device_id, timestamp"),
    @Index(name = "idx_sensor_data_timestamp", columnList = "timestamp")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SensorData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    private LocalDateTime timestamp;

    // === Температура ===
    private Double airTemperature;       // °C — температура воздуха
    private Double soilTemperature;      // °C — температура почвы
    private Double leafTemperature;      // °C — температура листа (ИК-датчик)

    // === Влажность ===
    private Double airHumidity;          // % — относительная влажность воздуха
    private Double soilMoisture;         // % — влажность почвы

    // === Газы ===
    private Double co2Concentration;     // ppm — концентрация CO2

    // === Свет ===
    private Double lightIntensity;       // lux — освещённость
    private Double parRadiation;         // µmol/m²/s — фотосинтетически активная радиация

    // === Питание растений ===
    private Double ph;                   // pH раствора/почвы
    private Double ec;                   // mS/cm — электропроводность (концентрация солей)

    // === Вода ===
    private Double waterFlowRate;        // л/мин — расход воды
    private Double waterPressure;        // бар — давление воды
    private Double waterLevel;           // % — уровень воды в резервуаре

    // === Внешние условия ===
    private Double outsideTemperature;   // °C — внешняя температура
    private Double outsideHumidity;      // % — внешняя влажность
    private Double windSpeed;            // м/с — скорость ветра

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
