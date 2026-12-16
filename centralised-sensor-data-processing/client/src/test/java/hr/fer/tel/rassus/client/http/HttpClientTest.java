package hr.fer.tel.rassus.client.http;

import hr.fer.tel.rassus.client.dto.ReadingDataDto;
import hr.fer.tel.rassus.client.dto.ReadingDto;
import hr.fer.tel.rassus.client.dto.SensorDataDto;
import hr.fer.tel.rassus.client.dto.SensorDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

public class HttpClientTest {

    private static final String BASE_URL = "http://localhost:8080";

    private MockRestServiceServer server;

    private HttpClient httpClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        httpClient = new HttpClient(builder.build());
    }

    @Test
    void CreateSensor_ValidSensorData_PostsSensorAndReturnsRegisteredSensor() {
        // Arrange
        server.expect(requestTo(BASE_URL + "/api/sensors"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"latitude": 45.8, "longitude": 15.9, "ip": "localhost", "port": 8081}
                        """))
                .andRespond(withSuccess("""
                        {"id": 1, "latitude": 45.8, "longitude": 15.9, "ip": "localhost", "port": 8081}
                        """, MediaType.APPLICATION_JSON));

        // Act
        SensorDto sensorDto = httpClient.createSensor(new SensorDataDto(45.8, 15.9, "localhost", 8081));

        // Assert
        assertThat(sensorDto).isEqualTo(new SensorDto(1L, 45.8, 15.9, "localhost", 8081));
        server.verify();
    }

    @Test
    void GetNearestNeighbour_NeighbourExists_ReturnsNeighbour() {
        // Arrange
        server.expect(requestTo(BASE_URL + "/api/sensors/1/nearest-neighbour"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"latitude": 45.8, "longitude": 15.9, "ip": "localhost", "port": 8082}
                        """, MediaType.APPLICATION_JSON));

        // Act
        Optional<SensorDataDto> neighbour = httpClient.getNearestNeighbour(1L);

        // Assert
        assertThat(neighbour).contains(new SensorDataDto(45.8, 15.9, "localhost", 8082));
        server.verify();
    }

    @Test
    void GetNearestNeighbour_ServerRespondsNoContent_ReturnsEmpty() {
        // Arrange
        server.expect(requestTo(BASE_URL + "/api/sensors/1/nearest-neighbour"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withNoContent());

        // Act
        Optional<SensorDataDto> neighbour = httpClient.getNearestNeighbour(1L);

        // Assert
        assertThat(neighbour).isEmpty();
        server.verify();
    }

    @Test
    void CreateReading_ValidReading_PostsReadingForSensorAndReturnsSavedReading() {
        // Arrange
        server.expect(requestTo(BASE_URL + "/api/sensors/1/readings"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"temperature": 20.0, "pressure": 1000.0, "humidity": 40.0, "no2": 50.0}
                        """))
                .andRespond(withSuccess("""
                        {"id": 7, "temperature": 20.0, "pressure": 1000.0, "humidity": 40.0, "no2": 50.0}
                        """, MediaType.APPLICATION_JSON));

        // Act
        ReadingDto readingDto = httpClient.createReading(
                1L, new ReadingDataDto(20.0, 1000.0, 40.0, null, 50.0, null)
        );

        // Assert
        assertThat(readingDto).isEqualTo(new ReadingDto(7L, 20.0, 1000.0, 40.0, null, 50.0, null));
        server.verify();
    }

}
