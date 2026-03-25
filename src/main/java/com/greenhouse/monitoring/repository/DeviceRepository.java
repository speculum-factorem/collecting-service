package com.greenhouse.monitoring.repository;

import com.greenhouse.monitoring.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceRepository extends JpaRepository<Device, Long> {

    Optional<Device> findByMacAddress(String macAddress);

    List<Device> findByStatus(Device.DeviceStatus status);

    List<Device> findByLastSeenAtBefore(LocalDateTime threshold);
}
