package hr.fer.tel.rassus.server.service;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.exception.ReadingNotFoundException;
import hr.fer.tel.rassus.server.mapper.ReadingMapper;
import hr.fer.tel.rassus.server.repository.ReadingRepository;
import hr.fer.tel.rassus.server.repository.SensorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReadingService {

    private final SensorRepository sensorRepository;

    private final ReadingRepository readingRepository;

    @Transactional
    public ReadingDto createReading(Long sensorId, ReadingDataDto readingDataDto) {
        Sensor sensor = sensorRepository.findByIdOrThrow(sensorId);
        Reading reading = readingRepository.save(ReadingMapper.toReading(sensor, readingDataDto));
        log.info("Sensor with id={} detected reading: {}", sensorId, reading);
        return ReadingMapper.toReadingDto(reading);
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> getAllSensorReadings(Long sensorId) {
        sensorRepository.findByIdOrThrow(sensorId);

        return readingRepository.findAllBySensorIdOrderById(sensorId).
                stream().
                map(ReadingMapper::toReadingDto).
                toList();
    }

    @Transactional(readOnly = true)
    public ReadingDto getSpecificSensorReading(Long sensorId, Long readingId) {
        sensorRepository.findByIdOrThrow(sensorId);

        Reading reading = readingRepository.findByIdAndSensorId(readingId, sensorId).
                orElseThrow(() -> new ReadingNotFoundException(String.format(
                    "Reading with id %d does not exist for sensor with id %d", readingId, sensorId))
                );

        return ReadingMapper.toReadingDto(reading);
    }

}
