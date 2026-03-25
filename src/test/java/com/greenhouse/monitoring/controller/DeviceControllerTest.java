package com.greenhouse.monitoring.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.greenhouse.monitoring.dto.DeviceResponse;
import com.greenhouse.monitoring.dto.DeviceUpdateRequest;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.service.DeviceService;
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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DeviceController.class)
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DeviceService deviceService;

    private ObjectMapper objectMapper;
    private Device mockDevice1;
    private Device mockDevice2;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        LocalDateTime now = LocalDateTime.now();

        mockDevice1 = Device.builder()
                .id(1L)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .name("Теплица Северная")
                .location("Секция А")
                .firmwareVersion("1.2.0")
                .status(Device.DeviceStatus.ONLINE)
                .lastSeenAt(now)
                .registeredAt(now.minusDays(30))
                .build();

        mockDevice2 = Device.builder()
                .id(2L)
                .macAddress("11:22:33:44:55:66")
                .name("Теплица Южная")
                .location("Секция Б")
                .firmwareVersion("1.1.0")
                .status(Device.DeviceStatus.OFFLINE)
                .lastSeenAt(now.minusHours(3))
                .registeredAt(now.minusDays(60))
                .build();
    }

    // ─── GET /api/devices ────────────────────────────────────────────────────

    @Test
    void getAllDevices_returns200WithDeviceList() throws Exception {
        when(deviceService.getAllDevices()).thenReturn(List.of(mockDevice1, mockDevice2));

        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].macAddress").value("AA:BB:CC:DD:EE:FF"))
                .andExpect(jsonPath("$[0].name").value("Теплица Северная"))
                .andExpect(jsonPath("$[0].status").value("ONLINE"))
                .andExpect(jsonPath("$[1].status").value("OFFLINE"));
    }

    @Test
    void getAllDevices_emptyList_returns200WithEmptyArray() throws Exception {
        when(deviceService.getAllDevices()).thenReturn(List.of());

        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ─── GET /api/devices/{id} ───────────────────────────────────────────────

    @Test
    void getDevice_found_returns200() throws Exception {
        when(deviceService.getDeviceById(1L)).thenReturn(mockDevice1);

        mockMvc.perform(get("/api/devices/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.macAddress").value("AA:BB:CC:DD:EE:FF"))
                .andExpect(jsonPath("$.firmwareVersion").value("1.2.0"))
                .andExpect(jsonPath("$.location").value("Секция А"));
    }

    @Test
    void getDevice_notFound_returns404() throws Exception {
        when(deviceService.getDeviceById(999L)).thenThrow(new RuntimeException("Device not found: 999"));

        mockMvc.perform(get("/api/devices/999"))
                .andExpect(status().isNotFound());
    }

    // ─── PUT /api/devices/{id} ───────────────────────────────────────────────

    @Test
    void updateDevice_validRequest_returns200WithUpdatedDevice() throws Exception {
        Device updated = Device.builder()
                .id(1L)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .name("Главная теплица")
                .location("Центральная секция")
                .firmwareVersion("1.2.0")
                .status(Device.DeviceStatus.ONLINE)
                .lastSeenAt(LocalDateTime.now())
                .registeredAt(LocalDateTime.now().minusDays(30))
                .build();

        DeviceUpdateRequest request = new DeviceUpdateRequest();
        request.setName("Главная теплица");
        request.setLocation("Центральная секция");

        when(deviceService.updateDevice(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/devices/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Главная теплица"))
                .andExpect(jsonPath("$.location").value("Центральная секция"));
    }

    @Test
    void updateDevice_notFound_returns404() throws Exception {
        DeviceUpdateRequest request = new DeviceUpdateRequest();
        request.setName("Теплица");

        when(deviceService.updateDevice(eq(999L), any()))
                .thenThrow(new RuntimeException("Device not found: 999"));

        mockMvc.perform(put("/api/devices/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // ─── DELETE /api/devices/{id} ────────────────────────────────────────────

    @Test
    void deleteDevice_returns204() throws Exception {
        doNothing().when(deviceService).deleteDevice(1L);

        mockMvc.perform(delete("/api/devices/1"))
                .andExpect(status().isNoContent());

        verify(deviceService).deleteDevice(1L);
    }

    @Test
    void deleteDevice_deviceFields_serializedCorrectly() throws Exception {
        when(deviceService.getAllDevices()).thenReturn(List.of(mockDevice1));

        mockMvc.perform(get("/api/devices"))
                .andExpect(jsonPath("$[0].macAddress").value("AA:BB:CC:DD:EE:FF"))
                .andExpect(jsonPath("$[0].name").value("Теплица Северная"))
                .andExpect(jsonPath("$[0].location").value("Секция А"))
                .andExpect(jsonPath("$[0].firmwareVersion").value("1.2.0"));
    }
}
