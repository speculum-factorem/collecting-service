package com.greenhouse.mock.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "mock.device")
@Getter @Setter
public class DeviceProperties {

    private String macAddress = "AA:BB:CC:DD:EE:FF";
    private String firmwareVersion = "2.1.0";
    private Base base = new Base();

    @Getter @Setter
    public static class Base {
        private double airTemperature    = 24.0;
        private double soilTemperature   = 19.5;
        private double leafTemperature   = 22.0;
        private double airHumidity       = 68.0;
        private double soilMoisture      = 55.0;
        private double co2Concentration  = 900.0;
        private double ph                = 6.3;
        private double ec                = 2.2;
        private double waterFlowRate     = 1.8;
        private double waterPressure     = 2.1;
        private double waterLevel        = 75.0;
        private double outsideTemperature = 12.0;
        private double outsideHumidity   = 65.0;
        private double windSpeed         = 2.5;
    }
}
