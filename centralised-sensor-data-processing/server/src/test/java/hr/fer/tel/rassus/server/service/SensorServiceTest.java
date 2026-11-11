package hr.fer.tel.rassus.server.service;

import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.dto.SensorDto;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import hr.fer.tel.rassus.server.repository.SensorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static hr.fer.tel.rassus.server.util.TestDataFactory.getSensor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class SensorServiceTest {

    private static final Long NON_EXISTING_ID = -1L;

    @Mock
    private SensorRepository sensorRepository;

    @InjectMocks
    private SensorService sensorService;

    @Test
    void RegisterSensor_ValidSensorData_ReturnsSavedSensorDto() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.76, 15.88, "127.0.0.1", 8081);
        when(sensorRepository.save(any(Sensor.class))).thenAnswer(invocation -> {
            Sensor sensor = invocation.getArgument(0);
            sensor.setId(1L);
            return sensor;
        });
        SensorDto expectedSensorDto = new SensorDto(
                1L, 45.76, 15.88, "127.0.0.1", 8081);

        // Act
        SensorDto sensorDto = sensorService.registerSensor(sensorDataDto);

        // Assert
        assertThat(sensorDto).isEqualTo(expectedSensorDto);
    }

    @Test
    void GetAllSensors_ExistingSensors_ReturnsAllSensorDtos() {
        // Arrange
        Sensor sensor1 = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        Sensor sensor2 = getSensor(2L, "127.0.0.2", 8082, 45.80, 14.44);
        when(sensorRepository.findAll()).thenReturn(List.of(sensor1, sensor2));

        // Act
        List<SensorDto> sensorDtos = sensorService.getAllSensors();

        // Assert
        assertThat(sensorDtos).containsExactly(
                new SensorDto(1L, 45.76, 15.88, "127.0.0.1", 8081),
                new SensorDto(2L, 45.80, 14.44, "127.0.0.2", 8082)
        );
    }

    @Test
    void GetAllSensors_NoSensors_ReturnsEmptyList() {
        // Arrange
        when(sensorRepository.findAll()).thenReturn(List.of());

        // Act
        List<SensorDto> sensorDtos = sensorService.getAllSensors();

        // Assert
        assertThat(sensorDtos).isEmpty();
    }

    @Test
    void GetSensorById_ExistingId_ReturnsSensorDto() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        SensorDto expectedSensorDto = new SensorDto(
                1L, 45.76, 15.88, "127.0.0.1", 8081);

        // Act
        SensorDto sensorDto = sensorService.getSensorById(1L);

        // Assert
        assertThat(sensorDto).isEqualTo(expectedSensorDto);
    }

    @Test
    void GetSensorById_NonExistingId_ThrowsSensorNotFoundException() {
        // Arrange
        when(sensorRepository.findByIdOrThrow(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        Throwable throwable = catchThrowable(() -> sensorService.getSensorById(NON_EXISTING_ID));

        // Assert
        assertThat(throwable).isInstanceOf(SensorNotFoundException.class);
    }

    @Test
    void GetNearestNeighbour_MultipleOtherSensors_ReturnsClosestSensor() {
        // Arrange
        Sensor sensor1 = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        Sensor sensor2 = getSensor(2L, "127.0.0.2", 8082, 45.36, 14.88);
        Sensor sensor3 = getSensor(3L, "127.0.0.3", 8083, 45.70, 16.00);
        Sensor sensor4 = getSensor(4L, "127.0.0.4", 8084, 43.76, 16.88);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor1);
        when(sensorRepository.findAll()).thenReturn(List.of(sensor1, sensor2, sensor3, sensor4));
        SensorDataDto expectedSensorDataDto = new SensorDataDto(
                45.70, 16.00, "127.0.0.3", 8083);

        // Act
        Optional<SensorDataDto> nearestNeighbour = sensorService.getNearestNeighbour(1L);

        // Assert
        assertThat(nearestNeighbour).contains(expectedSensorDataDto);
    }

    @Test
    void GetNearestNeighbour_NoOtherSensors_ReturnsEmptyOptional() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(sensorRepository.findAll()).thenReturn(List.of(sensor));

        // Act
        Optional<SensorDataDto> nearestNeighbour = sensorService.getNearestNeighbour(1L);

        // Assert
        assertThat(nearestNeighbour).isEmpty();
    }

    @Test
    void GetNearestNeighbour_NonExistingId_ThrowsSensorNotFoundException() {
        // Arrange
        when(sensorRepository.findByIdOrThrow(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        Throwable throwable = catchThrowable(() -> sensorService.getNearestNeighbour(NON_EXISTING_ID));

        // Assert
        assertThat(throwable).isInstanceOf(SensorNotFoundException.class);
    }

}
