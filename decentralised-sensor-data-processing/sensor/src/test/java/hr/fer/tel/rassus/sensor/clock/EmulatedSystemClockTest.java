package hr.fer.tel.rassus.sensor.clock;

import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class EmulatedSystemClockTest {

    private final EmulatedSystemClock clock = new EmulatedSystemClock();

    @Test
    void offset_is_updated_when_the_clock_is_behind_of_the_received_timestamp() {
        // Arrange
        long receivedTimestamp = clock.currentTimeMillis() + 100_000;

        // Act
        clock.updateSystemClockOffsetIfBehind(receivedTimestamp);

        // Assert
        assertTrue(clock.currentTimeMillis() > receivedTimestamp);
    }

    @Test
    void offset_is_not_updated_when_the_clock_is_ahead_of_the_received_timestamp() {
        // Arrange
        long timestampBeforeMethodCall = clock.currentTimeMillis();
        long receivedTimestamp = timestampBeforeMethodCall - 100_000;

        // Act
        clock.updateSystemClockOffsetIfBehind(receivedTimestamp);

        // Assert
        assertTrue(clock.currentTimeMillis() >= timestampBeforeMethodCall);
    }

}
