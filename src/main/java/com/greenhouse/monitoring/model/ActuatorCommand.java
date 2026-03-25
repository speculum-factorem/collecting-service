package com.greenhouse.monitoring.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "actuator_commands")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ActuatorCommand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActuatorType actuatorType;

    @Column(nullable = false)
    private String command;          // ON/OFF или числовое значение (напр. "75" для % мощности)

    private Integer durationSeconds; // длительность работы (если задана)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommandStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime executedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = CommandStatus.PENDING;
        }
    }

    public enum ActuatorType {
        VENTILATION,     // вентиляция
        HEATING,         // обогрев
        IRRIGATION,      // полив
        LIGHTING,        // освещение
        CO2_SUPPLY,      // подача CO2
        SHADING,         // затенение
        FOGGING,         // туманообразование
        FERTILIZER_PUMP  // насос удобрений
    }

    public enum CommandStatus {
        PENDING,    // ожидает выполнения
        SENT,       // отправлена на устройство
        EXECUTED,   // выполнена
        FAILED      // ошибка
    }
}
