package hr.fer.tel.rassus.server.repository;

import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static hr.fer.tel.rassus.server.util.TestDataFactory.getValidReading;
import static hr.fer.tel.rassus.server.util.TestDataFactory.getValidSensor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest
public class ReadingRepositoryTest {

    private static final Long NON_EXISTING_ID = -1L;

    @Autowired
    private SensorRepository sensorRepository;

    @Autowired
    private ReadingRepository readingRepository;

    private Sensor sensor1;

    private Sensor sensor2;

    @BeforeEach
    void setUp() {
        sensor1 = sensorRepository.saveAndFlush(getValidSensor("127.0.0.1", 8081));
        sensor2 = sensorRepository.saveAndFlush(getValidSensor("127.0.0.2", 8082));
    }

    @Test
    void FindAllBySensorIdOrderById_SensorWithReadings_ReturnsOnlyItsReadingsOrderedById() {
        // Arrange
        Reading firstReading = readingRepository.saveAndFlush(getValidReading(sensor1));
        readingRepository.saveAndFlush(getValidReading(sensor2));
        Reading thirdReading = readingRepository.saveAndFlush(getValidReading(sensor1));

        // Act
        List<Reading> readings = readingRepository.findAllBySensorIdOrderById(sensor1.getId());

        // Assert
        assertThat(readings).extracting(Reading::getSensor).containsOnly(sensor1);
        assertThat(readings).containsExactly(firstReading, thirdReading);
    }

    @Test
    void FindAllBySensorIdOrderById_SensorWithoutReadings_ReturnsEmptyList() {
        // Arrange
        readingRepository.saveAndFlush(getValidReading(sensor2));

        // Act
        List<Reading> readings = readingRepository.findAllBySensorIdOrderById(sensor1.getId());

        // Assert
        assertThat(readings).isEmpty();
    }

    @Test
    void FindByIdAndSensorId_ReadingBelongsToSensor_ReturnsReading() {
        // Arrange
        Reading savedReading = readingRepository.saveAndFlush(getValidReading(sensor1));

        // Act
        Optional<Reading> foundReading = readingRepository.
                findByIdAndSensorId(savedReading.getId(), sensor1.getId());

        // Assert
        assertThat(foundReading).contains(savedReading);
    }

    @Test
    void FindByIdAndSensorId_ReadingBelongsToOtherSensor_ReturnsEmpty() {
        // Arrange
        Reading savedReading = readingRepository.saveAndFlush(getValidReading(sensor2));

        // Act
        Optional<Reading> foundReading = readingRepository.
                findByIdAndSensorId(savedReading.getId(), sensor1.getId());

        // Assert
        assertThat(foundReading).isEmpty();
    }

    @Test
    void FindByIdAndSensorId_NonExistingReading_ReturnsEmpty() {
        // No Arrange

        // Act
        Optional<Reading> foundReading = readingRepository.
                findByIdAndSensorId(NON_EXISTING_ID, sensor1.getId());

        // Assert
        assertThat(foundReading).isEmpty();
    }

    @Test
    void SaveAndFlush_NonExistingSensor_ThrowsDataIntegrityViolationException() {
        // Arrange
        Sensor nonExistingSensor = getValidSensor("127.0.0.3", 8083);
        nonExistingSensor.setId(NON_EXISTING_ID);
        Reading reading = getValidReading(nonExistingSensor);

        // Act
        Throwable throwable = catchThrowable(() -> readingRepository.saveAndFlush(reading));

        // Assert
        assertThat(throwable).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("getInvalidReadingArgumentsStream")
    void SaveAndFlush_InvalidField_ThrowsConstraintViolationException(
            String field, String description, Consumer<Reading> readingConsumer) {
        // Arrange
        Reading reading = getValidReading(sensor1);
        readingConsumer.accept(reading);

        // Act
        Throwable throwable = catchThrowable(() -> readingRepository.saveAndFlush(reading));

        // Assert
        assertThat(throwable).isInstanceOfSatisfying(
                ConstraintViolationException.class,
                exception -> assertThat(exception.getConstraintViolations()).
                        extracting(violation -> violation.getPropertyPath().toString()).
                        containsExactly(field)
        );
    }

    private static Stream<Arguments> getInvalidReadingArgumentsStream() {
        return Stream.of(
                getInvalidReadingArguments("sensor", "null", reading -> reading.setSensor(null)),
                getInvalidReadingArguments("temperature", "null", reading -> reading.setTemperature(null)),
                getInvalidReadingArguments("pressure", "null", reading -> reading.setPressure(null)),
                getInvalidReadingArguments("pressure", "negative", reading -> reading.setPressure(-0.1)),
                getInvalidReadingArguments("pressure", "zero", reading -> reading.setPressure(0.0)),
                getInvalidReadingArguments("humidity", "null", reading -> reading.setHumidity(null)),
                getInvalidReadingArguments("humidity", "negative", reading -> reading.setHumidity(-0.1)),
                getInvalidReadingArguments("humidity", "above 100", reading -> reading.setHumidity(100.1)),
                getInvalidReadingArguments("co", "negative", reading -> reading.setCo(-0.1)),
                getInvalidReadingArguments("co", "zero", reading -> reading.setCo(0.0)),
                getInvalidReadingArguments("no2", "negative", reading -> reading.setNo2(-0.1)),
                getInvalidReadingArguments("no2", "zero", reading -> reading.setNo2(0.0)),
                getInvalidReadingArguments("so2", "negative", reading -> reading.setSo2(-0.1)),
                getInvalidReadingArguments("so2", "zero", reading -> reading.setSo2(0.0))
        );
    }

    private static Arguments getInvalidReadingArguments(
            String field, String description, Consumer<Reading> readingConsumer) {
        return Arguments.of(field, description, readingConsumer);
    }

}
