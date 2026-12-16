package hr.fer.tel.rassus.sensor.reading.impl;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class NO2ReadingGeneratorTest {

    @Test
    void reading_after_zero_seconds_is_equal_to_first_data_row_no2_value() throws IOException {
        // Assert
        assertEquals(676.0, readingAt(0));
    }

    @Test
    void reading_after_hundred_seconds_is_equal_to_current_reading() throws IOException {
        // Assert
        assertEquals(readingAt(0), readingAt(100));
        assertEquals(readingAt(0), readingAt(200));
        assertEquals(readingAt(0), readingAt(300));
    }

    @Test
    void reading_of_empty_no2_value_is_null() throws IOException {
        // Assert
        assertNull(readingAt(7));
    }

    private static Double readingAt(long activeSeconds) throws IOException {
        // Arrange & Act
        return new NO2ReadingGenerator(new SensorProperties("readings.csv", null, null, null)) {
            @Override
            protected long getNumberOfActiveSeconds() {
                return activeSeconds;
            }
        }.getReading();
    }

}
