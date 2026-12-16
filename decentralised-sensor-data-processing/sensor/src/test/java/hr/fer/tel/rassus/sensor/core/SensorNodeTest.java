package hr.fer.tel.rassus.sensor.core;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.dto.CommandMessage;
import hr.fer.tel.rassus.sensor.dto.ReadingMessage;
import hr.fer.tel.rassus.sensor.dto.RegisterMessage;
import hr.fer.tel.rassus.sensor.enumeration.CommandType;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import hr.fer.tel.rassus.sensor.service.CommandService;
import hr.fer.tel.rassus.sensor.service.ReadingService;
import hr.fer.tel.rassus.sensor.service.RegistrationService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayNameGeneration;
import org.junit.jupiter.api.DisplayNameGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.OngoingStubbing;
import org.springframework.kafka.core.ConsumerFactory;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.COMMAND_TOPIC;
import static hr.fer.tel.rassus.sensor.config.TopicConfig.READINGS_TOPIC;
import static hr.fer.tel.rassus.sensor.config.TopicConfig.REGISTER_TOPIC;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@ExtendWith(MockitoExtension.class)
@DisplayNameGeneration(DisplayNameGenerator.ReplaceUnderscores.class)
public class SensorNodeTest {

    private static final int ID = 1;
    private static final Duration ONE_HOUR = Duration.ofHours(1);
    private static final Set<String> TOPICS = Set.of(COMMAND_TOPIC, REGISTER_TOPIC, READINGS_TOPIC);
    private static final Set<TopicPartition> ALL_PARTITIONS = Set.of(
            new TopicPartition(COMMAND_TOPIC, 0),
            new TopicPartition(REGISTER_TOPIC, 0),
            new TopicPartition(READINGS_TOPIC, 0)
    );
    private static final String READING_JSON =
            "{\"id\":2,\"reading\":12.5,\"scalarTimestamp\":1000,\"vectorTimestamp\":{\"2\":1}}";
    private static final ReadingMessage READING = new ReadingMessage(2, 12.5, 1000L, Map.of(2, 1));

    @Spy
    private JsonMapper jsonMapper;

    @Mock
    private ConsumerFactory<String, String> consumerFactory;

    @Mock
    private Consumer<String, String> consumer;

    @Mock
    private CommandService commandService;

    @Mock
    private RegistrationService registrationService;

    @Mock
    private ReadingService readingService;

    @BeforeEach
    void setUp() {
        // Arrange
        when(consumerFactory.createConsumer(anyString(), isNull())).thenReturn(consumer);
        when(commandService.receiveCommandMessage(anyInt(), any(), any())).thenAnswer(invocation ->
                invocation.getArgument(2, CommandMessage.class).type() == CommandType.START
                        ? SensorState.RUNNING
                        : SensorState.STOPPED
        );
    }

