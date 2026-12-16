package hr.fer.tel.rassus.client.grpc;

import hr.fer.tel.rassus.client.dto.ReadingDataDto;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class GrpcClient {

    private static final int NO_NEIGHBOUR_TIMEOUT = 2;
    private static final int SHUTDOWN_TIMEOUT = 3;

    private ManagedChannel channel;

    private ReadingExchangeServiceGrpc.ReadingExchangeServiceBlockingStub stub;

    public void connect(String ip, int port) {
        channel = ManagedChannelBuilder.forAddress(ip, port).usePlaintext().build();
        stub = ReadingExchangeServiceGrpc.newBlockingStub(channel);
        log.info("Connected to neighbour sensor at {}:{}", ip, port);
    }

    public Optional<ReadingDataDto> requestReading() {
        try {
            ReadingResponse response = stub.withDeadlineAfter(NO_NEIGHBOUR_TIMEOUT, TimeUnit.SECONDS).
                    getReading(ReadingRequest.getDefaultInstance());
            return Optional.of(new ReadingDataDto(
                    response.getTemperature(),
                    response.getPressure(),
                    response.getHumidity(),
                    response.hasCo() ? response.getCo() : null,
                    response.hasNo2() ? response.getNo2() : null,
                    response.hasSo2() ? response.getSo2() : null
            ));
        } catch (StatusRuntimeException e) {
            log.warn("gRPC call to neighbour sensor failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public void disconnect() {
        if (channel == null) {
            return;
        }

        try {
            if (!channel.shutdown().awaitTermination(SHUTDOWN_TIMEOUT, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
        } catch (InterruptedException e) {
            channel.shutdownNow();
            Thread.currentThread().interrupt();
        }

        log.info("Disconnected from neighbour sensor");
    }

}
