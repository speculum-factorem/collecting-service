package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.ActuatorCommandRequest;
import com.greenhouse.monitoring.dto.ActuatorCommandResponse;
import com.greenhouse.monitoring.model.ActuatorCommand;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.repository.ActuatorCommandRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActuatorServiceTest {

    @Mock
    private ActuatorCommandRepository commandRepository;

    @Mock
    private DeviceService deviceService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private ActuatorService actuatorService;

    private Device mockDevice;
    private ActuatorCommand mockCommand;

    @BeforeEach
    void setUp() {
        mockDevice = Device.builder()
                .id(1L)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .name("ESP32-Теплица-1")
                .status(Device.DeviceStatus.ONLINE)
                .build();

        mockCommand = ActuatorCommand.builder()
                .id(5L)
                .device(mockDevice)
                .actuatorType(ActuatorCommand.ActuatorType.VENTILATION)
                .command("ON")
                .durationSeconds(300)
                .status(ActuatorCommand.CommandStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ─── createCommand ───────────────────────────────────────────────────────

    @Test
    void createCommand_savesAndBroadcastsViaWebSocket() {
        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .deviceId(1L)
                .actuatorType(ActuatorCommand.ActuatorType.VENTILATION)
                .command("ON")
                .durationSeconds(300)
                .build();

        when(deviceService.getDeviceById(1L)).thenReturn(mockDevice);
        when(commandRepository.save(any())).thenReturn(mockCommand);

        ActuatorCommandResponse response = actuatorService.createCommand(request);

        assertThat(response.getActuatorType()).isEqualTo("VENTILATION");
        assertThat(response.getCommand()).isEqualTo("ON");
        assertThat(response.getStatus()).isEqualTo("PENDING");

        verify(commandRepository).save(any(ActuatorCommand.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/commands/1"), any(ActuatorCommandResponse.class));
    }

    @Test
    void createCommand_differentActuatorTypes_savedCorrectly() {
        for (ActuatorCommand.ActuatorType type : ActuatorCommand.ActuatorType.values()) {
            ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                    .deviceId(1L)
                    .actuatorType(type)
                    .command("ON")
                    .build();

            ActuatorCommand cmd = ActuatorCommand.builder()
                    .id(1L).device(mockDevice).actuatorType(type)
                    .command("ON").status(ActuatorCommand.CommandStatus.PENDING)
                    .createdAt(LocalDateTime.now()).build();

            when(deviceService.getDeviceById(1L)).thenReturn(mockDevice);
            when(commandRepository.save(any())).thenReturn(cmd);

            ActuatorCommandResponse response = actuatorService.createCommand(request);
            assertThat(response.getActuatorType()).isEqualTo(type.name());
        }
    }

    // ─── getPendingCommands ──────────────────────────────────────────────────

    @Test
    void getPendingCommands_returnsPendingForDevice() {
        when(commandRepository.findByDeviceIdAndStatusOrderByCreatedAtAsc(1L, ActuatorCommand.CommandStatus.PENDING))
                .thenReturn(List.of(mockCommand));

        List<ActuatorCommandResponse> result = actuatorService.getPendingCommands(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo("PENDING");
    }

    @Test
    void getPendingCommands_noPendingCommands_returnsEmptyList() {
        when(commandRepository.findByDeviceIdAndStatusOrderByCreatedAtAsc(1L, ActuatorCommand.CommandStatus.PENDING))
                .thenReturn(List.of());

        List<ActuatorCommandResponse> result = actuatorService.getPendingCommands(1L);

        assertThat(result).isEmpty();
    }

    // ─── acknowledgeCommand ──────────────────────────────────────────────────

    @Test
    void acknowledgeCommand_success_setsExecutedStatus() {
        when(commandRepository.findById(5L)).thenReturn(Optional.of(mockCommand));
        when(commandRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ActuatorCommandResponse response = actuatorService.acknowledgeCommand(5L, true);

        assertThat(response.getStatus()).isEqualTo("EXECUTED");
        assertThat(mockCommand.getExecutedAt()).isNotNull();
    }

    @Test
    void acknowledgeCommand_failure_setsFailedStatus() {
        when(commandRepository.findById(5L)).thenReturn(Optional.of(mockCommand));
        when(commandRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ActuatorCommandResponse response = actuatorService.acknowledgeCommand(5L, false);

        assertThat(response.getStatus()).isEqualTo("FAILED");
        assertThat(mockCommand.getExecutedAt()).isNotNull();
    }

    @Test
    void acknowledgeCommand_notFound_throwsException() {
        when(commandRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> actuatorService.acknowledgeCommand(999L, true))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("999");
    }

    // ─── getCommandHistory ───────────────────────────────────────────────────

    @Test
    void getCommandHistory_returnsAllCommandsForDevice() {
        ActuatorCommand executed = ActuatorCommand.builder()
                .id(6L).device(mockDevice)
                .actuatorType(ActuatorCommand.ActuatorType.IRRIGATION)
                .command("ON").status(ActuatorCommand.CommandStatus.EXECUTED)
                .createdAt(LocalDateTime.now().minusHours(1))
                .executedAt(LocalDateTime.now().minusMinutes(50))
                .build();

        when(commandRepository.findByDeviceIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(mockCommand, executed));

        List<ActuatorCommandResponse> result = actuatorService.getCommandHistory(1L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getActuatorType()).isEqualTo("VENTILATION");
        assertThat(result.get(1).getActuatorType()).isEqualTo("IRRIGATION");
    }
}