    @Test
    void stop_message_ends_run_then_readings_are_sorted_and_consumer_is_closed() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(consumer, times(2)).poll(any(Duration.class));
        verify(readingService).sortAndLogReadings(ID);
        InOrder inOrder = inOrder(readingService, consumer);
        inOrder.verify(readingService).sortAndLogReadings(ID);
        inOrder.verify(consumer).close();
    }

    @Test
    void does_not_send_readings_before_start_message() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(register()), batch(), batch(stop()));

        // Act
        sensorNode(Duration.ZERO).run(ID);

        // Assert
        verify(readingService, never()).sendReadingMessage(anyInt());
        verify(readingService).sortAndLogReadings(ID);
        verify(consumer).close();
    }

    @Test
    void sends_first_reading_right_after_start_and_no_more_until_reading_interval_elapses() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start()), batch(), batch(), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(readingService, times(1)).sendReadingMessage(ID);
    }

    @Test
    void sends_reading_in_every_running_iteration_when_reading_interval_has_elapsed() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start()), batch(), batch(), batch(stop()));

        // Act
        sensorNode(Duration.ZERO).run(ID);

        // Assert
        verify(readingService, times(3)).sendReadingMessage(ID);
    }

    @Test
    void routes_command_messages_to_command_service_and_adopts_returned_state() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        InOrder inOrder = inOrder(commandService);
        inOrder.verify(commandService)
                .receiveCommandMessage(ID, SensorState.READY, new CommandMessage(CommandType.START));
        inOrder.verify(commandService)
                .receiveCommandMessage(ID, SensorState.RUNNING, new CommandMessage(CommandType.STOP));
    }

    @Test
    void routes_register_messages_to_registration_service() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(register()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(registrationService).receiveRegisterMessage(ID, new RegisterMessage(2));
    }

    @Test
    void routes_reading_messages_to_reading_service() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start()), batch(reading()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(readingService).receiveReadingMessage(ID, SensorState.RUNNING, READING);
    }

    @Test
    void reading_received_before_start_is_passed_with_READY_state() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(reading()), batch(start()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(readingService).receiveReadingMessage(ID, SensorState.READY, READING);
    }

    @Test
    void state_changed_by_command_applies_to_following_message_in_same_batch() {
        // Arrange
        givenAssignedPartitionsAndPolls(batch(start(), reading()), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(readingService).receiveReadingMessage(ID, SensorState.RUNNING, READING);
    }

    @Test
    void invalid_json_is_skipped_and_rest_of_batch_is_processed() {
        // Arrange
        givenAssignedPartitionsAndPolls(
                batch(record(READINGS_TOPIC, "not json"), register()),
                batch(stop())
        );

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        verify(readingService, never()).receiveReadingMessage(anyInt(), any(), any());
        verify(registrationService).receiveRegisterMessage(ID, new RegisterMessage(2));
        verify(consumer).close();
    }

    @Test
    void polls_until_partitions_of_all_topics_are_assigned() {
        // Arrange
        when(consumer.assignment())
                .thenReturn(Set.of())
                .thenReturn(Set.of(new TopicPartition(COMMAND_TOPIC, 0)))
                .thenReturn(ALL_PARTITIONS);
        givenPolls(batch(), batch(), batch(stop()));

        // Act
        sensorNode(ONE_HOUR).run(ID);

        // Assert
        InOrder inOrder = inOrder(consumer);
        inOrder.verify(consumer).subscribe(TOPICS);
        inOrder.verify(consumer, times(3)).poll(any(Duration.class));
        verify(consumer, times(3)).assignment();
    }

    private SensorNode sensorNode(Duration readingInterval) {
        SensorProperties sensorProperties =
                new SensorProperties("readings.csv", Duration.ZERO, readingInterval, ONE_HOUR);
        return new SensorNode(
                sensorProperties, consumerFactory, jsonMapper, commandService, registrationService, readingService
        );
    }

    @SafeVarargs
    private void givenAssignedPartitionsAndPolls(List<ConsumerRecord<String, String>>... batches) {
        when(consumer.assignment()).thenReturn(ALL_PARTITIONS);
        givenPolls(batches);
    }

    @SafeVarargs
    private void givenPolls(List<ConsumerRecord<String, String>>... batches) {
        OngoingStubbing<ConsumerRecords<String, String>> stubbing = when(consumer.poll(any(Duration.class)));
        for (List<ConsumerRecord<String, String>> batch : batches) {
            stubbing = stubbing.thenReturn(toConsumerRecords(batch));
        }
        stubbing.thenReturn(ConsumerRecords.empty());
    }

    private static ConsumerRecords<String, String> toConsumerRecords(List<ConsumerRecord<String, String>> batch) {
        Map<TopicPartition, List<ConsumerRecord<String, String>>> recordsByPartition = new LinkedHashMap<>();
        for (ConsumerRecord<String, String> record : batch) {
            recordsByPartition
                    .computeIfAbsent(new TopicPartition(record.topic(), record.partition()), _ -> new ArrayList<>())
                    .add(record);
        }
        return new ConsumerRecords<>(recordsByPartition, Map.of());
    }

    @SafeVarargs
    private static List<ConsumerRecord<String, String>> batch(ConsumerRecord<String, String>... records) {
        return List.of(records);
    }

    private static ConsumerRecord<String, String> start() {
        return record(COMMAND_TOPIC, "{\"type\":\"Start\"}");
    }

    private static ConsumerRecord<String, String> stop() {
        return record(COMMAND_TOPIC, "{\"type\":\"Stop\"}");
    }

    private static ConsumerRecord<String, String> register() {
        return record(REGISTER_TOPIC, "{\"id\":" + 2 + "}");
    }

    private static ConsumerRecord<String, String> reading() {
        return record(READINGS_TOPIC, READING_JSON);
    }

    private static ConsumerRecord<String, String> record(String topic, String value) {
        return new ConsumerRecord<>(topic, 0, 0L, null, value);
    }

}
