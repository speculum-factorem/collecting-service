package com.greenhouse.monitoring.dto;

import com.greenhouse.monitoring.model.ActuatorCommand;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ActuatorCommandResponse {

    private Long id;
    private Long deviceId;
    private String actuatorType;
    private String command;
    private Integer durationSeconds;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime executedAt;

    public static ActuatorCommandResponse from(ActuatorCommand cmd) {
        return ActuatorCommandResponse.builder()
                .id(cmd.getId())
                .deviceId(cmd.getDevice().getId())
                .actuatorType(cmd.getActuatorType().name())
                .command(cmd.getCommand())
                .durationSeconds(cmd.getDurationSeconds())
                .status(cmd.getStatus().name())
                .createdAt(cmd.getCreatedAt())
                .executedAt(cmd.getExecutedAt())
                .build();
    }
}
