package hr.fer.tel.rassus.server.mapper;

import hr.fer.tel.rassus.server.dto.SensorDto;
import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.entity.Sensor;

public class SensorMapper {

    public static SensorDto toSensorDto(Sensor sensor) {
        return new SensorDto(
                sensor.getId(), sensor.getLatitude(), sensor.getLongitude(),
                sensor.getIp(), sensor.getPort()
        );
    }

    public static SensorDataDto toSensorDataDto(Sensor sensor) {
        return new SensorDataDto(
                sensor.getLatitude(), sensor.getLongitude(),
                sensor.getIp(), sensor.getPort()
        );
    }

    public static Sensor toSensor(SensorDataDto sensorDataDto) {
        Sensor sensor = new Sensor();
        sensor.setLatitude(sensorDataDto.latitude());
        sensor.setLongitude(sensorDataDto.longitude());
        sensor.setIp(sensorDataDto.ip());
        sensor.setPort(sensorDataDto.port());
        return sensor;
    }

}
