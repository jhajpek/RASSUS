package hr.fer.tel.rassus.coordinator.service;

import hr.fer.tel.rassus.coordinator.enumeration.CommandType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static hr.fer.tel.rassus.coordinator.config.TopicConfig.COMMAND_TOPIC;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandService {

    private static final long SEND_TIMEOUT_SECONDS = 5;

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void send(CommandType commandType)
            throws ExecutionException, InterruptedException, TimeoutException {

        String message = "{\"type\":\"" + commandType + "\"}";

        SendResult<String, String> sendResult = kafkaTemplate
                .send(COMMAND_TOPIC, message)
                .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        log.info(
                "Message {} sent to {} topic (partition {}, offset {})",
                message,
                sendResult.getRecordMetadata().topic(),
                sendResult.getRecordMetadata().partition(),
                sendResult.getRecordMetadata().offset()
        );
    }

}
