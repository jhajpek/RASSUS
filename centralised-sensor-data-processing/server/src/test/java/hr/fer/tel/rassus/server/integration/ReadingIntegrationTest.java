package hr.fer.tel.rassus.server.integration;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.repository.ReadingRepository;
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

import static hr.fer.tel.rassus.server.util.TestDataFactory.getReading;
import static hr.fer.tel.rassus.server.util.TestDataFactory.getSensor;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
public class ReadingIntegrationTest {

    private static final Long NON_EXISTING_ID = -1L;
    private static final String READINGS_URI = "/api/sensors/{sensorId}/readings";
    private static final String READING_URI = READINGS_URI + "/{id}";

    @Autowired
    private MockMvcTester mockMvcTester;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SensorRepository sensorRepository;

    @Autowired
    private ReadingRepository readingRepository;

    @BeforeEach
    void setUp() {
        readingRepository.deleteAll();
        sensorRepository.deleteAll();
    }

    @Test
    void CreateReading_ValidReadingData_ReturnsCreatedAndPersistsReading() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);

        // Act
        MvcTestResult result = postReading(sensor.getId(), readingDataDto);

        // Assert
        List<Reading> readings = readingRepository.findAllBySensorIdOrderById(sensor.getId());
        assertThat(readings).hasSize(1);
        Long id = readings.getFirst().getId();
        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().hasValue(
                HttpHeaders.LOCATION,
                "http://localhost/api/sensors/" + sensor.getId() + "/readings/" + id
        );
        assertThat(result).bodyJson().convertTo(ReadingDto.class).isEqualTo(
                new ReadingDto(id, 32.0, 1109.0, 40.0, 1.5, 2.5, null));
    }

    @Test
    void CreateReading_ValidReadingData_ReadingAvailableAtReturnedLocation() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);
        String location = postReading(sensor.getId(), readingDataDto).getResponse().getHeader(HttpHeaders.LOCATION);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(location == null ? "" : location).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(ReadingDto.class).satisfies(readingDto -> {
            assertThat(readingDto.temperature()).isEqualTo(32.0);
            assertThat(readingDto.pressure()).isEqualTo(1109.0);
            assertThat(readingDto.humidity()).isEqualTo(40.0);
            assertThat(readingDto.co()).isEqualTo(1.5);
            assertThat(readingDto.no2()).isEqualTo(2.5);
            assertThat(readingDto.so2()).isNull();
        });
    }

    @Test
    void CreateReading_InvalidReadingData_ReturnsBadRequestAndDoesNotPersistReading() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 100.1, 1.5, 2.5, null);

        // Act
        MvcTestResult result = postReading(sensor.getId(), readingDataDto);

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(readingRepository.count()).isZero();
    }

    @Test
    void CreateReading_NonExistingSensor_ReturnsNoContentAndDoesNotPersistReading() {
        // Arrange
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);

        // Act
        MvcTestResult result = postReading(NON_EXISTING_ID, readingDataDto);

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
        assertThat(readingRepository.count()).isZero();
    }

    @Test
    void GetReadingsBySensorId_ExistingReadings_ReturnsOkWithAllReadingDtosInOrder() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        Reading reading1 = saveReading(sensor, 32.0, 1109.0, 40.0);
        Reading reading2 = saveReading(sensor, 25.0, 1013.0, 55.0);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(ReadingDto.class)).
                containsExactly(
                        new ReadingDto(
                                reading1.getId(), 32.0, 1109.0, 40.0,
                                null, null, null
                        ),
                        new ReadingDto(
                                reading2.getId(), 25.0, 1013.0, 55.0,
                                null, null, null
                        )
                );
    }

    @Test
    void GetReadingsBySensorId_OtherSensorHasReadings_ReturnsOkWithOnlyOwnReadingDtos() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        Sensor otherSensor = saveSensor("127.0.0.2", 8082);
        Reading reading = saveReading(sensor, 32.0, 1109.0, 40.0);
        saveReading(otherSensor, 25.0, 1013.0, 55.0);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(ReadingDto.class)).
                containsExactly(
                        new ReadingDto(
                                reading.getId(), 32.0, 1109.0, 40.0,
                                null, null, null
                        )
                );
    }

    @Test
    void GetReadingsBySensorId_NoReadings_ReturnsOkWithEmptyList() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, sensor.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(ReadingDto.class)).
                isEmpty();
    }

    @Test
    void GetReadingsBySensorId_NonExistingSensor_ReturnsNoContent() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingById_ExistingReading_ReturnsOkWithReadingDto() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        Reading reading = saveReading(sensor, 32.0, 1109.0, 40.0);
        ReadingDto expectedReadingDto = new ReadingDto(
                reading.getId(), 32.0, 1109.0, 40.0, null, null, null);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, sensor.getId(), reading.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(ReadingDto.class).isEqualTo(expectedReadingDto);
    }

    @Test
    void GetReadingById_NonExistingReading_ReturnsNoContent() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, sensor.getId(), NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingById_ReadingOfOtherSensor_ReturnsNoContent() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        Sensor otherSensor = saveSensor("127.0.0.2", 8082);
        Reading otherReading = saveReading(otherSensor, 25.0, 1013.0, 55.0);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, sensor.getId(), otherReading.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingById_NonExistingSensor_ReturnsNoContent() {
        // Arrange
        Sensor sensor = saveSensor("127.0.0.1", 8081);
        Reading reading = saveReading(sensor, 32.0, 1109.0, 40.0);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, NON_EXISTING_ID, reading.getId()).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    private MvcTestResult postReading(Long sensorId, ReadingDataDto readingDataDto) {
        return mockMvcTester.post().
                uri(READINGS_URI, sensorId).
                contentType(MediaType.APPLICATION_JSON).
                content(objectMapper.writeValueAsString(readingDataDto)).
                exchange();
    }

    private Sensor saveSensor(String ip, int port) {
        return sensorRepository.saveAndFlush(getSensor(null, ip, port, 45.76, 15.88));
    }

    private Reading saveReading(Sensor sensor, double temperature, double pressure, double humidity) {
        return readingRepository.saveAndFlush(getReading(null, sensor, temperature, pressure, humidity));
    }

}
