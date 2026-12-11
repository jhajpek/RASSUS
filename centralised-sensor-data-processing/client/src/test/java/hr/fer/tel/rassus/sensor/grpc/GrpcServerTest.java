package hr.fer.tel.rassus.sensor.grpc;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.core.Sensor;
import hr.fer.tel.rassus.sensor.exception.IllegalSensorStateException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@ExtendWith(MockitoExtension.class)
public class GrpcServerTest {

    @Mock
    private Sensor sensor;

    private GrpcServer grpcServer;

    private GrpcServer otherGrpcServer;

    @AfterEach
    void stopGrpcServers() {
        if (grpcServer != null) {
            grpcServer.stop();
        }
        if (otherGrpcServer != null) {
            otherGrpcServer.stop();
        }
    }

    @Test
    void Start_FreePort_IsRunning() throws IOException {
        // Arrange
        grpcServer = createGrpcServer(findFreePort());

        // Act
        grpcServer.start();

        // Assert
        assertThat(grpcServer.isRunning()).isTrue();
    }

    @Test
    void Start_PortAlreadyInUse_ThrowsIllegalSensorStateException() throws IOException {
        // Arrange
        int port = findFreePort();
        otherGrpcServer = createGrpcServer(port);
        otherGrpcServer.start();
        grpcServer = createGrpcServer(port);

        // Act
        Throwable throwable = catchThrowable(() -> grpcServer.start());

        // Assert
        assertThat(throwable).isInstanceOf(IllegalSensorStateException.class);
        assertThat(grpcServer.isRunning()).isFalse();
    }

    @Test
    void Stop_AfterStart_IsNotRunning() throws IOException {
        // Arrange
        grpcServer = createGrpcServer(findFreePort());
        grpcServer.start();

        // Act
        grpcServer.stop();

        // Assert
        assertThat(grpcServer.isRunning()).isFalse();
    }

    @Test
    void Stop_BeforeStart_DoesNothing() throws IOException {
        // Arrange
        grpcServer = createGrpcServer(findFreePort());

        // Act
        Throwable throwable = catchThrowable(() -> grpcServer.stop());

        // Assert
        assertThat(throwable).isNull();
        assertThat(grpcServer.isRunning()).isFalse();
    }

    private GrpcServer createGrpcServer(int port) {
        SensorProperties sensorProperties = new SensorProperties(
                "http://localhost:8080", "localhost", port, "test-readings.csv"
        );
        return new GrpcServer(sensorProperties, new ReadingExchangeService(sensor));
    }

    private static int findFreePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

}
