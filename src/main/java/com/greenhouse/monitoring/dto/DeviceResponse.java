package com.greenhouse.monitoring.dto;

import com.greenhouse.monitoring.model.Device;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class DeviceResponse {

    private Long id;
    private String macAddress;
    private String name;
    private String location;
    private String firmwareVersion;
    private String status;
    private LocalDateTime lastSeenAt;
    private LocalDateTime registeredAt;

    public static DeviceResponse from(Device device) {
        return DeviceResponse.builder()
                .id(device.getId())
                .macAddress(device.getMacAddress())
                .name(device.getName())
                .location(device.getLocation())
                .firmwareVersion(device.getFirmwareVersion())
                .status(device.getStatus().name())
                .lastSeenAt(device.getLastSeenAt())
                .registeredAt(device.getRegisteredAt())
                .build();
    }
}
