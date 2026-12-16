package hr.fer.tel.rassus.client.grpc;

import hr.fer.tel.rassus.client.core.Sensor;
import hr.fer.tel.rassus.client.dto.ReadingDataDto;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReadingExchangeService extends ReadingExchangeServiceGrpc.ReadingExchangeServiceImplBase {

    private final Sensor sensor;

    @Override
    public void getReading(ReadingRequest request, StreamObserver<ReadingResponse> responseObserver) {
        ReadingDataDto reading = sensor.getCurrentReading();
        log.info("Sending a reading to a neighbour sensor: {}", reading);

        ReadingResponse.Builder response = ReadingResponse.newBuilder().
                setTemperature(reading.temperature()).
                setPressure(reading.pressure()).
                setHumidity(reading.humidity());

        if (reading.co() != null) {
            response.setCo(reading.co());
        }

        if (reading.no2() != null) {
            response.setNo2(reading.no2());
        }

        if (reading.so2() != null) {
            response.setSo2(reading.so2());
        }

        responseObserver.onNext(response.build());
        responseObserver.onCompleted();
    }

}
