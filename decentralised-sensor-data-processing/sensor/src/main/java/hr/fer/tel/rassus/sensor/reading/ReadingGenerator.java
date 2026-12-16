package hr.fer.tel.rassus.sensor.reading;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

public abstract class ReadingGenerator<T> {

    private long generationStartTime = System.currentTimeMillis();

    protected final List<String> rows;

    protected ReadingGenerator(SensorProperties sensorProperties) throws IOException {
        String csvFileContent = new ClassPathResource(sensorProperties.readingsFile())
                .getContentAsString(StandardCharsets.UTF_8);
        this.rows = csvFileContent.lines().skip(1).toList();
    }

    public void startGeneration() {
        long offsetSeconds = new Random().nextLong(rows.size());
        generationStartTime = System.currentTimeMillis() - offsetSeconds * 1000;
    }

    protected long getNumberOfActiveSeconds() {
        return (System.currentTimeMillis() - generationStartTime) / 1000;
    }

    public abstract T getReading();

}
