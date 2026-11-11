package hr.fer.tel.rassus.server.mapper;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;

public class ReadingMapper {

    public static ReadingDto toReadingDto(Reading reading) {
        return new ReadingDto(
                reading.getId(), reading.getTemperature(),
                reading.getPressure(), reading.getHumidity(),
                reading.getCo(), reading.getNo2(), reading.getSo2()
        );
    }

    public static Reading toReading(Sensor sensor, ReadingDataDto readingDataDto) {
        Reading reading = new Reading();
        reading.setSensor(sensor);
        reading.setTemperature(readingDataDto.temperature());
        reading.setPressure(readingDataDto.pressure());
        reading.setHumidity(readingDataDto.humidity());
        reading.setCo(readingDataDto.co());
        reading.setNo2(readingDataDto.no2());
        reading.setSo2(readingDataDto.so2());
        return reading;
    }

}
