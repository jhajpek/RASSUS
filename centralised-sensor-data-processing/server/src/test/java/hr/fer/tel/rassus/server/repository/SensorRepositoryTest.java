package hr.fer.tel.rassus.server.repository;

import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static hr.fer.tel.rassus.server.util.TestDataFactory.getValidSensor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@DataJpaTest
public class SensorRepositoryTest {

    private static final Long NON_EXISTING_ID = -1L;

    @Autowired
    private SensorRepository sensorRepository;

    @Test
    void FindByIdOrThrow_ExistingId_ReturnsSensor() {
        // Arrange
        Sensor savedSensor = sensorRepository.saveAndFlush(getValidSensor("127.0.0.1", 8081));

        // Act
        Sensor foundSensor = sensorRepository.findByIdOrThrow(savedSensor.getId());

        // Assert
        assertThat(foundSensor).isEqualTo(savedSensor);
    }

    @Test
    void FindByIdOrThrow_NonExistingId_ThrowsSensorNotFoundException() {
        // No Arrange

        // Act
        Throwable throwable = catchThrowable(() -> sensorRepository.findByIdOrThrow(NON_EXISTING_ID));

        // Assert
        assertThat(throwable).
                isInstanceOf(SensorNotFoundException.class).
                hasMessage("Sensor with id -1 does not exist");
    }

    @Test
    void Save_DuplicateIpAndPort_ThrowsDataIntegrityViolationException() {
        // Arrange
        sensorRepository.saveAndFlush(getValidSensor("127.0.0.1", 8081));
        Sensor duplicateSensor = getValidSensor("127.0.0.1", 8081);

        // Act
        Throwable throwable = catchThrowable(() -> sensorRepository.saveAndFlush(duplicateSensor));

        // Assert
        assertThat(throwable).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void Save_SameIpDifferentPort_SavesSensor() {
        // Arrange
        sensorRepository.saveAndFlush(getValidSensor("127.0.0.1", 8081));
        Sensor sameIpSensor = getValidSensor("127.0.0.1", 8082);

        // Act
        Sensor savedSensor = sensorRepository.save(sameIpSensor);

        // Assert
        assertThat(savedSensor.getId()).isNotNull();
    }

    @Test
    void Save_DifferentIpSamePort_SavesSensor() {
        // Arrange
        sensorRepository.saveAndFlush(getValidSensor("127.0.0.1", 8081));
        Sensor samePortSensor = getValidSensor("127.0.0.2", 8081);

        // Act
        Sensor savedSensor = sensorRepository.saveAndFlush(samePortSensor);

        // Assert
        assertThat(savedSensor.getId()).isNotNull();
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("getInvalidSensorArgumentsStream")
    void SaveAndFlush_InvalidField_ThrowsConstraintViolationException(
            String field, String description, Consumer<Sensor> sensorConsumer) {
        // Arrange
        Sensor sensor = getValidSensor("127.0.0.1", 8081);
        sensorConsumer.accept(sensor);

        // Act
        Throwable throwable = catchThrowable(() -> sensorRepository.saveAndFlush(sensor));

        // Assert
        assertThat(throwable).isInstanceOfSatisfying(
                ConstraintViolationException.class,
                exception -> assertThat(exception.getConstraintViolations()).
                        extracting(violation -> violation.getPropertyPath().toString()).
                        containsExactly(field)
        );
    }

    private static Stream<Arguments> getInvalidSensorArgumentsStream() {
        return Stream.of(
                getInvalidSensorArguments("latitude", "null", sensor -> sensor.setLatitude(null)),
                getInvalidSensorArguments("latitude", "below -90", sensor -> sensor.setLatitude(-90.1)),
                getInvalidSensorArguments("latitude", "above 90", sensor -> sensor.setLatitude(90.1)),
                getInvalidSensorArguments("longitude", "null", sensor -> sensor.setLongitude(null)),
                getInvalidSensorArguments("longitude", "below -180", sensor -> sensor.setLongitude(-180.1)),
                getInvalidSensorArguments("longitude", "above 180", sensor -> sensor.setLongitude(180.1)),
                getInvalidSensorArguments("ip", "null", sensor -> sensor.setIp(null)),
                getInvalidSensorArguments("ip", "not an address", sensor -> sensor.setIp("random-text")),
                getInvalidSensorArguments("ip", "octet above 255", sensor -> sensor.setIp("256.0.0.1")),
                getInvalidSensorArguments("port", "null", sensor -> sensor.setPort(null)),
                getInvalidSensorArguments("port", "below 1", sensor -> sensor.setPort(-1)),
                getInvalidSensorArguments("port", "above 65535", sensor -> sensor.setPort(65536))
        );
    }

    private static Arguments getInvalidSensorArguments(
            String field, String description, Consumer<Sensor> sensorConsumer) {
        return Arguments.of(field, description, sensorConsumer);
    }

}
