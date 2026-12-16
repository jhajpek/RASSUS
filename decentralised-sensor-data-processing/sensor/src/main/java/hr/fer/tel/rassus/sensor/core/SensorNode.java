package hr.fer.tel.rassus.sensor.core;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.dto.CommandMessage;
import hr.fer.tel.rassus.sensor.dto.ReadingMessage;
import hr.fer.tel.rassus.sensor.dto.RegisterMessage;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import hr.fer.tel.rassus.sensor.service.CommandService;
import hr.fer.tel.rassus.sensor.service.ReadingService;
import hr.fer.tel.rassus.sensor.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.COMMAND_TOPIC;
import static hr.fer.tel.rassus.sensor.config.TopicConfig.READINGS_TOPIC;
import static hr.fer.tel.rassus.sensor.config.TopicConfig.REGISTER_TOPIC;

@Component
@RequiredArgsConstructor
@Slf4j
public class SensorNode {

    private static final Set<String> TOPICS = Set.of(COMMAND_TOPIC, REGISTER_TOPIC, READINGS_TOPIC);

    private final SensorProperties sensorProperties;

    private final ConsumerFactory<String, String> consumerFactory;
    private final JsonMapper jsonMapper;

    private final CommandService commandService;
    private final RegistrationService registrationService;
    private final ReadingService readingService;

    private int id;
    private SensorState state = SensorState.READY;

    public void run(int id) {
        this.id = id;

        String groupId = "sensor" + id + "-" + UUID.randomUUID();
        Consumer<String, String> consumer = consumerFactory.createConsumer(groupId, null);
        consumer.subscribe(TOPICS);

        log.info("Sensor with id={} is waiting for partitions of subscribed topics...", id);
        while (!isConsumerReadyToReceiveMessages(consumer)) {
            pollMessages(consumer);
        }

        log.info("Sensor with id={} is waiting for Start message from Command topic...", id);
        long lastReadingTime = 0;
        long lastSortingTime = 0;
        while (state != SensorState.STOPPED) {
            pollMessages(consumer);

            if (state != SensorState.RUNNING) {
                continue;
            }

            long now = System.currentTimeMillis();

            if (lastSortingTime == 0) {
                lastSortingTime = now;
            }

            if (now - lastReadingTime >= sensorProperties.readingInterval().toMillis()) {
                readingService.sendReadingMessage(id);
                lastReadingTime = now;
            }

            if (now - lastSortingTime >= sensorProperties.sortInterval().toMillis()) {
                readingService.sortAndLogReadings(id);
                lastSortingTime = now;
            }
        }

        log.info("Sensor with id={} has stopped generating readings.", id);
        readingService.sortAndLogReadings(id);
        consumer.close();
    }

    private boolean isConsumerReadyToReceiveMessages(Consumer<String, String> consumer) {
        Set<String> assignedTopics = consumer
                .assignment()
                .stream()
                .map(TopicPartition::topic)
                .collect(Collectors.toSet());

        return assignedTopics.containsAll(TOPICS);
    }

    private void pollMessages(Consumer<String, String> consumer) {
        for (ConsumerRecord<String, String> record : consumer.poll(sensorProperties.pollTimeout())) {
            try {
                handleConsumerRecord(record);
            } catch (JacksonException e) {
                log.warn(
                        "Sensor with id={} has received invalid message on {} topic: {}.",
                        id, record.topic(), record.value()
                );
            }
        }
    }

    private void handleConsumerRecord(ConsumerRecord<String, String> record) {
        switch (record.topic()) {
            case COMMAND_TOPIC -> state = commandService
                    .receiveCommandMessage(id, state, jsonMapper.readValue(record.value(), CommandMessage.class));
            case REGISTER_TOPIC -> registrationService
                    .receiveRegisterMessage(id, jsonMapper.readValue(record.value(), RegisterMessage.class));
            case READINGS_TOPIC -> readingService
                    .receiveReadingMessage(id, state, jsonMapper.readValue(record.value(), ReadingMessage.class));
            default -> log.warn(
                    "Sensor with id={} has received unexpected message from {} topic: {}",
                    id, record.topic(), record.value()
            );
        }
    }

}
