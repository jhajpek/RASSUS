package hr.fer.tel.rassus.sensor.reading.impl;

import hr.fer.tel.rassus.sensor.config.SensorProperties;
import hr.fer.tel.rassus.sensor.reading.ReadingGenerator;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class NO2ReadingGenerator extends ReadingGenerator<Double> {

    private static final int NO2_COLUMN_IDX = 4;

    protected NO2ReadingGenerator(SensorProperties sensorProperties) throws IOException {
        super(sensorProperties);
    }

    @Override
    public Double getReading() {
        String row = rows.get((int) (getNumberOfActiveSeconds() % rows.size()));
        String no2 = row.split(",", -1)[NO2_COLUMN_IDX];
        return no2.isBlank() ? null : Double.parseDouble(no2);
    }

}
