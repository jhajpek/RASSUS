package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.dto.ReadingMessage;
import hr.fer.tel.rassus.sensor.dto.RegisterMessage;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class KafkaMessageServiceTest {

    @Spy
    private JsonMapper jsonMapper;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private KafkaMessageService kafkaMessageService;

    @Test
    void send_serializes_register_message_to_json() {
        // Arrange
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(new CompletableFuture<>());

        // Act
        kafkaMessageService.send("Register", new RegisterMessage(1));

        // Assert
        verify(kafkaTemplate).send("Register", "{\"id\":1}");
    }

    @Test
    void send_serializes_reading_message_to_json() {
        // Arrange
        when(kafkaTemplate.send(anyString(), anyString())).thenReturn(new CompletableFuture<>());
        ReadingMessage readingMessage = new ReadingMessage(1, null, 7L, new TreeMap<>(Map.of(1, 1)));

        // Act
        kafkaMessageService.send("Readings", readingMessage);

        // Assert
        verify(kafkaTemplate).send(
                "Readings",
                "{\"id\":1,\"reading\":null,\"scalarTimestamp\":7,\"vectorTimestamp\":{\"1\":1}}"
        );
    }

    @Test
    void send_does_not_throw_when_sending_fails() {
        // Arrange
        when(kafkaTemplate.send(anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Unexpected error")));

        // Act + Assert
        assertThatNoException().isThrownBy(() -> kafkaMessageService.send("Register", new RegisterMessage(1)));
    }

}
