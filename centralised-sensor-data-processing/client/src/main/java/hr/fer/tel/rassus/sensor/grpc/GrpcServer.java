package hr.fer.tel.rassus.sensor.grpc;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.exception.IllegalSensorStateException;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class GrpcServer implements SmartLifecycle {

    private static final Duration SHUTDOWN_TIMEOUT = Duration.ofSeconds(3);

    private final SensorProperties sensorProperties;

    private final ReadingExchangeService readingExchangeService;

    private Server server;

    @Override
    public void start() {
        String serverUrl = sensorProperties.ip() + ":" + sensorProperties.port();
        try {
            server = ServerBuilder.forPort(sensorProperties.port()).
                    addService(readingExchangeService).
                    build().
                    start();
        } catch (IOException e) {
            throw new IllegalSensorStateException("gRPC server failed to start on " + serverUrl, e);
        }
        log.info("gRPC server started on {}", serverUrl);
    }

    @Override
    public void stop() {
        if (server == null) {
            return;
        }

        try {
            if (!server.shutdown().awaitTermination(SHUTDOWN_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                server.shutdownNow();
            }
        } catch (InterruptedException e) {
            server.shutdownNow();
            Thread.currentThread().interrupt();
        }

        log.info("gRPC server stopped working");
    }

    @Override
    public boolean isRunning() {
        return server != null && !server.isShutdown();
    }

    @Override
    public int getPhase() {
        return 0;
    }

}
