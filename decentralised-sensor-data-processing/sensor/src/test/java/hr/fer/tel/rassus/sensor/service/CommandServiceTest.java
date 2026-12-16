package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.dto.CommandMessage;
import hr.fer.tel.rassus.sensor.enumeration.CommandType;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class CommandServiceTest {

    private static final int ID = 1;
    private static final CommandMessage START = new CommandMessage(CommandType.START);
    private static final CommandMessage STOP = new CommandMessage(CommandType.STOP);

    @Mock
    private RegistrationService registrationService;

    @Mock
    private ReadingService readingService;

    @InjectMocks
    private CommandService commandService;

    @Test
    void start_in_ready_state_registers_then_starts_producing_readings_and_returns_running() {
        // Act
        SensorState newState = commandService.receiveCommandMessage(ID, SensorState.READY, START);

        // Assert
        assertThat(newState).isEqualTo(SensorState.RUNNING);
        InOrder inOrder = inOrder(registrationService, readingService);
        inOrder.verify(registrationService).sendRegisterMessage(ID);
        inOrder.verify(readingService).start(ID);
    }

    @ParameterizedTest
    @EnumSource(value = SensorState.class, names = {"RUNNING", "STOPPED"})
    void start_is_ignored_when_sensor_is_not_ready(SensorState state) {
        // Act
        SensorState newState = commandService.receiveCommandMessage(ID, state, START);

        // Assert
        assertThat(newState).isEqualTo(state);
        verifyNoInteractions(registrationService, readingService);
    }

    @ParameterizedTest
    @EnumSource(value = SensorState.class)
    void stop_returns_stopped_state_from_each_state(SensorState state) {
        // Act
        SensorState newState = commandService.receiveCommandMessage(ID, state, STOP);

        // Assert
        assertThat(newState).isEqualTo(SensorState.STOPPED);
    }

}
