package com.greenhouse.monitoring.repository;

import com.greenhouse.monitoring.model.ActuatorCommand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActuatorCommandRepository extends JpaRepository<ActuatorCommand, Long> {

    List<ActuatorCommand> findByDeviceIdAndStatusOrderByCreatedAtAsc(
            Long deviceId, ActuatorCommand.CommandStatus status);

    List<ActuatorCommand> findByDeviceIdOrderByCreatedAtDesc(Long deviceId);
}
