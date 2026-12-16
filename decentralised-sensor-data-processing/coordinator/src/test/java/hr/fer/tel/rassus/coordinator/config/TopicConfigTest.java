package hr.fer.tel.rassus.coordinator.config;

import org.apache.kafka.clients.admin.TopicDescription;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static hr.fer.tel.rassus.coordinator.config.TopicConfig.COMMAND_TOPIC;
import static hr.fer.tel.rassus.coordinator.config.TopicConfig.READINGS_TOPIC;
import static hr.fer.tel.rassus.coordinator.config.TopicConfig.REGISTER_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class TopicConfigTest {

    @Autowired
    private KafkaAdmin kafkaAdmin;

    @Test
    void topics_are_created_on_startup() {
        // Act
        Map<String, TopicDescription> topics = kafkaAdmin
                .describeTopics(COMMAND_TOPIC, REGISTER_TOPIC, READINGS_TOPIC);

        // Assert
        assertThat(topics).containsOnlyKeys(COMMAND_TOPIC, REGISTER_TOPIC, READINGS_TOPIC);
    }

}
