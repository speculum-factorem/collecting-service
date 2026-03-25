package com.greenhouse.monitoring.repository;

import com.greenhouse.monitoring.model.SensorData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SensorDataRepository extends JpaRepository<SensorData, Long> {

    Page<SensorData> findByDeviceIdOrderByTimestampDesc(Long deviceId, Pageable pageable);

    List<SensorData> findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(
            Long deviceId, LocalDateTime from, LocalDateTime to);

    Optional<SensorData> findTopByDeviceIdOrderByTimestampDesc(Long deviceId);

    @Query("SELECT s FROM SensorData s WHERE s.device.id = :deviceId " +
           "AND s.timestamp >= :from ORDER BY s.timestamp ASC")
    List<SensorData> findRecentByDevice(@Param("deviceId") Long deviceId,
                                        @Param("from") LocalDateTime from);

    void deleteByTimestampBefore(LocalDateTime threshold);
}
