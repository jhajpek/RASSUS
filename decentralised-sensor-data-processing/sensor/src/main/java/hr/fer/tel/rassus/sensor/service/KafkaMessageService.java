package hr.fer.tel.rassus.sensor.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaMessageService {

    private final JsonMapper jsonMapper;

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void send(String topic, Object value) {
        String message = jsonMapper.writeValueAsString(value);

        kafkaTemplate
                .send(topic, message)
                .whenComplete((_, throwable) -> {
                    if (throwable != null) {
                        log.error("Failed to send message to {} topic: {}.", topic, message, throwable);
                        return;
                    }
                    log.info("Sent message to {} topic: {}.", topic, message);
                });
    }

}
