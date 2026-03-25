package com.greenhouse.monitoring.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.greenhouse.monitoring.dto.SensorDataRequest;
import com.greenhouse.monitoring.dto.SensorDataResponse;
import com.greenhouse.monitoring.service.SensorDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SensorDataController.class)
class SensorDataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SensorDataService sensorDataService;

    private ObjectMapper objectMapper;
    private SensorDataResponse mockResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockResponse = SensorDataResponse.builder()
                .id(1L)
                .deviceId(1L)
                .deviceName("ESP32-Теплица-1")
                .timestamp(LocalDateTime.now())
                .airTemperature(24.5)
                .airHumidity(65.0)
                .soilTemperature(20.0)
                .soilMoisture(55.0)
                .co2Concentration(850.0)
                .lightIntensity(12000.0)
                .parRadiation(210.0)
                .ph(6.2)
                .ec(2.1)
                .waterFlowRate(1.5)
                .waterPressure(2.0)
                .waterLevel(80.0)
                .outsideTemperature(15.0)
                .outsideHumidity(70.0)
                .windSpeed(3.5)
                .build();
    }

    // ─── POST /api/sensors/data ──────────────────────────────────────────────

    @Test
    void postSensorData_validRequest_returns200WithBody() throws Exception {
        SensorDataRequest request = SensorDataRequest.builder()
                .macAddress("AA:BB:CC:DD:EE:FF")
                .firmwareVersion("1.0.0")
                .airTemperature(24.5)
                .airHumidity(65.0)
                .co2Concentration(850.0)
                .build();

        when(sensorDataService.ingestData(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/sensors/data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceId").value(1))
                .andExpect(jsonPath("$.deviceName").value("ESP32-Теплица-1"))
                .andExpect(jsonPath("$.airTemperature").value(24.5))
                .andExpect(jsonPath("$.co2Concentration").value(850.0));
    }

    @Test
    void postSensorData_missingMacAddress_returns400() throws Exception {
        SensorDataRequest request = SensorDataRequest.builder()
                .airTemperature(24.5)
                .build();

        mockMvc.perform(post("/api/sensors/data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postSensorData_emptyMacAddress_returns400() throws Exception {
        SensorDataRequest request = SensorDataRequest.builder()
                .macAddress("")
                .airTemperature(24.5)
                .build();

        mockMvc.perform(post("/api/sensors/data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postSensorData_partialSensors_acceptsRequest() throws Exception {
        // ESP32 может отправлять только те датчики, что подключены
        SensorDataRequest request = SensorDataRequest.builder()
                .macAddress("AA:BB:CC:DD:EE:FF")
                .airTemperature(22.0)
                .airHumidity(60.0)
                .build();

        when(sensorDataService.ingestData(any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/sensors/data")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    // ─── GET /api/sensors/{deviceId}/latest ─────────────────────────────────

    @Test
    void getLatest_deviceHasData_returns200() throws Exception {
        when(sensorDataService.getLatestData(1L)).thenReturn(Optional.of(mockResponse));

        mockMvc.perform(get("/api/sensors/1/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airTemperature").value(24.5))
                .andExpect(jsonPath("$.ph").value(6.2));
    }

    @Test
    void getLatest_noData_returns404() throws Exception {
        when(sensorDataService.getLatestData(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/sensors/99/latest"))
                .andExpect(status().isNotFound());
    }

    // ─── GET /api/sensors/{deviceId}/recent ─────────────────────────────────

    @Test
    void getRecent_defaultMinutes_returns200WithList() throws Exception {
        when(sensorDataService.getRecentData(eq(1L), anyInt())).thenReturn(List.of(mockResponse));

        mockMvc.perform(get("/api/sensors/1/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].airTemperature").value(24.5));
    }

    @Test
    void getRecent_customMinutes_passesParamToService() throws Exception {
        when(sensorDataService.getRecentData(1L, 60)).thenReturn(List.of(mockResponse, mockResponse));

        mockMvc.perform(get("/api/sensors/1/recent?minutes=60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getRecent_noData_returnsEmptyArray() throws Exception {
        when(sensorDataService.getRecentData(anyLong(), anyInt())).thenReturn(List.of());

        mockMvc.perform(get("/api/sensors/1/recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ─── GET /api/sensors/{deviceId}/history ────────────────────────────────

    @Test
    void getHistory_returns200WithPagedResult() throws Exception {
        Page<SensorDataResponse> page = new PageImpl<>(List.of(mockResponse));
        when(sensorDataService.getDeviceHistory(eq(1L), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/sensors/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].airTemperature").value(24.5));
    }

    // ─── GET /api/sensors/{deviceId}/range ──────────────────────────────────

    @Test
    void getRange_validDates_returns200() throws Exception {
        when(sensorDataService.getDeviceDataInRange(eq(1L), any(), any()))
                .thenReturn(List.of(mockResponse));

        mockMvc.perform(get("/api/sensors/1/range")
                        .param("from", "2026-03-25T00:00:00")
                        .param("to", "2026-03-25T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
