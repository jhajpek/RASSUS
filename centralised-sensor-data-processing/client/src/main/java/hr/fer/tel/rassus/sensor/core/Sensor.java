package hr.fer.tel.rassus.sensor.core;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.dto.ReadingDataDto;
import hr.fer.tel.rassus.sensor.dto.SensorDataDto;
import hr.fer.tel.rassus.sensor.exception.IllegalSensorStateException;
import hr.fer.tel.rassus.sensor.grpc.GrpcClient;
import hr.fer.tel.rassus.sensor.http.HttpClient;
import hr.fer.tel.rassus.sensor.util.CsvUtils;
import hr.fer.tel.rassus.sensor.util.GeographyUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class Sensor implements SmartLifecycle {

    private static final Duration READING_INTERVAL = Duration.ofSeconds(10);

    private static final int SHUTDOWN_TIMEOUT = 3;

    private final Instant startTime = Instant.now();

    private Long sensorId;
    private final SensorProperties sensorProperties;
    private final double latitude = GeographyUtils.getRandomLatitude();
    private final double longitude = GeographyUtils.getRandomLongitude();

    private final HttpClient httpClient;

    private final GrpcClient grpcClient;

    private List<ReadingDataDto> readings;

    private boolean hasNeighbour;

    private ScheduledExecutorService scheduler;

    private boolean isRunning;

    @PostConstruct
    private void getReadings() throws IOException {
        readings = CsvUtils.readCsvFile(sensorProperties.readingsFile(), ReadingDataDto.class).stream().
                map(this::nullifyZeroGasValues).
                toList();
        if (readings.isEmpty()) {
            throw new IllegalSensorStateException("No readings in " + sensorProperties.readingsFile());
        }
    }

    @Override
    public void start() {
        String ip = sensorProperties.ip();
        int port = sensorProperties.port();
        sensorId = httpClient.createSensor(new SensorDataDto(latitude, longitude, ip, port)).id();
        log.info(
                "Sensor with id={} is located at ({}, {}) and is available at {}:{}",
                sensorId, latitude, longitude, ip, port
        );

        Optional<SensorDataDto> neighbour = httpClient.getNearestNeighbour(sensorId);

        if (neighbour.isPresent()) {
            grpcClient.connect(neighbour.get().ip(), neighbour.get().port());
            hasNeighbour = true;
        } else {
            log.info("No nearest neighbour sensor: readings will not be calibrated");
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().name("sensor-data-processing").factory());
        scheduler.scheduleAtFixedRate(
                this::processReading, 0, READING_INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
        isRunning = true;
        log.info("Sensor started: processing a reading every {}s", READING_INTERVAL.toSeconds());
    }

    @Override
    public void stop() {
        isRunning = false;

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(SHUTDOWN_TIMEOUT, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        grpcClient.disconnect();

        log.info("Sensor stopped working");
    }

    @Override
    public boolean isRunning() {
        return isRunning;
    }

    @Override
    public int getPhase() {
        return 1;
    }

    private void processReading() {
        try {
            ReadingDataDto reading = getCurrentReading();
            log.info("Sensor reading: {}", reading);

            if (hasNeighbour) {
                Optional<ReadingDataDto> neighbourReading = grpcClient.requestReading();
                if (neighbourReading.isPresent()) {
                    log.info("Neighbour sensor reading: {}", neighbourReading.get());
                    reading = calibrate(reading, nullifyZeroGasValues(neighbourReading.get()));
                    log.info("Calibrated reading: {}", reading);
                } else {
                    log.warn("Neighbour sensor unavailable: sending uncalibrated reading");
                }
            }

            httpClient.createReading(sensorId, reading);
            log.info("Reading sent to the server");
        } catch (Exception e) {
            log.error("Reading processing failed: ", e);
        }
    }

    public ReadingDataDto getCurrentReading() {
        int activeSeconds = (int) Duration.between(startTime, Instant.now()).toSeconds();
        return readings.get(activeSeconds % readings.size());
    }

    private ReadingDataDto calibrate(ReadingDataDto reading1, ReadingDataDto reading2) {
        return new ReadingDataDto(
                calculateAverage(reading1.temperature(), reading2.temperature()),
                calculateAverage(reading1.pressure(), reading2.pressure()),
                calculateAverage(reading1.humidity(), reading2.humidity()),
                calculateAverage(reading1.co(), reading2.co()),
                calculateAverage(reading1.no2(), reading2.no2()),
                calculateAverage(reading1.so2(), reading2.so2())
        );
    }

    private Double calculateAverage(Double value, Double otherValue) {
        if (value == null) {
            return otherValue;
        }
        if (otherValue == null) {
            return value;
        }
        return (value + otherValue) / 2;
    }

    private ReadingDataDto nullifyZeroGasValues(ReadingDataDto reading) {
        return new ReadingDataDto(
                reading.temperature(),
                reading.pressure(),
                reading.humidity(),
                zeroToNull(reading.co()),
                zeroToNull(reading.no2()),
                zeroToNull(reading.so2())
        );
    }

    private Double zeroToNull(Double value) {
        return value == null || value == 0 ? null : value;
    }

}
