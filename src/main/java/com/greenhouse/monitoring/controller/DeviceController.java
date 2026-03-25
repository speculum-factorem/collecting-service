package com.greenhouse.monitoring.controller;

import com.greenhouse.monitoring.dto.DeviceResponse;
import com.greenhouse.monitoring.dto.DeviceUpdateRequest;
import com.greenhouse.monitoring.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
@Tag(name = "Devices", description = "Управление ESP32-устройствами")
public class DeviceController {

    private final DeviceService deviceService;

    @Operation(
        summary = "Список всех устройств",
        description = "Возвращает все зарегистрированные ESP32-устройства с их текущим статусом."
    )
    @ApiResponse(responseCode = "200", description = "Список устройств")
    @GetMapping
    public ResponseEntity<List<DeviceResponse>> getAllDevices() {
        List<DeviceResponse> devices = deviceService.getAllDevices()
                .stream()
                .map(DeviceResponse::from)
                .toList();
        return ResponseEntity.ok(devices);
    }

    @Operation(
        summary = "Получить устройство по ID"
    )
    @ApiResponse(responseCode = "200", description = "Устройство найдено")
    @ApiResponse(responseCode = "404", description = "Устройство не найдено")
    @GetMapping("/{id}")
    public ResponseEntity<DeviceResponse> getDevice(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(DeviceResponse.from(deviceService.getDeviceById(id)));
    }

    @Operation(
        summary = "Обновить устройство",
        description = "Изменяет отображаемое имя и/или расположение устройства."
    )
    @ApiResponse(responseCode = "200", description = "Устройство обновлено")
    @ApiResponse(responseCode = "404", description = "Устройство не найдено")
    @PutMapping("/{id}")
    public ResponseEntity<DeviceResponse> updateDevice(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long id,
            @RequestBody DeviceUpdateRequest request) {
        return ResponseEntity.ok(DeviceResponse.from(deviceService.updateDevice(id, request)));
    }

    @Operation(
        summary = "Удалить устройство",
        description = "Удаляет устройство и все связанные с ним данные датчиков и команды."
    )
    @ApiResponse(responseCode = "204", description = "Устройство удалено")
    @ApiResponse(responseCode = "404", description = "Устройство не найдено")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDevice(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long id) {
        deviceService.deleteDevice(id);
        return ResponseEntity.noContent().build();
    }
}
