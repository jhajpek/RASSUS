package hr.fer.tel.rassus.sensor.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class SensorRunnerTest {

    private final InputStream originalSystemIn = System.in;

    @Mock
    private SensorNode sensorNode;

    @InjectMocks
    private SensorRunner sensorRunner;

    @AfterEach
    void resetSystemIn() {
        System.setIn(originalSystemIn);
    }

    @Test
    void runs_sensor_node_with_entered_id() {
        // Arrange
        setInput("3\n");

        // Act
        sensorRunner.run();

        // Assert
        verify(sensorNode).run(3);
        verifyNoMoreInteractions(sensorNode);
    }

    @ParameterizedTest
    @MethodSource("getRepeatableInputs")
    void skips_invalid_inputs_until_positive_integer_is_entered(String input) {
        // Arrange
        setInput(input);

        // Act
        sensorRunner.run();

        // Assert
        verify(sensorNode).run(5);
        verifyNoMoreInteractions(sensorNode);
    }

    @ParameterizedTest
    @MethodSource("getInvalidInputs")
    void throws_IllegalStateException_if_input_ends_before_valid_id(String input) {
        // Arrange
        setInput(input);

        // Act + Assert
        assertThatThrownBy(() -> sensorRunner.run()).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(sensorNode);
    }

    private static void setInput(String input) {
        System.setIn(new ByteArrayInputStream(input.getBytes()));
    }

    private static Stream<String> getRepeatableInputs() {
        return Stream.of(
                "0\n5\n", "-2\n5\n", "abc\n5\n",
                "3.5\n5\n", "2147483648\n5\n", "abc -1 0 5\n"
        );
    }

    private static Stream<String> getInvalidInputs() {
        return Stream.of("", "abc\n", "0 -1\n");
    }

}
