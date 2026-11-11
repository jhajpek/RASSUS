package hr.fer.tel.rassus.server.controller;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.exception.ReadingNotFoundException;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import hr.fer.tel.rassus.server.service.ReadingService;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@WebMvcTest(ReadingController.class)
public class ReadingControllerTest {

    private static final Long NON_EXISTING_ID = -1L;
    private static final String READINGS_URI = "/api/sensors/{sensorId}/readings";
    private static final String READING_URI = READINGS_URI + "/{id}";

    @Autowired
    private MockMvcTester mockMvcTester;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReadingService readingService;

    @Test
    void CreateReading_ValidReadingData_ReturnsCreatedWithLocationAndReadingDto() {
        // Arrange
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);
        ReadingDto expectedReadingDto = new ReadingDto(
                1L, 32.0, 1109.0, 40.0, 1.5, 2.5, null);
        when(readingService.createReading(1L, readingDataDto)).thenReturn(expectedReadingDto);

        // Act
        MvcTestResult result = postReading(1L, objectMapper.writeValueAsString(readingDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).headers().hasValue(HttpHeaders.LOCATION, "http://localhost/api/sensors/1/readings/1");
        assertThat(result).bodyJson().convertTo(ReadingDto.class).isEqualTo(expectedReadingDto);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("getInvalidReadingDataArgumentsStream")
    void CreateReading_InvalidField_ReturnsBadRequest(
            String field, String description, ReadingDataDto readingDataDto) {
        // No Arrange

        // Act
        MvcTestResult result = postReading(1L, objectMapper.writeValueAsString(readingDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    @Test
    void CreateReading_InvalidJson_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = postReading(1L, "not-json");

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    @Test
    void CreateReading_NonExistingSensor_ReturnsNoContent() {
        // Arrange
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);
        when(readingService.createReading(eq(NON_EXISTING_ID), any(ReadingDataDto.class))).
                thenThrow(new SensorNotFoundException(""));

        // Act
        MvcTestResult result = postReading(NON_EXISTING_ID, objectMapper.writeValueAsString(readingDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void CreateReading_InvalidSensorId_ReturnsBadRequest() {
        // Arrange
        ReadingDataDto readingDataDto = new ReadingDataDto(
                32.0, 1109.0, 40.0, 1.5, 2.5, null);

        // Act
        MvcTestResult result = postReading("not-long", objectMapper.writeValueAsString(readingDataDto));

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    @Test
    void GetReadingsBySensorId_ExistingReadings_ReturnsOkWithAllReadingDtos() {
        // Arrange
        ReadingDto readingDto1 = new ReadingDto(1L, 32.0, 1109.0, 40.0, 1.5, 2.5, null);
        ReadingDto readingDto2 = new ReadingDto(2L, 25.0, 1013.0, 55.0, null, null, null);
        when(readingService.getAllSensorReadings(1L)).thenReturn(List.of(readingDto1, readingDto2));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(ReadingDto.class)).
                containsExactly(readingDto1, readingDto2);
    }

    @Test
    void GetReadingsBySensorId_NoReadings_ReturnsOkWithEmptyList() {
        // Arrange
        when(readingService.getAllSensorReadings(1L)).thenReturn(List.of());

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().
                convertTo(InstanceOfAssertFactories.list(ReadingDto.class)).
                isEmpty();
    }

    @Test
    void GetReadingsBySensorId_NonExistingSensor_ReturnsNoContent() {
        // Arrange
        when(readingService.getAllSensorReadings(NON_EXISTING_ID)).thenThrow(new SensorNotFoundException(""));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingsBySensorId_InvalidSensorId_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READINGS_URI, "not-long").exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    @Test
    void GetReadingById_ExistingReading_ReturnsOkWithReadingDto() {
        // Arrange
        ReadingDto expectedReadingDto = new ReadingDto(
                1L, 32.0, 1109.0, 40.0, 1.5, 2.5, null);
        when(readingService.getSpecificSensorReading(1L, 1L)).thenReturn(expectedReadingDto);

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, 1L, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().convertTo(ReadingDto.class).isEqualTo(expectedReadingDto);
    }

    @Test
    void GetReadingById_NonExistingReading_ReturnsNoContent() {
        // Arrange
        when(readingService.getSpecificSensorReading(1L, NON_EXISTING_ID)).
                thenThrow(new ReadingNotFoundException(""));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, 1L, NON_EXISTING_ID).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingById_NonExistingSensor_ReturnsNoContent() {
        // Arrange
        when(readingService.getSpecificSensorReading(NON_EXISTING_ID, 1L)).
                thenThrow(new SensorNotFoundException(""));

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, NON_EXISTING_ID, 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result).body().isEmpty();
    }

    @Test
    void GetReadingById_InvalidSensorId_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, "not-long", 1L).exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    @Test
    void GetReadingById_InvalidId_ReturnsBadRequest() {
        // No Arrange

        // Act
        MvcTestResult result = mockMvcTester.get().uri(READING_URI, 1L, "not-long").exchange();

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(readingService);
    }

    private MvcTestResult postReading(Object sensorId, String content) {
        return mockMvcTester.post().
                uri(READINGS_URI, sensorId).
                contentType(MediaType.APPLICATION_JSON).
                content(content).
                exchange();
    }

    private static Stream<Arguments> getInvalidReadingDataArgumentsStream() {
        return Stream.of(
                Arguments.of("temperature", "null", new ReadingDataDto(null, 1109.0, 40.0, 1.5, 2.5, null)),
                Arguments.of("pressure", "null", new ReadingDataDto(32.0, null, 40.0, 1.5, 2.5, null)),
                Arguments.of("pressure", "zero", new ReadingDataDto(32.0, 0.0, 40.0, 1.5, 2.5, null)),
                Arguments.of("pressure", "negative", new ReadingDataDto(32.0, -1.0, 40.0, 1.5, 2.5, null)),
                Arguments.of("humidity", "null", new ReadingDataDto(32.0, 1109.0, null, 1.5, 2.5, null)),
                Arguments.of("humidity", "below 0", new ReadingDataDto(32.0, 1109.0, -0.1, 1.5, 2.5, null)),
                Arguments.of("humidity", "above 100", new ReadingDataDto(32.0, 1109.0, 100.1, 1.5, 2.5, null)),
                Arguments.of("co", "zero", new ReadingDataDto(32.0, 1109.0, 40.0, 0.0, 2.5, null)),
                Arguments.of("co", "negative", new ReadingDataDto(32.0, 1109.0, 40.0, -1.0, 2.5, null)),
                Arguments.of("no2", "zero", new ReadingDataDto(32.0, 1109.0, 40.0, 1.5, 0.0, null)),
                Arguments.of("no2", "negative", new ReadingDataDto(32.0, 1109.0, 40.0, 1.5, -1.0, null)),
                Arguments.of("so2", "zero", new ReadingDataDto(32.0, 1109.0, 40.0, 1.5, 2.5, 0.0)),
                Arguments.of("so2", "negative", new ReadingDataDto(32.0, 1109.0, 40.0, 1.5, 2.5, -1.0))
        );
    }

}
