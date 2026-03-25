package com.greenhouse.monitoring.controller;

import com.greenhouse.monitoring.dto.SensorDataRequest;
import com.greenhouse.monitoring.dto.SensorDataResponse;
import com.greenhouse.monitoring.service.SensorDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Sensor Data", description = "Приём и получение показаний датчиков с ESP32")
public class SensorDataController {

    private final SensorDataService sensorDataService;

    @Operation(
        summary = "Принять показания датчиков",
        description = "ESP32 отправляет показания всех подключённых датчиков. " +
                      "Устройство регистрируется автоматически по MAC-адресу. " +
                      "Данные сохраняются в БД и рассылаются через WebSocket."
    )
    @ApiResponse(responseCode = "200", description = "Данные сохранены")
    @ApiResponse(responseCode = "400", description = "Отсутствует macAddress или невалидные данные")
    @PostMapping("/data")
    public ResponseEntity<SensorDataResponse> ingestData(@Valid @RequestBody SensorDataRequest request) {
        return ResponseEntity.ok(sensorDataService.ingestData(request));
    }

    @Operation(
        summary = "Последние показания устройства",
        description = "Возвращает самую свежую запись с датчиков для указанного устройства."
    )
    @ApiResponse(responseCode = "200", description = "Показания найдены")
    @ApiResponse(responseCode = "404", description = "Данных для устройства ещё нет")
    @GetMapping("/{deviceId}/latest")
    public ResponseEntity<SensorDataResponse> getLatest(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId) {
        return sensorDataService.getLatestData(deviceId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(
        summary = "Показания за последние N минут",
        description = "Возвращает все записи с датчиков за указанный временной интервал."
    )
    @ApiResponse(responseCode = "200", description = "Список показаний")
    @GetMapping("/{deviceId}/recent")
    public ResponseEntity<List<SensorDataResponse>> getRecent(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId,
            @Parameter(description = "Глубина выборки в минутах", example = "30")
            @RequestParam(defaultValue = "30") int minutes) {
        return ResponseEntity.ok(sensorDataService.getRecentData(deviceId, minutes));
    }

    @Operation(
        summary = "История показаний (постранично)",
        description = "Возвращает полную историю показаний устройства с пагинацией, " +
                      "отсортированную по убыванию времени."
    )
    @ApiResponse(responseCode = "200", description = "Страница с показаниями")
    @GetMapping("/{deviceId}/history")
    public ResponseEntity<Page<SensorDataResponse>> getHistory(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId,
            @Parameter(description = "Номер страницы (с 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Размер страницы", example = "50")
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(sensorDataService.getDeviceHistory(deviceId, page, size));
    }

    @Operation(
        summary = "Показания за период",
        description = "Возвращает показания в указанном диапазоне дат, отсортированные по возрастанию времени."
    )
    @ApiResponse(responseCode = "200", description = "Список показаний за период")
    @GetMapping("/{deviceId}/range")
    public ResponseEntity<List<SensorDataResponse>> getRange(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId,
            @Parameter(description = "Начало периода (ISO-8601)", example = "2026-03-25T00:00:00")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @Parameter(description = "Конец периода (ISO-8601)", example = "2026-03-25T23:59:59")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(sensorDataService.getDeviceDataInRange(deviceId, from, to));
    }
}
