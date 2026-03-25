package com.greenhouse.monitoring.service;

import com.greenhouse.monitoring.dto.SensorDataRequest;
import com.greenhouse.monitoring.dto.SensorDataResponse;
import com.greenhouse.monitoring.model.Device;
import com.greenhouse.monitoring.model.SensorData;
import com.greenhouse.monitoring.repository.SensorDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SensorDataService {

    private final SensorDataRepository sensorDataRepository;
    private final DeviceService deviceService;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Принимает данные от ESP32, сохраняет в БД и рассылает через WebSocket.
     */
    @Transactional
    public SensorDataResponse ingestData(SensorDataRequest request) {
        Device device = deviceService.registerOrUpdate(
                request.getMacAddress(), request.getFirmwareVersion());

        SensorData data = SensorData.builder()
                .device(device)
                .airTemperature(request.getAirTemperature())
                .soilTemperature(request.getSoilTemperature())
                .leafTemperature(request.getLeafTemperature())
                .airHumidity(request.getAirHumidity())
                .soilMoisture(request.getSoilMoisture())
                .co2Concentration(request.getCo2Concentration())
                .lightIntensity(request.getLightIntensity())
                .parRadiation(request.getParRadiation())
                .ph(request.getPh())
                .ec(request.getEc())
                .waterFlowRate(request.getWaterFlowRate())
                .waterPressure(request.getWaterPressure())
                .waterLevel(request.getWaterLevel())
                .outsideTemperature(request.getOutsideTemperature())
                .outsideHumidity(request.getOutsideHumidity())
                .windSpeed(request.getWindSpeed())
                .build();

        SensorData saved = sensorDataRepository.save(data);
        SensorDataResponse response = SensorDataResponse.from(saved);

        // Рассылаем через WebSocket всем подписчикам
        messagingTemplate.convertAndSend("/topic/sensors/" + device.getId(), response);
        messagingTemplate.convertAndSend("/topic/sensors", response);

        log.debug("Sensor data ingested from device {} ({})", device.getName(), device.getMacAddress());
        return response;
    }

    public Page<SensorDataResponse> getDeviceHistory(Long deviceId, int page, int size) {
        return sensorDataRepository
                .findByDeviceIdOrderByTimestampDesc(deviceId, PageRequest.of(page, size))
                .map(SensorDataResponse::from);
    }

    public List<SensorDataResponse> getDeviceDataInRange(Long deviceId, LocalDateTime from, LocalDateTime to) {
        return sensorDataRepository
                .findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(deviceId, from, to)
                .stream()
                .map(SensorDataResponse::from)
                .toList();
    }

    public Optional<SensorDataResponse> getLatestData(Long deviceId) {
        return sensorDataRepository
                .findTopByDeviceIdOrderByTimestampDesc(deviceId)
                .map(SensorDataResponse::from);
    }

    public List<SensorDataResponse> getRecentData(Long deviceId, int minutes) {
        LocalDateTime from = LocalDateTime.now().minusMinutes(minutes);
        return sensorDataRepository.findRecentByDevice(deviceId, from)
                .stream()
                .map(SensorDataResponse::from)
                .toList();
    }
}
