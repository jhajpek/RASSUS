package hr.fer.tel.rassus.client.grpc;

import hr.fer.tel.rassus.client.core.Sensor;
import hr.fer.tel.rassus.client.dto.ReadingDataDto;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ReadingExchangeServiceTest {

    @Mock
    private Sensor sensor;

    @Mock
    private StreamObserver<ReadingResponse> responseObserver;

    @InjectMocks
    private ReadingExchangeService readingExchangeService;

    @Test
    void GetReading_AllValuesPresent_RespondsWithCurrentReadingAndCompletes() {
        // Arrange
        when(sensor.getCurrentReading()).thenReturn(new ReadingDataDto(20.0, 1000.0, 40.0, 70.0, 50.0, 5.0));

        // Act
        readingExchangeService.getReading(ReadingRequest.getDefaultInstance(), responseObserver);

        // Assert
        ReadingResponse response = captureSingleResponse();
        assertThat(response.getTemperature()).isEqualTo(20.0);
        assertThat(response.getPressure()).isEqualTo(1000.0);
        assertThat(response.getHumidity()).isEqualTo(40.0);
        assertThat(response.getCo()).isEqualTo(70.0);
        assertThat(response.getNo2()).isEqualTo(50.0);
        assertThat(response.getSo2()).isEqualTo(5.0);
    }

    @Test
    void GetReading_GasValuesNull_LeavesOptionalGasFieldsUnset() {
        // Arrange
        when(sensor.getCurrentReading()).thenReturn(new ReadingDataDto(20.0, 1000.0, 40.0, null, null, null));

        // Act
        readingExchangeService.getReading(ReadingRequest.getDefaultInstance(), responseObserver);

        // Assert
        ReadingResponse response = captureSingleResponse();
        assertThat(response.hasCo()).isFalse();
        assertThat(response.hasNo2()).isFalse();
        assertThat(response.hasSo2()).isFalse();
    }

    private ReadingResponse captureSingleResponse() {
        ArgumentCaptor<ReadingResponse> response = ArgumentCaptor.forClass(ReadingResponse.class);
        InOrder inOrder = inOrder(responseObserver);
        inOrder.verify(responseObserver).onNext(response.capture());
        inOrder.verify(responseObserver).onCompleted();
        inOrder.verifyNoMoreInteractions();
        return response.getValue();
    }

}
