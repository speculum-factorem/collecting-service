package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.ActuatorCommandRequest;
import com.greenhouse.monitoring.dto.ActuatorCommandResponse;
import com.greenhouse.monitoring.model.ActuatorCommand;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.repository.ActuatorCommandRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActuatorService {

    private final ActuatorCommandRepository commandRepository;
    private final DeviceService deviceService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Создаёт команду для исполнительного механизма и уведомляет устройство через WebSocket.
     */
    @Transactional
    public ActuatorCommandResponse createCommand(ActuatorCommandRequest request) {
        Device device = deviceService.getDeviceById(request.getDeviceId());

        ActuatorCommand command = ActuatorCommand.builder()
                .device(device)
                .actuatorType(request.getActuatorType())
                .command(request.getCommand())
                .durationSeconds(request.getDurationSeconds())
                .status(ActuatorCommand.CommandStatus.PENDING)
                .build();

        ActuatorCommand saved = commandRepository.save(command);

        // Отправляем команду на устройство через WebSocket
        messagingTemplate.convertAndSend(
                "/topic/commands/" + device.getId(),
                ActuatorCommandResponse.from(saved));

        log.info("Command created: {} {} for device {}",
                request.getActuatorType(), request.getCommand(), device.getName());

        return ActuatorCommandResponse.from(saved);
    }

    /**
     * ESP32 запрашивает список ожидающих команд (polling как альтернатива WebSocket).
     */
    public List<ActuatorCommandResponse> getPendingCommands(Long deviceId) {
        return commandRepository
                .findByDeviceIdAndStatusOrderByCreatedAtAsc(deviceId, ActuatorCommand.CommandStatus.PENDING)
                .stream()
                .map(ActuatorCommandResponse::from)
                .toList();
    }

    /**
     * ESP32 подтверждает выполнение команды.
     */
    @Transactional
    public ActuatorCommandResponse acknowledgeCommand(Long commandId, boolean success) {
        ActuatorCommand command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));

        command.setStatus(success
                ? ActuatorCommand.CommandStatus.EXECUTED
                : ActuatorCommand.CommandStatus.FAILED);
        command.setExecutedAt(LocalDateTime.now());

        ActuatorCommand saved = commandRepository.save(command);
        log.info("Command {} {}: {}", commandId, saved.getStatus(), saved.getActuatorType());

        return ActuatorCommandResponse.from(saved);
    }

    public List<ActuatorCommandResponse> getCommandHistory(Long deviceId) {
        return commandRepository.findByDeviceIdOrderByCreatedAtDesc(deviceId)
                .stream()
                .map(ActuatorCommandResponse::from)
                .toList();
    }
}
