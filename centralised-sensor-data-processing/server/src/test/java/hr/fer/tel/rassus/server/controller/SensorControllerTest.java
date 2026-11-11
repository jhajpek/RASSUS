package hr.fer.tel.rassus.server.controller;

import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.dto.SensorDto;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import hr.fer.tel.rassus.server.service.SensorService;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(SensorController.class)
public class SensorControllerTest {

    private static final Long NON_EXISTING_ID = -1L;
    private static final String SENSORS_URI = "/api/sensors";
    private static final String SENSOR_URI = SENSORS_URI + "/{id}";
    private static final String NEAREST_NEIGHBOUR_URI = SENSOR_URI + "/nearest-neighbour";

    @Autowired
    private MockMvcTester mockMvcTester;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SensorService sensorService;

    @Test
    void CreateSensor_ValidSensorData_ReturnsCreatedWithLocationAndSensorDto() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.76, 15.88, "127.0.0.1", 8081);
        SensorDto expectedSensorDto = new SensorDto(
                1L, 45.76, 15.88, "127.0.0.1", 8081);
        when(sensorService.registerSensor(sensorDataDto)).thenReturn(expectedSensorDto);

        // Act
        MvcTestResult result = postSensor(objectMapper.writeValueAsString(sensorDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().hasValue(HttpHeaders.LOCATION, "http://localhost/api/sensors/1");
        assertThat(result).bodyJson().convertTo(SensorDto.class).isEqualTo(expectedSensorDto);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("getInvalidSensorDataArgumentsStream")
    void CreateSensor_InvalidField_ReturnsBadRequest(
            String field, String description, SensorDataDto sensorDataDto) {
        // No Arrange

        // Act
        MvcTestResult result = postSensor(objectMapper.writeValueAsString(sensorDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(sensorService);
    }

    @Test
    void CreateSensor_InvalidJson_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = postSensor("not-json");

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(sensorService);
    }

    @Test
    void CreateSensor_DuplicateIpAndPort_ReturnsConflict() {
        // Arrange
        SensorDataDto sensorDataDto = new SensorDataDto(
                45.76, 15.88, "127.0.0.1", 8081);
        when(sensorService.registerSensor(any(SensorDataDto.class))).
                thenThrow(new DataIntegrityViolationException(""));

        // Act
        MvcTestResult result = postSensor(objectMapper.writeValueAsString(sensorDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.CONFLICT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetAllSensors_ExistingSensors_ReturnsOkWithAllSensorDtos() {
        // Arrange
        SensorDto sensorDto1 = new SensorDto(1L, 45.76, 15.88, "127.0.0.1", 8081);
        SensorDto sensorDto2 = new SensorDto(2L, 45.80, 14.44, "127.0.0.2", 8082);
        when(sensorService.getAllSensors()).thenReturn(List.of(sensorDto1, sensorDto2));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSORS_URI).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(SensorDto.class)).
                containsExactly(sensorDto1, sensorDto2);
    }

    @Test
    void GetAllSensors_NoSensors_ReturnsOkWithEmptyList() {
        // Arrange
        when(sensorService.getAllSensors()).thenReturn(List.of());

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
        SensorDto expectedSensorDto = new SensorDto(
                1L, 45.76, 15.88, "127.0.0.1", 8081);
        when(sensorService.getSensorById(1L)).thenReturn(expectedSensorDto);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSOR_URI, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(SensorDto.class).isEqualTo(expectedSensorDto);
    }

    @Test
    void GetSensorById_NonExistingId_ReturnsNoContent() {
        // Arrange
        when(sensorService.getSensorById(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSOR_URI, NON_EXISTING_ID).exchange();
        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetSensorById_InvalidId_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(SENSOR_URI, "not-long").exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(sensorService);
    }

    @Test
    void GetNearestNeighbour_NeighbourExists_ReturnsOkWithSensorDataDto() {
        // Arrange
        SensorDataDto expectedSensorDataDto = new SensorDataDto(
                45.70, 16.00, "127.0.0.3", 8083);
        when(sensorService.getNearestNeighbour(1L)).thenReturn(Optional.of(expectedSensorDataDto));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(SensorDataDto.class).isEqualTo(expectedSensorDataDto);
    }

    @Test
    void GetNearestNeighbour_NoOtherSensors_ReturnsNoContent() {
        // Arrange
        when(sensorService.getNearestNeighbour(1L)).thenReturn(Optional.empty());

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetNearestNeighbour_NonExistingId_ReturnsNoContent() {
        // Arrange
        when(sensorService.getNearestNeighbour(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(NEAREST_NEIGHBOUR_URI, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    private MvcTestResult postSensor(String content) {
        return mockMvcTester.post().
                uri(SENSORS_URI).
                contentType(MediaType.APPLICATION_JSON).
                content(content).
                exchange();
    }

    private static Stream<Arguments> getInvalidSensorDataArgumentsStream() {
        return Stream.of(
                Arguments.of("latitude", "null", new SensorDataDto(null, 15.88, "127.0.0.1", 8081)),
                Arguments.of("latitude", "below -90", new SensorDataDto(-90.1, 15.88, "127.0.0.1", 8081)),
                Arguments.of("latitude", "above 90", new SensorDataDto(90.1, 15.88, "127.0.0.1", 8081)),
                Arguments.of("longitude", "null", new SensorDataDto(45.76, null, "127.0.0.1", 8081)),
                Arguments.of("longitude", "below -180", new SensorDataDto(45.76, -180.1, "127.0.0.1", 8081)),
                Arguments.of("longitude", "above 180", new SensorDataDto(45.76, 180.1, "127.0.0.1", 8081)),
                Arguments.of("ip", "null", new SensorDataDto(45.76, 15.88, null, 8081)),
                Arguments.of("ip", "not an address", new SensorDataDto(45.76, 15.88, "random-text", 8081)),
                Arguments.of("ip", "octet above 255", new SensorDataDto(45.76, 15.88, "256.0.0.1", 8081)),
                Arguments.of("port", "null", new SensorDataDto(45.76, 15.88, "127.0.0.1", null)),
                Arguments.of("port", "below 1", new SensorDataDto(45.76, 15.88, "127.0.0.1", 0)),
                Arguments.of("port", "above 65535", new SensorDataDto(45.76, 15.88, "127.0.0.1", 65536))
        );
    }

}
