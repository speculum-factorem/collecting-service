package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.config.PollerProperties;
import com.greenhouse.monitoring.dto.SensorDataRequest;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Периодически опрашивает каждое зарегистрированное ESP32 устройство
 * через GET /sensor-data и передаёт полученные данные в SensorDataService.
 *
 * Такой подход (сервер тянет данные) используется как альтернатива
 * стандартному push-режиму (ESP32 сам POST-ит на сервер).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class Esp32PollerService {

    private final PollerProperties pollerProperties;
    private final RestTemplate restTemplate;
    private final SensorDataService sensorDataService;

    @PostConstruct
    public void logConfig() {
        if (!pollerProperties.isEnabled()) {
            log.info("ESP32 poller is DISABLED");
            return;
        }
        log.info("ESP32 poller started — interval={}ms, devices={}",
                pollerProperties.getIntervalMs(),
                pollerProperties.getDevices().stream()
                        .map(d -> d.getName() + "@" + d.getUrl())
                        .toList());
    }

    /**
     * Запускается каждые {@code esp32.poller.interval-ms} миллисекунд.
     * fixedDelayString позволяет читать интервал из конфига.
     */
    @Scheduled(fixedDelayString = "${esp32.poller.interval-ms:15000}")
    public void pollAllDevices() {
        if (!pollerProperties.isEnabled()) {
            return;
        }

        for (PollerProperties.DeviceEndpoint device : pollerProperties.getDevices()) {
            pollDevice(device);
        }
    }

    private void pollDevice(PollerProperties.DeviceEndpoint device) {
        String url = device.getUrl() + "/sensor-data";
        try {
            SensorDataRequest reading = restTemplate.getForObject(url, SensorDataRequest.class);

            if (reading == null) {
                log.warn("[{}] GET {} returned null body", device.getName(), url);
                return;
            }

            if (reading.getMacAddress() == null || reading.getMacAddress().isBlank()) {
                log.warn("[{}] Response missing macAddress, skipping", device.getName());
                return;
            }

            sensorDataService.ingestData(reading);

            log.debug("[{}] Polled OK — mac={}, airTemp={}°C, CO2={} ppm, pH={}",
                    device.getName(),
                    reading.getMacAddress(),
                    reading.getAirTemperature(),
                    reading.getCo2Concentration(),
                    reading.getPh());

        } catch (ResourceAccessException e) {
            log.warn("[{}] Device unreachable at {}: {}", device.getName(), url, e.getMessage());
        } catch (Exception e) {
            log.error("[{}] Unexpected error polling {}: {}", device.getName(), url, e.getMessage(), e);
        }
    }
}
