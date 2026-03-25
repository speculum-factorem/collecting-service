package com.greenhouse.monitoring.dto;

import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class DeviceUpdateRequest {
    private String name;
    private String location;
}
