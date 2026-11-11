package hr.fer.tel.rassus.sensor.http;

import hr.fer.tel.rassus.sensor.dto.ReadingDataDto;
import hr.fer.tel.rassus.sensor.dto.ReadingDto;
import hr.fer.tel.rassus.sensor.dto.SensorDataDto;
import hr.fer.tel.rassus.sensor.dto.SensorDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class HttpClient {

    private final RestClient restClient;

    public SensorDto createSensor(SensorDataDto sensorDataDto) {
        return restClient.post().
                uri("/api/sensors").
                body(sensorDataDto).
                retrieve().
                body(SensorDto.class);
    }

    public Optional<SensorDataDto> getNearestNeighbour(Long id) {
        SensorDataDto nearestNeighbour = restClient.get().
                uri("/api/sensors/{id}/nearest-neighbour", id).
                retrieve().
                body(SensorDataDto.class);

        return Optional.ofNullable(nearestNeighbour);
    }

    public ReadingDto createReading(Long sensorId, ReadingDataDto readingDataDto) {
        return restClient.post().
                uri("/api/sensors/{sensorId}/readings", sensorId).
                body(readingDataDto).
                retrieve().
                body(ReadingDto.class);
    }

}
