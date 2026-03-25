package com.greenhouse.monitoring.controller;

import com.greenhouse.monitoring.dto.ActuatorCommandRequest;
import com.greenhouse.monitoring.dto.ActuatorCommandResponse;
import com.greenhouse.monitoring.service.ActuatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actuators")
@RequiredArgsConstructor
@Tag(name = "Actuators", description = "Управление исполнительными механизмами теплицы")
public class ActuatorController {

    private final ActuatorService actuatorService;

    @Operation(
        summary = "Создать команду",
        description = "Отправляет команду на исполнительный механизм устройства. " +
                      "Команда сохраняется со статусом PENDING и рассылается через WebSocket. " +
                      "Доступные типы: VENTILATION, HEATING, IRRIGATION, LIGHTING, " +
                      "CO2_SUPPLY, SHADING, FOGGING, FERTILIZER_PUMP."
    )
    @ApiResponse(responseCode = "200", description = "Команда создана")
    @ApiResponse(responseCode = "400", description = "Невалидный запрос")
    @ApiResponse(responseCode = "404", description = "Устройство не найдено")
    @PostMapping("/commands")
    public ResponseEntity<ActuatorCommandResponse> createCommand(
            @Valid @RequestBody ActuatorCommandRequest request) {
        return ResponseEntity.ok(actuatorService.createCommand(request));
    }

    @Operation(
        summary = "Ожидающие команды устройства",
        description = "ESP32 периодически запрашивает этот endpoint для получения команд " +
                      "(polling-режим как альтернатива WebSocket). " +
                      "Возвращает команды со статусом PENDING в порядке создания."
    )
    @ApiResponse(responseCode = "200", description = "Список ожидающих команд")
    @GetMapping("/{deviceId}/pending")
    public ResponseEntity<List<ActuatorCommandResponse>> getPendingCommands(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId) {
        return ResponseEntity.ok(actuatorService.getPendingCommands(deviceId));
    }

    @Operation(
        summary = "Подтвердить выполнение команды",
        description = "ESP32 вызывает этот endpoint после выполнения команды. " +
                      "При success=true статус становится EXECUTED, иначе FAILED."
    )
    @ApiResponse(responseCode = "200", description = "Статус команды обновлён")
    @ApiResponse(responseCode = "404", description = "Команда не найдена")
    @PostMapping("/commands/{commandId}/ack")
    public ResponseEntity<ActuatorCommandResponse> acknowledgeCommand(
            @Parameter(description = "ID команды", example = "5")
            @PathVariable Long commandId,
            @Parameter(description = "true — выполнена успешно, false — ошибка", example = "true")
            @RequestParam(defaultValue = "true") boolean success) {
        return ResponseEntity.ok(actuatorService.acknowledgeCommand(commandId, success));
    }

    @Operation(
        summary = "История команд устройства",
        description = "Возвращает все команды устройства, отсортированные по убыванию даты создания."
    )
    @ApiResponse(responseCode = "200", description = "История команд")
    @GetMapping("/{deviceId}/history")
    public ResponseEntity<List<ActuatorCommandResponse>> getCommandHistory(
            @Parameter(description = "ID устройства", example = "1")
            @PathVariable Long deviceId) {
        return ResponseEntity.ok(actuatorService.getCommandHistory(deviceId));
    }
}
