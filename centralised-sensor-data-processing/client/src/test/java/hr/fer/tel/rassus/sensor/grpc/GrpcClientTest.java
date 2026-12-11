package hr.fer.tel.rassus.sensor.grpc;

import hr.fer.tel.rassus.sensor.core.Sensor;
import hr.fer.tel.rassus.sensor.dto.ReadingDataDto;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class GrpcClientTest {

    @Mock
    private Sensor neighbourSensor;

    private final GrpcClient grpcClient = new GrpcClient();

    private Server neighbourServer;

    @AfterEach
    void disconnectClientAndShutdownServer() {
        grpcClient.disconnect();
        if (neighbourServer != null) {
            neighbourServer.shutdownNow();
        }
    }

    @Test
    void RequestReading_NeighbourAvailable_ReturnsNeighbourReading() throws IOException {
        // Arrange
        ReadingDataDto neighbourReading = new ReadingDataDto(20.0, 1000.0, 40.0, 70.0, 50.0, 5.0);
        when(neighbourSensor.getCurrentReading()).thenReturn(neighbourReading);
        startNeighbourServer();
        grpcClient.connect("localhost", neighbourServer.getPort());

        // Act
        Optional<ReadingDataDto> reading = grpcClient.requestReading();

        // Assert
        assertThat(reading).contains(neighbourReading);
    }

    @Test
    void RequestReading_NeighbourHasNoGasValues_ReturnsNullGasValuesInsteadOfZero() throws IOException {
        // Arrange
        ReadingDataDto neighbourReading = new ReadingDataDto(20.0, 1000.0, 40.0, null, null, null);
        when(neighbourSensor.getCurrentReading()).thenReturn(neighbourReading);
        startNeighbourServer();
        grpcClient.connect("localhost", neighbourServer.getPort());

        // Act
        Optional<ReadingDataDto> reading = grpcClient.requestReading();

        // Assert
        assertThat(reading).contains(neighbourReading);
    }

    @Test
    void RequestReading_NeighbourUnavailable_ReturnsEmpty() throws IOException {
        // Arrange
        startNeighbourServer();
        int port = neighbourServer.getPort();
        neighbourServer.shutdownNow();
        grpcClient.connect("localhost", port);

        // Act
        Optional<ReadingDataDto> reading = grpcClient.requestReading();

        // Assert
        assertThat(reading).isEmpty();
    }

    @Test
    void Disconnect_NotConnected_DoesNothing() {
        // Act
        Throwable throwable = catchThrowable(grpcClient::disconnect);

        // Assert
        assertThat(throwable).isNull();
    }

    private void startNeighbourServer() throws IOException {
        neighbourServer = ServerBuilder.forPort(0)
                .addService(new ReadingExchangeService(neighbourSensor))
                .build()
                .start();
    }

}
