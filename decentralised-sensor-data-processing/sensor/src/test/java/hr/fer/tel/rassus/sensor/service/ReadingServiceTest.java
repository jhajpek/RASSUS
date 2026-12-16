package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.clock.EmulatedSystemClock;
import hr.fer.tel.rassus.sensor.clock.VectorClock;
import hr.fer.tel.rassus.sensor.dto.ReadingMessage;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import hr.fer.tel.rassus.sensor.reading.ReadingGenerator;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.stream.Stream;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.READINGS_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class ReadingServiceTest {

    private static final int ID = 1;

    @Mock
    private EmulatedSystemClock scalarClock;

    @Spy
    private VectorClock vectorClock;

    @Mock
    private ReadingGenerator<Double> readingGenerator;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private ReadingService readingService;

    @Test
    void sendReadingMessage_increments_own_counter_and_sends_reading_to_Readings_topic() {
        // Arrange
        when(readingGenerator.getReading()).thenReturn(1.0);
        when(scalarClock.currentTimeMillis()).thenReturn(5L);

        // Act
        readingService.sendReadingMessage(ID);

        // Assert
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(ID, 1));
        verify(kafkaMessageService).send(READINGS_TOPIC, new ReadingMessage(ID, 1.0, 5L, Map.of(ID, 1)));
    }

    @Test
    void receiveReadingMessage_updates_both_clocks_when_sensor_is_running() {
        // Arrange
        ReadingMessage message = new ReadingMessage(2, 8.0, 9L, Map.of(2, 3));

        // Act
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, message);

        // Assert
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(ID, 1, 2, 3));
        verify(scalarClock).updateSystemClockOffsetIfBehind(9L);
    }

    @Test
    void receiveReadingMessage_ignores_own_reading() {
        // Act
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, new ReadingMessage(ID, 1.0, 5L, Map.of(ID, 1)));

        // Assert
        assertThat(vectorClock.getCounterVector()).isEmpty();
        verifyNoInteractions(scalarClock);
    }

    @ParameterizedTest
    @MethodSource("getInvalidReadingMessages")
    void receiveReadingMessage_ignores_invalid_reading(ReadingMessage message) {
        // Act
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, message);

        // Assert
        assertThat(vectorClock.getCounterVector()).isEmpty();
        verifyNoInteractions(scalarClock);
    }

    @Test
    void reading_received_before_start_is_processed_on_start() {
        // Arrange
        ReadingMessage message = new ReadingMessage(2, 4.0, 5L, Map.of(2, 3));

        // Act + Assert
        readingService.receiveReadingMessage(ID, SensorState.READY, message);
        assertThat(vectorClock.getCounterVector()).isEmpty();
        verifyNoInteractions(scalarClock);

        readingService.start(ID);
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(ID, 1, 2, 3));
        verify(scalarClock).updateSystemClockOffsetIfBehind(5L);
        verify(readingGenerator).startGeneration();
    }

    @Test
    void readings_are_sorted_by_scalar_and_by_vector_timestamp() {
        // Arrange
        ReadingMessage message1 = new ReadingMessage(2, 1.0, 3L, Map.of(2, 2));
        ReadingMessage message2 = new ReadingMessage(3, 2.0, 1L, Map.of(3, 3));
        ReadingMessage message3 = new ReadingMessage(4, 3.0, 2L, Map.of(4, 1));
        Stream.of(message1, message2, message3)
                .forEach(reading -> readingService.receiveReadingMessage(ID, SensorState.RUNNING, reading));

        // Act + Assert
        assertThat(readingService.getReadingsSortedByScalarTimestamp()).containsExactly(message2, message3, message1);
        assertThat(readingService.getReadingsSortedByVectorTimestamp()).containsExactly(message3, message1, message2);
    }

    @Test
    void readings_with_equal_timestamps_are_ordered_by_sensor_id() {
        // Arrange
        ReadingMessage message1 = new ReadingMessage(3, 1.0, 1L, Map.of(3, 1));
        ReadingMessage message2 = new ReadingMessage(2, 2.0, 1L, Map.of(2, 1));
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, message1);
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, message2);

        // Act + Assert
        assertThat(readingService.getReadingsSortedByScalarTimestamp()).containsExactly(message2, message1);
        assertThat(readingService.getReadingsSortedByVectorTimestamp()).containsExactly(message2, message1);
    }

    @Test
    void sorted_readings_include_own_readings() {
        // Arrange
        when(readingGenerator.getReading()).thenReturn(7.0);
        when(scalarClock.currentTimeMillis()).thenReturn(1L);
        readingService.sendReadingMessage(ID);

        // Act + Assert
        ReadingMessage message = new ReadingMessage(ID, 7.0, 1L, Map.of(ID, 1));
        assertThat(readingService.getReadingsSortedByScalarTimestamp()).containsExactly(message);
        assertThat(readingService.getReadingsSortedByVectorTimestamp()).containsExactly(message);
    }

    @Test
    void sortAndLogReadings_clears_readings_after_logging() {
        // Arrange
        readingService.receiveReadingMessage(ID, SensorState.RUNNING, new ReadingMessage(2, null, 1L, Map.of(2, 1)));

        // Act
        readingService.sortAndLogReadings(ID);

        // Assert
        assertThat(readingService.getReadingsSortedByScalarTimestamp()).isEmpty();
        assertThat(readingService.getReadingsSortedByVectorTimestamp()).isEmpty();
    }

    private static Stream<ReadingMessage> getInvalidReadingMessages() {
        return Stream.of(
                new ReadingMessage(0, 1.0, 4L, Map.of(2, 1)),
                new ReadingMessage(1, 2.0, 5L, null)
        );
    }

}
