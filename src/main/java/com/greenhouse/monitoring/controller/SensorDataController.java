package com.greenhouse.monitoring.controller;

import com.greenhouse.monitoring.dto.SensorDataRequest;
import com.greenhouse.monitoring.dto.SensorDataResponse;
import com.greenhouse.monitoring.service.SensorDataService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sensors")
@RequiredArgsConstructor
public class SensorDataController {

    private final SensorDataService sensorDataService;

    /**
     * POST /api/sensors/data — ESP32 отправляет показания датчиков.
     */
    @PostMapping("/data")
    public ResponseEntity<SensorDataResponse> ingestData(@Valid @RequestBody SensorDataRequest request) {
        return ResponseEntity.ok(sensorDataService.ingestData(request));
    }

    /**
     * GET /api/sensors/{deviceId}/latest — последние показания устройства.
     */
    @GetMapping("/{deviceId}/latest")
    public ResponseEntity<SensorDataResponse> getLatest(@PathVariable Long deviceId) {
        return sensorDataService.getLatestData(deviceId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/sensors/{deviceId}/recent?minutes=30 — данные за последние N минут.
     */
    @GetMapping("/{deviceId}/recent")
    public ResponseEntity<List<SensorDataResponse>> getRecent(
            @PathVariable Long deviceId,
            @RequestParam(defaultValue = "30") int minutes) {
        return ResponseEntity.ok(sensorDataService.getRecentData(deviceId, minutes));
    }

    /**
     * GET /api/sensors/{deviceId}/history?page=0&size=50 — постраничная история.
     */
    @GetMapping("/{deviceId}/history")
    public ResponseEntity<Page<SensorDataResponse>> getHistory(
            @PathVariable Long deviceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(sensorDataService.getDeviceHistory(deviceId, page, size));
    }

    /**
     * GET /api/sensors/{deviceId}/range?from=...&to=... — данные за период.
     */
    @GetMapping("/{deviceId}/range")
    public ResponseEntity<List<SensorDataResponse>> getRange(
            @PathVariable Long deviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(sensorDataService.getDeviceDataInRange(deviceId, from, to));
    }
}
