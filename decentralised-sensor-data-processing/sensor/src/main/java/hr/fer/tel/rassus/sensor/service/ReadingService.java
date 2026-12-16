package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.clock.EmulatedSystemClock;
import hr.fer.tel.rassus.sensor.clock.VectorClock;
import hr.fer.tel.rassus.sensor.dto.ReadingMessage;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import hr.fer.tel.rassus.sensor.reading.ReadingGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.READINGS_TOPIC;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReadingService {

    private static final Comparator<ReadingMessage> SCALAR_TIMESTAMP_COMPARATOR = Comparator
            .comparingLong(ReadingMessage::scalarTimestamp)
            .thenComparingInt(ReadingMessage::id);
    private static final Comparator<ReadingMessage> VECTOR_TIMESTAMP_COMPARATOR = Comparator
            .comparing(ReadingMessage::vectorTimestamp, VectorClock.COUNTER_VECTOR_COMPARATOR)
            .thenComparingInt(ReadingMessage::id);

    private final EmulatedSystemClock scalarClock;
    private final VectorClock vectorClock;

    private final ReadingGenerator<Double> readingGenerator;

    private final KafkaMessageService kafkaMessageService;

    private final List<ReadingMessage> pendingReadings = new ArrayList<>();
    private final List<ReadingMessage> readings = new ArrayList<>();

    public void start(int id) {
        readingGenerator.startGeneration();
        pendingReadings.forEach(readingMessage -> processReadingMessage(id, readingMessage));
        pendingReadings.clear();
    }

    public void sendReadingMessage(int id) {
        vectorClock.incrementCounterForId(id);
        ReadingMessage readingMessage = new ReadingMessage(
                id,
                readingGenerator.getReading(),
                scalarClock.currentTimeMillis(),
                vectorClock.getCounterVector()
        );
        readings.add(readingMessage);
        kafkaMessageService.send(READINGS_TOPIC, readingMessage);
    }

    public void receiveReadingMessage(int id, SensorState sensorState, ReadingMessage readingMessage) {
        if (readingMessage.id() <= 0 || readingMessage.vectorTimestamp() == null) {
            log.warn("Sensor with id={} has received an invalid reading: {}.", id, readingMessage);
            return;
        }

        if (readingMessage.id() == id) {
            return;
        }

        if (sensorState == SensorState.READY) {
            pendingReadings.add(readingMessage);
            return;
        }

        if (sensorState == SensorState.STOPPED) {
            log.info(
                    "Sensor with id={} has received a reading after the Stop message (same poll batch), "
                            + "it will be included in the final sort.", id
            );
        }

        processReadingMessage(id, readingMessage);
    }

    public void sortAndLogReadings(int id) {
        if (readings.isEmpty()) {
            log.info("Sensor with id={} has no readings to sort.", id);
            return;
        }

        log.info("Sensor with id={} readings sorted by scalar timestamp:", id);
        getReadingsSortedByScalarTimestamp().forEach(reading -> log.info("\t{}", reading));

        log.info("Sensor with id={} readings sorted by vector timestamp:", id);
        getReadingsSortedByVectorTimestamp().forEach(reading -> log.info("\t{}", reading));

        readings.clear();
    }

    List<ReadingMessage> getReadingsSortedByScalarTimestamp() {
        return readings.stream().sorted(SCALAR_TIMESTAMP_COMPARATOR).toList();
    }

    List<ReadingMessage> getReadingsSortedByVectorTimestamp() {
        return readings.stream().sorted(VECTOR_TIMESTAMP_COMPARATOR).toList();
    }

    private void processReadingMessage(int id, ReadingMessage readingMessage) {
        scalarClock.updateSystemClockOffsetIfBehind(readingMessage.scalarTimestamp());
        vectorClock.updateCounterVector(id, readingMessage.vectorTimestamp());
        readings.add(readingMessage);
        log.info("Sensor with id={} has received reading: {}.", id, readingMessage);
    }

}
