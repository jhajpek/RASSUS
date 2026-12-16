package hr.fer.tel.rassus.sensor.clock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class VectorClockTest {

    private VectorClock clock;

    @BeforeEach
    void setUp() {
        // Arrange
        clock = new VectorClock();
    }

    @Test
    void comparator_orders_by_greater_sum_of_the_counters() {
        // Arrange
        Map<Integer, Integer> map1 = Map.of(1, 1);
        Map<Integer, Integer> map2 = Map.of(1, 1, 2, 2);
        Map<Integer, Integer> map3 = Map.of(1, 3, 2, 2, 3, 1);
        List<Map<Integer, Integer>> counterVector = List.of(map3, map1, map2);
        List<Map<Integer, Integer>> expectedCounterVector = List.of(map1, map2, map3);

        // Act
        List<Map<Integer, Integer>> orderedCounterVectors = counterVector
                .stream()
                .sorted(VectorClock.COUNTER_VECTOR_COMPARATOR)
                .toList();

        // Assert
        assertThat(orderedCounterVectors).containsExactlyElementsOf(expectedCounterVector);
    }

    @Test
    void initializeCounterForIdIfNotExists_creates_an_entry_with_zero_value() {
        // Arrange
        int id1 = 1;
        int id2 = 2;
        Map<Integer, Integer> expectedCounterVector = Map.of(id1, 0, id2, 0);

        // Act
        clock.initializeCounterForIdIfNotExists(id1);
        clock.initializeCounterForIdIfNotExists(id2);

        // Assert
        assertThat(clock.getCounterVector()).isEqualTo(expectedCounterVector);
    }

    @Test
    void incrementCounterForId_increments_value_by_one_for_the_given_key() {
        // Arrange
        int id = 1;
        int expectedValue = 2;

        // Act
        clock.incrementCounterForId(id);
        clock.incrementCounterForId(id);

        // Assert
        assertThat(clock.getCounterVector()).isEqualTo(Map.of(id, expectedValue));
    }

    @Test
    void updateCounterVector_takes_maximum_value_for_entries_with_the_same_key() {
        // Arrange
        int id1 = 1;
        int id2 = 2;
        Map<Integer, Integer> otherCounterVector = Map.of(1, 1, 3, 4);
        Map<Integer, Integer> expectedCounterVector = Map.of(1, 3, 2, 0, 3, 4);

        // Act
        clock.incrementCounterForId(id1);
        clock.incrementCounterForId(id1);
        clock.initializeCounterForIdIfNotExists(id2);
        clock.updateCounterVector(id1, otherCounterVector);

        // Assert
        assertThat(clock.getCounterVector()).isEqualTo(expectedCounterVector);
    }

}
