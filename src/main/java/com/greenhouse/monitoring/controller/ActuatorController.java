package com.greenhouse.monitoring.controller;

import com.greenhouse.monitoring.dto.ActuatorCommandRequest;
import com.greenhouse.monitoring.dto.ActuatorCommandResponse;
import com.greenhouse.monitoring.service.ActuatorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actuators")
@RequiredArgsConstructor
public class ActuatorController {

    private final ActuatorService actuatorService;

    /**
     * POST /api/actuators/commands — создать команду для исполнительного механизма.
     */
    @PostMapping("/commands")
    public ResponseEntity<ActuatorCommandResponse> createCommand(
            @Valid @RequestBody ActuatorCommandRequest request) {
        return ResponseEntity.ok(actuatorService.createCommand(request));
    }

    /**
     * GET /api/actuators/{deviceId}/pending — ESP32 запрашивает ожидающие команды (polling).
     */
    @GetMapping("/{deviceId}/pending")
    public ResponseEntity<List<ActuatorCommandResponse>> getPendingCommands(
            @PathVariable Long deviceId) {
        return ResponseEntity.ok(actuatorService.getPendingCommands(deviceId));
    }

    /**
     * POST /api/actuators/commands/{commandId}/ack?success=true — ESP32 подтверждает выполнение.
     */
    @PostMapping("/commands/{commandId}/ack")
    public ResponseEntity<ActuatorCommandResponse> acknowledgeCommand(
            @PathVariable Long commandId,
            @RequestParam(defaultValue = "true") boolean success) {
        return ResponseEntity.ok(actuatorService.acknowledgeCommand(commandId, success));
    }

    /**
     * GET /api/actuators/{deviceId}/history — история команд устройства.
     */
    @GetMapping("/{deviceId}/history")
    public ResponseEntity<List<ActuatorCommandResponse>> getCommandHistory(
            @PathVariable Long deviceId) {
        return ResponseEntity.ok(actuatorService.getCommandHistory(deviceId));
    }
}
