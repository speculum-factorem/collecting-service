package com.greenhouse.monitoring.dto;

import com.greenhouse.monitoring.model.ActuatorCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ActuatorCommandRequest {

    @NotNull(message = "Device ID is required")
    private Long deviceId;

    @NotNull(message = "Actuator type is required")
    private ActuatorCommand.ActuatorType actuatorType;

    @NotBlank(message = "Command is required")
    private String command;

    private Integer durationSeconds;
}
