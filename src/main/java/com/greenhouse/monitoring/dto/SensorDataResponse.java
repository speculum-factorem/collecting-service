package com.greenhouse.monitoring.dto;

import com.greenhouse.monitoring.model.SensorData;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SensorDataResponse {

    private Long id;
    private Long deviceId;
    private String deviceName;
    private LocalDateTime timestamp;

    private Double airTemperature;
    private Double soilTemperature;
    private Double leafTemperature;
    private Double airHumidity;
    private Double soilMoisture;
    private Double co2Concentration;
    private Double lightIntensity;
    private Double parRadiation;
    private Double ph;
    private Double ec;
    private Double waterFlowRate;
    private Double waterPressure;
    private Double waterLevel;
    private Double outsideTemperature;
    private Double outsideHumidity;
    private Double windSpeed;

    public static SensorDataResponse from(SensorData data) {
        return SensorDataResponse.builder()
                .id(data.getId())
                .deviceId(data.getDevice().getId())
                .deviceName(data.getDevice().getName())
                .timestamp(data.getTimestamp())
                .airTemperature(data.getAirTemperature())
                .soilTemperature(data.getSoilTemperature())
                .leafTemperature(data.getLeafTemperature())
                .airHumidity(data.getAirHumidity())
                .soilMoisture(data.getSoilMoisture())
                .co2Concentration(data.getCo2Concentration())
                .lightIntensity(data.getLightIntensity())
                .parRadiation(data.getParRadiation())
                .ph(data.getPh())
                .ec(data.getEc())
                .waterFlowRate(data.getWaterFlowRate())
                .waterPressure(data.getWaterPressure())
                .waterLevel(data.getWaterLevel())
                .outsideTemperature(data.getOutsideTemperature())
                .outsideHumidity(data.getOutsideHumidity())
                .windSpeed(data.getWindSpeed())
                .build();
    }
}
