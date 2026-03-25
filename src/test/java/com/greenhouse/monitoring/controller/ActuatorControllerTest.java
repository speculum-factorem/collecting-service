package com.greenhouse.monitoring.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.greenhouse.monitoring.dto.ActuatorCommandRequest;
import com.greenhouse.monitoring.dto.ActuatorCommandResponse;
import com.greenhouse.monitoring.model.ActuatorCommand;
import com.greenhouse.monitoring.service.ActuatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ActuatorController.class)
class ActuatorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ActuatorService actuatorService;

    private ObjectMapper objectMapper;
    private ActuatorCommandResponse mockResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockResponse = ActuatorCommandResponse.builder()
                .id(1L)
                .deviceId(1L)
                .actuatorType("VENTILATION")
                .command("ON")
                .durationSeconds(300)
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ─── POST /api/actuators/commands ────────────────────────────────────────

    @Test
    void createCommand_ventilationOn_returns200() throws Exception {
        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .deviceId(1L)
                .actuatorType(ActuatorCommand.ActuatorType.VENTILATION)
                .command("ON")
                .durationSeconds(300)
                .build();

        when(actuatorService.createCommand(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/actuators/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actuatorType").value("VENTILATION"))
                .andExpect(jsonPath("$.command").value("ON"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.durationSeconds").value(300));
    }

    @Test
    void createCommand_irrigationOff_returns200() throws Exception {
        ActuatorCommandResponse irrigationResp = ActuatorCommandResponse.builder()
                .id(2L).deviceId(1L).actuatorType("IRRIGATION")
                .command("OFF").status("PENDING").createdAt(LocalDateTime.now()).build();

        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .deviceId(1L)
                .actuatorType(ActuatorCommand.ActuatorType.IRRIGATION)
                .command("OFF")
                .build();

        when(actuatorService.createCommand(any())).thenReturn(irrigationResp);

        mockMvc.perform(post("/api/actuators/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actuatorType").value("IRRIGATION"))
                .andExpect(jsonPath("$.command").value("OFF"));
    }

    @Test
    void createCommand_missingDeviceId_returns400() throws Exception {
        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .actuatorType(ActuatorCommand.ActuatorType.HEATING)
                .command("ON")
                .build();

        mockMvc.perform(post("/api/actuators/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCommand_missingCommand_returns400() throws Exception {
        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .deviceId(1L)
                .actuatorType(ActuatorCommand.ActuatorType.HEATING)
                .build();

        mockMvc.perform(post("/api/actuators/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCommand_missingActuatorType_returns400() throws Exception {
        ActuatorCommandRequest request = ActuatorCommandRequest.builder()
                .deviceId(1L)
                .command("ON")
                .build();

        mockMvc.perform(post("/api/actuators/commands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // ─── GET /api/actuators/{deviceId}/pending ───────────────────────────────

    @Test
    void getPendingCommands_hasPending_returns200WithList() throws Exception {
        when(actuatorService.getPendingCommands(1L)).thenReturn(List.of(mockResponse));

        mockMvc.perform(get("/api/actuators/1/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].actuatorType").value("VENTILATION"));
    }

    @Test
    void getPendingCommands_noPending_returnsEmptyList() throws Exception {
        when(actuatorService.getPendingCommands(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/actuators/1/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getPendingCommands_multiplePending_returnsAll() throws Exception {
        ActuatorCommandResponse cmd2 = ActuatorCommandResponse.builder()
                .id(2L).deviceId(1L).actuatorType("IRRIGATION")
                .command("ON").status("PENDING").createdAt(LocalDateTime.now()).build();

        when(actuatorService.getPendingCommands(1L)).thenReturn(List.of(mockResponse, cmd2));

        mockMvc.perform(get("/api/actuators/1/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ─── POST /api/actuators/commands/{commandId}/ack ────────────────────────

    @Test
    void acknowledgeCommand_successTrue_returns200WithExecuted() throws Exception {
        ActuatorCommandResponse executed = ActuatorCommandResponse.builder()
                .id(1L).deviceId(1L).actuatorType("VENTILATION")
                .command("ON").status("EXECUTED")
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .executedAt(LocalDateTime.now())
                .build();

        when(actuatorService.acknowledgeCommand(1L, true)).thenReturn(executed);

        mockMvc.perform(post("/api/actuators/commands/1/ack")
                        .param("success", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXECUTED"))
                .andExpect(jsonPath("$.executedAt").isNotEmpty());
    }

    @Test
    void acknowledgeCommand_successFalse_returns200WithFailed() throws Exception {
        ActuatorCommandResponse failed = ActuatorCommandResponse.builder()
                .id(1L).deviceId(1L).actuatorType("VENTILATION")
                .command("ON").status("FAILED")
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .executedAt(LocalDateTime.now())
                .build();

        when(actuatorService.acknowledgeCommand(1L, false)).thenReturn(failed);

        mockMvc.perform(post("/api/actuators/commands/1/ack")
                        .param("success", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void acknowledgeCommand_defaultSuccessTrue() throws Exception {
        ActuatorCommandResponse executed = ActuatorCommandResponse.builder()
                .id(1L).deviceId(1L).actuatorType("VENTILATION")
                .command("ON").status("EXECUTED")
                .createdAt(LocalDateTime.now()).executedAt(LocalDateTime.now()).build();

        when(actuatorService.acknowledgeCommand(1L, true)).thenReturn(executed);

        // По умолчанию success=true
        mockMvc.perform(post("/api/actuators/commands/1/ack"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXECUTED"));
    }

    // ─── GET /api/actuators/{deviceId}/history ───────────────────────────────

    @Test
    void getCommandHistory_returnsFullHistory() throws Exception {
        ActuatorCommandResponse executed = ActuatorCommandResponse.builder()
                .id(2L).deviceId(1L).actuatorType("HEATING")
                .command("OFF").status("EXECUTED")
                .createdAt(LocalDateTime.now().minusHours(2))
                .executedAt(LocalDateTime.now().minusHours(1))
                .build();

        when(actuatorService.getCommandHistory(1L)).thenReturn(List.of(mockResponse, executed));

        mockMvc.perform(get("/api/actuators/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].actuatorType").value("VENTILATION"))
                .andExpect(jsonPath("$[1].actuatorType").value("HEATING"))
                .andExpect(jsonPath("$[1].status").value("EXECUTED"));
    }

    @Test
    void getCommandHistory_noHistory_returnsEmptyArray() throws Exception {
        when(actuatorService.getCommandHistory(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/actuators/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
