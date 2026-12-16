package hr.fer.tel.rassus.coordinator.core;

import hr.fer.tel.rassus.coordinator.enumeration.CommandType;
import hr.fer.tel.rassus.coordinator.service.CommandService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
class CoordinatorRunnerTest {

    private final InputStream originalSystemIn = System.in;

    @Mock
    private CommandService commandService;

    @InjectMocks
    private CoordinatorRunner coordinatorRunner;

    @AfterEach
    void resetSystemIn() {
        System.setIn(originalSystemIn);
    }

    @Test
    void throws_NoSuchElementException_if_input_ends_after_start() throws Exception {
        // Arrange
        System.setIn(new ByteArrayInputStream("\n".getBytes()));

        // Act + Assert
        assertThatThrownBy(() -> coordinatorRunner.run())
                .isInstanceOf(NoSuchElementException.class);

        verify(commandService).send(CommandType.START);
        verifyNoMoreInteractions(commandService);
    }

    @Test
    void sends_start_then_stop_after_two_enters() throws Exception {
        // Arrange
        System.setIn(new ByteArrayInputStream("\n\n".getBytes()));

        // Act
        coordinatorRunner.run();

        // Assert
        InOrder inOrder = inOrder(commandService);
        inOrder.verify(commandService).send(CommandType.START);
        inOrder.verify(commandService).send(CommandType.STOP);
        verifyNoMoreInteractions(commandService);
    }

    @Test
    void ignores_extra_enter_after_stop() throws Exception {
        // Arrange
        System.setIn(new ByteArrayInputStream("\n\n\n".getBytes()));

        // Act
        coordinatorRunner.run();

        // Assert
        InOrder inOrder = inOrder(commandService);
        inOrder.verify(commandService).send(CommandType.START);
        inOrder.verify(commandService).send(CommandType.STOP);
        verifyNoMoreInteractions(commandService);
    }

}
