package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.clock.VectorClock;
import hr.fer.tel.rassus.sensor.dto.RegisterMessage;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.REGISTER_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class RegistrationServiceTest {

    private static final int ID = 1;

    @Spy
    private VectorClock vectorClock;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private RegistrationService registrationService;

    @Test
    void sendRegisterMessage_initializes_own_counter_and_sends_registration_to_Register_topic() {
        // Act
        registrationService.sendRegisterMessage(ID);

        // Assert
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(ID, 0));
        verify(kafkaMessageService).send(REGISTER_TOPIC, new RegisterMessage(ID));
    }

    @Test
    void receiveRegisterMessage_initializes_counter_of_the_registered_sensor() {
        // Act
        registrationService.receiveRegisterMessage(ID, new RegisterMessage(2));

        // Assert
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(2, 0));
    }

    @Test
    void receiveRegisterMessage_ignores_own_registration() {
        // Act
        registrationService.receiveRegisterMessage(ID, new RegisterMessage(ID));

        // Assert
        assertThat(vectorClock.getCounterVector()).isEmpty();
    }

    @Test
    void receiveRegisterMessage_does_not_reset_existing_counter() {
        // Arrange
        vectorClock.updateCounterVector(ID, Map.of(2, 5));

        // Act
        registrationService.receiveRegisterMessage(ID, new RegisterMessage(2));

        // Assert
        assertThat(vectorClock.getCounterVector()).isEqualTo(Map.of(ID, 1, 2, 5));
    }

}
