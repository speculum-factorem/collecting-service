package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.DeviceUpdateRequest;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.repository.DeviceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;

    @InjectMocks
    private DeviceService deviceService;

    private Device mockDevice;

    @BeforeEach
    void setUp() {
        mockDevice = Device.builder()
                .id(1L)
                .macAddress("AA:BB:CC:DD:EE:FF")
                .name("ESP32-EE:FF")
                .location("Теплица секция А")
                .firmwareVersion("1.0.0")
                .status(Device.DeviceStatus.ONLINE)
                .lastSeenAt(LocalDateTime.now())
                .registeredAt(LocalDateTime.now())
                .build();
    }

    // ─── registerOrUpdate ────────────────────────────────────────────────────

    @Test
    void registerOrUpdate_existingDevice_updatesLastSeenAndStatus() {
        mockDevice.setStatus(Device.DeviceStatus.OFFLINE);
        when(deviceRepository.findByMacAddress("AA:BB:CC:DD:EE:FF")).thenReturn(Optional.of(mockDevice));
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Device result = deviceService.registerOrUpdate("AA:BB:CC:DD:EE:FF", "1.1.0");

        assertThat(result.getStatus()).isEqualTo(Device.DeviceStatus.ONLINE);
        assertThat(result.getFirmwareVersion()).isEqualTo("1.1.0");
        verify(deviceRepository).save(mockDevice);
    }

    @Test
    void registerOrUpdate_newDevice_createsWithAutoName() {
        when(deviceRepository.findByMacAddress("11:22:33:44:55:66")).thenReturn(Optional.empty());
        when(deviceRepository.save(any())).thenAnswer(inv -> {
            Device d = inv.getArgument(0);
            d.setId(99L);
            return d;
        });

        Device result = deviceService.registerOrUpdate("11:22:33:44:55:66", "2.0.0");

        assertThat(result.getMacAddress()).isEqualTo("11:22:33:44:55:66");
        assertThat(result.getName()).isEqualTo("ESP32-55:66");
        assertThat(result.getStatus()).isEqualTo(Device.DeviceStatus.ONLINE);
        verify(deviceRepository).save(argThat(d -> "11:22:33:44:55:66".equals(d.getMacAddress())));
    }

    @Test
    void registerOrUpdate_nullFirmware_keepsExistingVersion() {
        when(deviceRepository.findByMacAddress("AA:BB:CC:DD:EE:FF")).thenReturn(Optional.of(mockDevice));
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Device result = deviceService.registerOrUpdate("AA:BB:CC:DD:EE:FF", null);

        assertThat(result.getFirmwareVersion()).isEqualTo("1.0.0");
    }

    // ─── getDeviceById ───────────────────────────────────────────────────────

    @Test
    void getDeviceById_found_returnsDevice() {
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(mockDevice));

        Device result = deviceService.getDeviceById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getMacAddress()).isEqualTo("AA:BB:CC:DD:EE:FF");
    }

    @Test
    void getDeviceById_notFound_throwsRuntimeException() {
        when(deviceRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deviceService.getDeviceById(999L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("999");
    }

    // ─── getAllDevices ───────────────────────────────────────────────────────

    @Test
    void getAllDevices_returnsAllFromRepository() {
        Device second = Device.builder().id(2L).macAddress("FF:EE:DD:CC:BB:AA").build();
        when(deviceRepository.findAll()).thenReturn(List.of(mockDevice, second));

        List<Device> result = deviceService.getAllDevices();

        assertThat(result).hasSize(2);
    }

    // ─── updateDevice ────────────────────────────────────────────────────────

    @Test
    void updateDevice_changesNameAndLocation() {
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(mockDevice));
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DeviceUpdateRequest request = new DeviceUpdateRequest();
        request.setName("Главная теплица");
        request.setLocation("Секция Б");

        Device result = deviceService.updateDevice(1L, request);

        assertThat(result.getName()).isEqualTo("Главная теплица");
        assertThat(result.getLocation()).isEqualTo("Секция Б");
    }

    @Test
    void updateDevice_nullFields_keepsExistingValues() {
        when(deviceRepository.findById(1L)).thenReturn(Optional.of(mockDevice));
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DeviceUpdateRequest request = new DeviceUpdateRequest();

        Device result = deviceService.updateDevice(1L, request);

        assertThat(result.getName()).isEqualTo("ESP32-EE:FF");
        assertThat(result.getLocation()).isEqualTo("Теплица секция А");
    }

    // ─── deleteDevice ────────────────────────────────────────────────────────

    @Test
    void deleteDevice_callsRepositoryDeleteById() {
        deviceService.deleteDevice(1L);
        verify(deviceRepository).deleteById(1L);
    }

    // ─── checkOfflineDevices ─────────────────────────────────────────────────

    @Test
    void checkOfflineDevices_staleOnlineDevice_setsOffline() {
        mockDevice.setStatus(Device.DeviceStatus.ONLINE);
        mockDevice.setLastSeenAt(LocalDateTime.now().minusMinutes(10));
        when(deviceRepository.findByLastSeenAtBefore(any())).thenReturn(List.of(mockDevice));
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        deviceService.checkOfflineDevices();

        assertThat(mockDevice.getStatus()).isEqualTo(Device.DeviceStatus.OFFLINE);
        verify(deviceRepository).save(mockDevice);
    }

    @Test
    void checkOfflineDevices_alreadyOfflineDevice_noExtraSave() {
        mockDevice.setStatus(Device.DeviceStatus.OFFLINE);
        when(deviceRepository.findByLastSeenAtBefore(any())).thenReturn(List.of(mockDevice));

        deviceService.checkOfflineDevices();

        verify(deviceRepository, never()).save(any());
    }
}
