package hr.fer.tel.rassus.coordinator.service;

import hr.fer.tel.rassus.coordinator.enumeration.CommandType;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.List;

import static hr.fer.tel.rassus.coordinator.config.TopicConfig.COMMAND_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class CommandServiceTest {

    private static final int CONSUMER_TIMEOUT_SECONDS = 5;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    @Autowired
    private CommandService commandService;

    @Test
    void start_and_stop_messages_are_sent_to_command_topic() throws Exception {
        // Arrange
        commandService.send(CommandType.START);
        commandService.send(CommandType.STOP);

        Consumer<String, String> consumer = consumerFactory.createConsumer();

        // Act
        consumer.subscribe(List.of(COMMAND_TOPIC));

        Iterable<ConsumerRecord<String, String>> messages = KafkaTestUtils
                .getRecords(consumer, Duration.ofSeconds(CONSUMER_TIMEOUT_SECONDS), 2)
                .records(COMMAND_TOPIC);

        // Assert
        assertThat(messages)
                .extracting(ConsumerRecord::value)
                .containsExactly("{\"type\":\"Start\"}", "{\"type\":\"Stop\"}");
    }

}
