package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.DeviceUpdateRequest;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final DeviceRepository deviceRepository;

    public List<Device> getAllDevices() {
        return deviceRepository.findAll();
    }

    public Device getDeviceById(Long id) {
        return deviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Device not found: " + id));
    }

    /**
     * Регистрирует новое устройство или обновляет lastSeenAt для существующего.
     */
    @Transactional
    public Device registerOrUpdate(String macAddress, String firmwareVersion) {
        return deviceRepository.findByMacAddress(macAddress)
                .map(device -> {
                    device.setLastSeenAt(LocalDateTime.now());
                    device.setStatus(Device.DeviceStatus.ONLINE);
                    if (firmwareVersion != null) {
                        device.setFirmwareVersion(firmwareVersion);
                    }
                    return deviceRepository.save(device);
                })
                .orElseGet(() -> {
                    Device newDevice = Device.builder()
                            .macAddress(macAddress)
                            .name("ESP32-" + macAddress.substring(Math.max(0, macAddress.length() - 5)))
                            .firmwareVersion(firmwareVersion)
                            .status(Device.DeviceStatus.ONLINE)
                            .build();
                    log.info("New device registered: {}", macAddress);
                    return deviceRepository.save(newDevice);
                });
    }

    @Transactional
    public Device updateDevice(Long id, DeviceUpdateRequest request) {
        Device device = getDeviceById(id);
        if (request.getName() != null) {
            device.setName(request.getName());
        }
        if (request.getLocation() != null) {
            device.setLocation(request.getLocation());
        }
        return deviceRepository.save(device);
    }

    @Transactional
    public void deleteDevice(Long id) {
        deviceRepository.deleteById(id);
    }

    /**
     * Каждые 60 секунд проверяем, какие устройства не присылали данные более 2 минут — ставим OFFLINE.
     */
    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void checkOfflineDevices() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(2);
        List<Device> staleDevices = deviceRepository.findByLastSeenAtBefore(threshold);
        for (Device device : staleDevices) {
            if (device.getStatus() != Device.DeviceStatus.OFFLINE) {
                device.setStatus(Device.DeviceStatus.OFFLINE);
                deviceRepository.save(device);
                log.warn("Device went offline: {} ({})", device.getName(), device.getMacAddress());
            }
        }
    }
}
