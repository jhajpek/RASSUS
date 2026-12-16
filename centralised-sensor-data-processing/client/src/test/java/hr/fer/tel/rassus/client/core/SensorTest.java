package hr.fer.tel.rassus.client.core;

import hr.fer.tel.rassus.client.config.SensorProperties;
import hr.fer.tel.rassus.client.dto.ReadingDataDto;
import hr.fer.tel.rassus.client.dto.SensorDataDto;
import hr.fer.tel.rassus.client.dto.SensorDto;
import hr.fer.tel.rassus.client.exception.IllegalSensorStateException;
import hr.fer.tel.rassus.client.grpc.GrpcClient;
import hr.fer.tel.rassus.client.grpc.GrpcServer;
import hr.fer.tel.rassus.client.http.HttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class SensorTest {

    private static final Long SENSOR_ID = 1L;

    private static final long PROCESSING_TIMEOUT_MILLIS = 2000;

    private static final ReadingDataDto FIRST_READING = new ReadingDataDto(
            20.0, 1000.0, 40.0, null, 50.0, null
    );

    private static final SensorDataDto NEIGHBOUR = new SensorDataDto(
            45.8, 15.9, "10.0.0.2", 8082
    );

    @Mock
    private HttpClient httpClient;

    @Mock
    private GrpcClient grpcClient;

    private Sensor sensor;

    @AfterEach
    void stopSensor() {
        if (sensor != null) {
            sensor.stop();
        }
    }

    @Test
    void GetCurrentReading_RightAfterCreation_ReturnsFirstRowWithZeroGasValuesAsNull() {
        // Arrange
        sensor = createSensor("test-readings.csv");

        // Act
        ReadingDataDto reading = sensor.getCurrentReading();

        // Assert
        assertThat(reading).isEqualTo(FIRST_READING);
    }

    @Test
    void Init_CsvWithoutReadings_ThrowsIllegalSensorStateException() {
        // Act
        Throwable throwable = catchThrowable(() -> createSensor("test-readings-empty.csv"));

        // Assert
        assertThat(throwable).isInstanceOf(IllegalSensorStateException.class);
    }

    @Test
    void Start_Always_RegistersSensorWithConfiguredAddressAndLocationInZagreb() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        givenRegisteredSensor();
        when(httpClient.getNearestNeighbour(SENSOR_ID)).thenReturn(Optional.empty());

        // Act
        sensor.start();

        // Assert
        ArgumentCaptor<SensorDataDto> sensorData = ArgumentCaptor.forClass(SensorDataDto.class);
        verify(httpClient).createSensor(sensorData.capture());
        assertThat(sensorData.getValue().ip()).isEqualTo("localhost");
        assertThat(sensorData.getValue().port()).isEqualTo(8081);
        assertThat(sensorData.getValue().latitude()).isBetween(45.75, 45.85);
        assertThat(sensorData.getValue().longitude()).isBetween(15.87, 16.0);
        assertThat(sensor.isRunning()).isTrue();
    }

    @Test
    void Start_NoNearestNeighbour_SendsUncalibratedReadingWithoutContactingNeighbour() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        givenRegisteredSensor();
        when(httpClient.getNearestNeighbour(SENSOR_ID)).thenReturn(Optional.empty());

        // Act
        sensor.start();

        // Assert
        verify(httpClient, timeout(PROCESSING_TIMEOUT_MILLIS)).createReading(SENSOR_ID, FIRST_READING);
        verify(grpcClient, never()).connect(anyString(), anyInt());
        verify(grpcClient, never()).requestReading();
    }

    @Test
    void Start_NeighbourReadingAvailable_ConnectsToNeighbourAndSendsCalibratedReading() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        givenRegisteredSensor();
        when(httpClient.getNearestNeighbour(SENSOR_ID)).thenReturn(Optional.of(NEIGHBOUR));
        // neighbour's NO2=0 must be treated as missing
        when(grpcClient.requestReading())
                .thenReturn(Optional.of(new ReadingDataDto(30.0, 1010.0, 60.0, 80.0, 0.0, 10.0)));
        ReadingDataDto calibratedReading = new ReadingDataDto(25.0, 1005.0, 50.0, 80.0, 50.0, 10.0);

        // Act
        sensor.start();

        // Assert
        verify(grpcClient).connect("10.0.0.2", 8082);
        verify(httpClient, timeout(PROCESSING_TIMEOUT_MILLIS)).createReading(SENSOR_ID, calibratedReading);
    }

    @Test
    void Start_NeighbourReadingUnavailable_SendsUncalibratedReading() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        givenRegisteredSensor();
        when(httpClient.getNearestNeighbour(SENSOR_ID)).thenReturn(Optional.of(NEIGHBOUR));
        when(grpcClient.requestReading()).thenReturn(Optional.empty());

        // Act
        sensor.start();

        // Assert
        verify(httpClient, timeout(PROCESSING_TIMEOUT_MILLIS)).createReading(SENSOR_ID, FIRST_READING);
    }

    @Test
    void Stop_AfterStart_StopsRunningAndDisconnectsFromNeighbour() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        givenRegisteredSensor();
        when(httpClient.getNearestNeighbour(SENSOR_ID)).thenReturn(Optional.empty());
        sensor.start();
        verify(httpClient, timeout(PROCESSING_TIMEOUT_MILLIS)).createReading(anyLong(), any());

        // Act
        sensor.stop();

        // Assert
        assertThat(sensor.isRunning()).isFalse();
        verify(grpcClient).disconnect();
    }

    @Test
    void Stop_BeforeStart_DisconnectsWithoutError() {
        // Arrange
        sensor = createSensor("test-readings.csv");

        // Act
        Throwable throwable = catchThrowable(() -> sensor.stop());

        // Assert
        assertThat(throwable).isNull();
        assertThat(sensor.isRunning()).isFalse();
        verify(grpcClient).disconnect();
    }

    @Test
    void GetPhase_ComparedToGrpcServer_IsHigherSoSensorRegistersOnlyAfterItIsReachable() {
        // Arrange
        sensor = createSensor("test-readings.csv");
        GrpcServer grpcServer = new GrpcServer(null, null);

        // Act + Assert
        assertThat(sensor.getPhase()).isGreaterThan(grpcServer.getPhase());
    }

    private Sensor createSensor(String readingsFile) {
        SensorProperties sensorProperties = new SensorProperties(
                "http://localhost:8080", "localhost", 8081, readingsFile
        );
        Sensor createdSensor = new Sensor(sensorProperties, httpClient, grpcClient);
        ReflectionTestUtils.invokeMethod(createdSensor, "getReadings");
        return createdSensor;
    }

    private void givenRegisteredSensor() {
        when(httpClient.createSensor(any(SensorDataDto.class)))
                .thenAnswer(invocation -> {
                    SensorDataDto data = invocation.getArgument(0);
                    return new SensorDto(SENSOR_ID, data.latitude(), data.longitude(), data.ip(), data.port());
                });
    }

}
