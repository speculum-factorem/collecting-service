package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.SensorDataRequest;
import com.greenhouse.monitoring.dto.SensorDataResponse;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.model.SensorData;
import com.greenhouse.monitoring.repository.SensorDataRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SensorDataServiceTest {

    @Mock
    private SensorDataRepository sensorDataRepository;

    @Mock
    private DeviceService deviceService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private SensorDataService sensorDataService;

    private Device mockDevice;
    private SensorData mockSensorData;

    @BeforeEach
    void setUp() {
        mockDevice = Device.builder()
                .id(1L)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .name("ESP32-Теплица-1")
                .status(Device.DeviceStatus.ONLINE)
                .build();

        mockSensorData = SensorData.builder()
                .id(10L)
                .device(mockDevice)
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

    // ─── ingestData ──────────────────────────────────────────────────────────

    @Test
    void ingestData_savesDataAndBroadcastsViaWebSocket() {
        SensorDataRequest request = buildRequest();
        when(deviceService.registerOrUpdate("AA:BB:CC:DD:EE:FF", "1.0.0")).thenReturn(mockDevice);
        when(sensorDataRepository.save(any())).thenReturn(mockSensorData);

        SensorDataResponse response = sensorDataService.ingestData(request);

        assertThat(response.getDeviceId()).isEqualTo(1L);
        assertThat(response.getAirTemperature()).isEqualTo(24.5);
        assertThat(response.getCo2Concentration()).isEqualTo(850.0);

        verify(sensorDataRepository).save(any(SensorData.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/sensors/1"), any(SensorDataResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/sensors"), any(SensorDataResponse.class));
    }

    @Test
    void ingestData_allSensorFields_mappedCorrectly() {
        SensorDataRequest request = buildRequest();
        when(deviceService.registerOrUpdate(any(), any())).thenReturn(mockDevice);
        when(sensorDataRepository.save(any())).thenAnswer(inv -> {
            SensorData sd = inv.getArgument(0);
            sd.setId(10L);
            return sd;
        });

        SensorDataResponse response = sensorDataService.ingestData(request);

        assertThat(response.getAirTemperature()).isEqualTo(24.5);
        assertThat(response.getSoilTemperature()).isEqualTo(20.0);
        assertThat(response.getAirHumidity()).isEqualTo(65.0);
        assertThat(response.getPh()).isEqualTo(6.2);
        assertThat(response.getEc()).isEqualTo(2.1);
        assertThat(response.getWaterLevel()).isEqualTo(80.0);
    }

    // ─── getLatestData ───────────────────────────────────────────────────────

    @Test
    void getLatestData_found_returnsMappedResponse() {
        when(sensorDataRepository.findTopByDeviceIdOrderByTimestampDesc(1L))
                .thenReturn(Optional.of(mockSensorData));

        Optional<SensorDataResponse> result = sensorDataService.getLatestData(1L);

        assertThat(result).isPresent();
        assertThat(result.get().getAirTemperature()).isEqualTo(24.5);
        assertThat(result.get().getDeviceName()).isEqualTo("ESP32-Теплица-1");
    }

    @Test
    void getLatestData_notFound_returnsEmpty() {
        when(sensorDataRepository.findTopByDeviceIdOrderByTimestampDesc(99L))
                .thenReturn(Optional.empty());

        Optional<SensorDataResponse> result = sensorDataService.getLatestData(99L);

        assertThat(result).isEmpty();
    }

    // ─── getDeviceHistory ────────────────────────────────────────────────────

    @Test
    void getDeviceHistory_returnsPaginatedResults() {
        Page<SensorData> page = new PageImpl<>(List.of(mockSensorData));
        when(sensorDataRepository.findByDeviceIdOrderByTimestampDesc(eq(1L), any(PageRequest.class)))
                .thenReturn(page);

        Page<SensorDataResponse> result = sensorDataService.getDeviceHistory(1L, 0, 10);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getAirTemperature()).isEqualTo(24.5);
    }

    // ─── getDeviceDataInRange ────────────────────────────────────────────────

    @Test
    void getDeviceDataInRange_returnsItemsInPeriod() {
        LocalDateTime from = LocalDateTime.now().minusHours(2);
        LocalDateTime to = LocalDateTime.now();
        when(sensorDataRepository.findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                .thenReturn(List.of(mockSensorData));

        List<SensorDataResponse> result = sensorDataService.getDeviceDataInRange(1L, from, to);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDeviceId()).isEqualTo(1L);
    }

    // ─── getRecentData ───────────────────────────────────────────────────────

    @Test
    void getRecentData_callsRepositoryWithCorrectTimeWindow() {
        when(sensorDataRepository.findRecentByDevice(eq(1L), any(LocalDateTime.class)))
                .thenReturn(List.of(mockSensorData));

        List<SensorDataResponse> result = sensorDataService.getRecentData(1L, 30);

        assertThat(result).hasSize(1);
        verify(sensorDataRepository).findRecentByDevice(eq(1L), any(LocalDateTime.class));
    }

    @Test
    void getRecentData_noData_returnsEmptyList() {
        when(sensorDataRepository.findRecentByDevice(eq(1L), any(LocalDateTime.class)))
                .thenReturn(List.of());

        List<SensorDataResponse> result = sensorDataService.getRecentData(1L, 60);

        assertThat(result).isEmpty();
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private SensorDataRequest buildRequest() {
        return SensorDataRequest.builder()
                .macAddress("AA:BB:CC:DD:EE:FF")
                .firmwareVersion("1.0.0")
                .airTemperature(24.5)
                .soilTemperature(20.0)
                .leafTemperature(22.0)
                .airHumidity(65.0)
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
}
