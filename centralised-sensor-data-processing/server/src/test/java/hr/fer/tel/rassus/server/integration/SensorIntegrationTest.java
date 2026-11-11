package hr.fer.tel.rassus.server.integration;

import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.dto.SensorDto;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.repository.SensorRepository;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static hr.fer.tel.rassus.server.util.TestDataFactory.getSensor;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
public class SensorIntegrationTest {

    private static final Long NON_EXISTING_ID = -1L;
    private static final String SENSORS_URI = "/api/sensors";
    private static final String SENSOR_URI = SENSORS_URI + "/{id}";
    private static final String NEAREST_NEIGHBOUR_URI = SENSOR_URI + "/nearest-neighbour";

    @Autowired
    private MockMvcTester mockMvcTester;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SensorRepository sensorRepository;

    @BeforeEach
    void setUp() {
        sensorRepository.deleteAll();
    }

    @Test
    void CreateSensor_ValidSensorData_ReturnsCreatedWithLocationAndSensorDtoAndPersistsSensor() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.76, 15.88, "127.0.0.1", 8081);

        // Act
        MvcTestResult result = postSensor(sensorDataDto);

        // Assert
        List<Sensor> sensors = sensorRepository.findAll();
        assertThat(sensors).hasSize(1);
        Long id = sensors.getFirst().getId();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().hasValue(HttpHeaders.LOCATION, "http://localhost/api/sensors/" + id);
        assertThat(result).bodyJson().convertTo(SensorDto.class).isEqualTo(
                new SensorDto(id, 45.76, 15.88, "127.0.0.1", 8081));
    }

    @Test
    void CreateSensor_ValidSensorData_SensorAvailableAtReturnedLocation() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.76, 15.88, "127.0.0.1", 8081);
        String location = postSensor(sensorDataDto).getResponse().getHeader(HttpHeaders.LOCATION);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(location == null ? "" : location).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(SensorDto.class).satisfies(sensorDto -> {
            assertThat(sensorDto.latitude()).isEqualTo(45.76);
            assertThat(sensorDto.longitude()).isEqualTo(15.88);
            assertThat(sensorDto.ip()).isEqualTo("127.0.0.1");
            assertThat(sensorDto.port()).isEqualTo(8081);
        });
    }

    @Test
    void CreateSensor_InvalidSensorData_ReturnsBadRequestAndDoesNotPersistSensor() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                90.1, 15.88, "127.0.0.1", 8081);

        // Act
        MvcTestResult result = postSensor(sensorDataDto);

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(sensorRepository.count()).isZero();
    }

    @Test
    void CreateSensor_DuplicateIpAndPort_ReturnsConflictAndDoesNotPersistSensor() {
        // Arrange
        saveSensor("127.0.0.1", 8081, 45.76, 15.88);
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.80, 14.44, "127.0.0.1", 8081);

        // Act
        MvcTestResult result = postSensor(sensorDataDto);

        // Assert
        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(sensorRepository.count()).isOne();
    }

    @Test
    void GetAllSensors_ExistingSensors_ReturnsOkWithAllSensorDtos() {
        // Arrange
        Sensor sensor1 = saveSensor("127.0.0.1", 8081, 45.76, 15.88);
        Sensor sensor2 = saveSensor("127.0.0.2", 8082, 45.80, 14.44);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSORS_URI).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(SensorDto.class)).
                containsExactlyInAnyOrder(
                        new SensorDto(sensor1.getId(), 45.76, 15.88, "127.0.0.1", 8081),
                        new SensorDto(sensor2.getId(), 45.80, 14.44, "127.0.0.2", 8082)
                );
    }

    @Test
    void GetAllSensors_NoSensors_ReturnsOkWithEmptyList() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSORS_URI).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(SensorDto.class)).
                isEmpty();
    }

    @Test
    void GetSensorById_ExistingId_ReturnsOkWithSensorDto() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081, 45.76, 15.88);
        SensorDto expectedSensorDto = new SensorDto(
                sensor.getId(), 45.76, 15.88, "127.0.0.1", 8081);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSOR_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(SensorDto.class).isEqualTo(expectedSensorDto);
    }

    @Test
    void GetSensorById_NonExistingId_ReturnsNoContent() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSOR_URI, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetNearestNeighbour_MultipleOtherSensors_ReturnsOkWithClosestSensor() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081, 45.76, 15.88);
        saveSensor("127.0.0.2", 8082, 45.36, 14.88);
        saveSensor("127.0.0.3", 8083, 45.70, 16.00);
        saveSensor("127.0.0.4", 8084, 43.76, 16.88);
        SensorDataDto expectedSensorDataDto = new SensorDataDto(
                45.70, 16.00, "127.0.0.3", 8083);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(SensorDataDto.class).isEqualTo(expectedSensorDataDto);
    }

    @Test
    void GetNearestNeighbour_NoOtherSensors_ReturnsNoContent() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081, 45.76, 15.88);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetNearestNeighbour_NonExistingId_ReturnsNoContent() {
        // Arrange
        saveSensor("127.0.0.1", 8081, 45.76, 15.88);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    private MvcTestResult postSensor(SensorDataDto sensorDataDto) {
        return mockMvcTester.post().
                uri(SENSORS_URI).
                contentType(MediaType.APPLICATION_JSON).
                content(objectMapper.writeValueAsString(sensorDataDto)).
                exchange();
    }

    private Sensor saveSensor(String ip, int port, double latitude, double longitude) {
        return sensorRepository.saveAndFlush(getSensor(null, ip, port, latitude, longitude));
    }

}
