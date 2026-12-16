package hr.fer.tel.rassus.coordinator.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class TopicConfig {

    public static final String COMMAND_TOPIC = "Command";
    public static final String REGISTER_TOPIC = "Register";
    public static final String READINGS_TOPIC = "Readings";

    @Bean
    public NewTopic commandTopic() {
        return TopicBuilder
                .name(COMMAND_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic registerTopic() {
        return TopicBuilder
                .name(REGISTER_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic readingsTopic() {
        return TopicBuilder
                .name(READINGS_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }

}
