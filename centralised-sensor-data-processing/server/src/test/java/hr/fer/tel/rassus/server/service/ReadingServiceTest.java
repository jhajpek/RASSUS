package hr.fer.tel.rassus.server.service;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.exception.ReadingNotFoundException;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import hr.fer.tel.rassus.server.repository.ReadingRepository;
import hr.fer.tel.rassus.server.repository.SensorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static hr.fer.tel.rassus.server.util.TestDataFactory.getReading;
import static hr.fer.tel.rassus.server.util.TestDataFactory.getSensor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ReadingServiceTest {

    private static final Long NON_EXISTING_ID = -1L;

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private ReadingRepository readingRepository;

    @InjectMocks
    private ReadingService readingService;

    @Test
    void CreateReading_ExistingSensor_ReturnsSavedReadingDto() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(readingRepository.save(any(Reading.class))).thenAnswer(invocation -> {
            Reading reading = invocation.getArgument(0);
            reading.setId(1L);
            return reading;
        });
        ArgumentCaptor<Reading> readingCaptor = ArgumentCaptor.forClass(Reading.class);
        ReadingDto expectedReadingDto = new ReadingDto(
                1L, 32.0, 1109.0, 40.0, 1.5, 2.5, null);

        // Act
        ReadingDto readingDto = readingService.createReading(1L, readingDataDto);

        // Assert
        assertThat(readingDto).isEqualTo(expectedReadingDto);
        verify(readingRepository).save(readingCaptor.capture());
        assertThat(readingCaptor.getValue().getSensor()).isSameAs(sensor);
    }

    @Test
    void CreateReading_NonExistingSensor_ThrowsSensorNotFoundException() {
        // Arrange
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);
        when(sensorRepository.findByIdOrThrow(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        Throwable throwable = catchThrowable(() -> readingService.createReading(NON_EXISTING_ID, readingDataDto));

        // Assert
        assertThat(throwable).isInstanceOf(SensorNotFoundException.class);
        verifyNoInteractions(readingRepository);
    }

    @Test
    void GetAllSensorReadings_SensorWithReadings_ReturnsReadingDtosInOrder() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        Reading reading1 = getReading(1L, sensor, 32.0, 1109.0, 40.0);
        Reading reading2 = getReading(2L, sensor, 25.0, 1013.0, 55.0);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(readingRepository.findAllBySensorIdOrderById(1L)).thenReturn(List.of(reading1, reading2));

        // Act
        List<ReadingDto> readingDtos = readingService.getAllSensorReadings(1L);

        // Assert
        assertThat(readingDtos).containsExactly(
                new ReadingDto(1L, 32.0, 1109.0, 40.0, null, null, null),
                new ReadingDto(2L, 25.0, 1013.0, 55.0, null, null, null)
        );
    }

    @Test
    void GetAllSensorReadings_SensorWithoutReadings_ReturnsEmptyList() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(readingRepository.findAllBySensorIdOrderById(1L)).thenReturn(List.of());

        // Act
        List<ReadingDto> readingDtos = readingService.getAllSensorReadings(1L);

        // Assert
        assertThat(readingDtos).isEmpty();
    }

    @Test
    void GetAllSensorReadings_NonExistingSensor_ThrowsSensorNotFoundException() {
        // Arrange
        when(sensorRepository.findByIdOrThrow(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        Throwable throwable = catchThrowable(() -> readingService.getAllSensorReadings(NON_EXISTING_ID));

        // Assert
        assertThat(throwable).isInstanceOf(SensorNotFoundException.class);
        verifyNoInteractions(readingRepository);
    }

    @Test
    void GetSpecificSensorReading_ExistingReading_ReturnsReadingDto() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        Reading reading = getReading(2L, sensor, 32.0, 1109.0, 40.0);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(readingRepository.findByIdAndSensorId(2L, 1L)).thenReturn(Optional.of(reading));
        ReadingDto expectedReadingDto = new ReadingDto(
                2L, 32.0, 1109.0, 40.0, null, null, null);

        // Act
        ReadingDto readingDto = readingService.getSpecificSensorReading(1L, 2L);

        // Assert
        assertThat(readingDto).isEqualTo(expectedReadingDto);
    }

    @Test
    void GetSpecificSensorReading_NonExistingReading_ThrowsReadingNotFoundException() {
        // Arrange
        Sensor sensor = getSensor(1L, "127.0.0.1", 8081, 45.76, 15.88);
        when(sensorRepository.findByIdOrThrow(1L)).thenReturn(sensor);
        when(readingRepository.findByIdAndSensorId(NON_EXISTING_ID, 1L)).thenReturn(Optional.empty());

        // Act
        Throwable throwable = catchThrowable(() -> readingService.getSpecificSensorReading(1L, NON_EXISTING_ID));

        // Assert
        assertThat(throwable).
                isInstanceOf(ReadingNotFoundException.class).
                hasMessage("Reading with id -1 does not exist for sensor with id 1");
    }

    @Test
    void GetSpecificSensorReading_NonExistingSensor_ThrowsSensorNotFoundException() {
        // Arrange
        when(sensorRepository.findByIdOrThrow(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        Throwable throwable = catchThrowable(() -> readingService.getSpecificSensorReading(NON_EXISTING_ID, 1L));

        // Assert
        assertThat(throwable).isInstanceOf(SensorNotFoundException.class);
        verifyNoInteractions(readingRepository);
    }

}
