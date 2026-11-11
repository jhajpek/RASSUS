package hr.fer.tel.rassus.server.service;

import hr.fer.tel.rassus.server.dto.SensorDto;

import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.mapper.SensorMapper;
import hr.fer.tel.rassus.server.repository.SensorRepository;
import hr.fer.tel.rassus.server.util.GeographyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SensorService {

    private final SensorRepository sensorRepository;

    public SensorDto registerSensor(SensorDataDto sensorDataDto) {
        Sensor newSensor = sensorRepository.save(SensorMapper.toSensor(sensorDataDto));
        log.info(
                "New sensor with id={} at {}:{}",
                newSensor.getId(), newSensor.getIp(), newSensor.getPort()
        );
        return SensorMapper.toSensorDto(newSensor);
    }

    public List<SensorDto> getAllSensors() {
        return sensorRepository.findAll().stream().map(SensorMapper::toSensorDto).toList();
    }

    public SensorDto getSensorById(Long id) {
        return SensorMapper.toSensorDto(sensorRepository.findByIdOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Optional<SensorDataDto> getNearestNeighbour(Long id) {
        Sensor sensor = sensorRepository.findByIdOrThrow(id);

        Optional<SensorDataDto> potentialSensorDataDto = sensorRepository.findAll().stream().
                filter(s -> !s.getId().equals(id)).
                min(Comparator.comparingDouble(s -> GeographyUtils.calculateHaversineDistance(
                        sensor.getLatitude(), sensor.getLongitude(),
                        s.getLatitude(), s.getLongitude()))).
                map(SensorMapper::toSensorDataDto);

        if (potentialSensorDataDto.isPresent()) {
            String ip = potentialSensorDataDto.get().ip();
            int  port = potentialSensorDataDto.get().port();
            log.info("Nearest sensor for sensor with id={} is at {}:{}", id, ip, port);
        } else {
            log.info("Nearest sensor for sensor with id={} does not exist", id);
        }

        return potentialSensorDataDto;
    }

}
