package hr.fer.tel.rassus.server.util;

import hr.fer.tel.rassus.server.entity.Reading;
import hr.fer.tel.rassus.server.entity.Sensor;

public class TestDataFactory {

    public static Sensor getValidSensor(String ip, int port) {
        Sensor sensor = new Sensor();
        sensor.setLatitude(45.76);
        sensor.setLongitude(15.88);
        sensor.setIp(ip);
        sensor.setPort(port);
        return sensor;
    }

    public static Sensor getSensor(Long id, String ip, int port,
                                   double latitude, double longitude) {
        Sensor sensor = getValidSensor(ip, port);
        sensor.setId(id);
        sensor.setLatitude(latitude);
        sensor.setLongitude(longitude);
        return sensor;
    }

    public static Reading getValidReading(Sensor sensor) {
        Reading reading = new Reading();
        reading.setSensor(sensor);
        reading.setTemperature(32.0);
        reading.setPressure(1109.0);
        reading.setHumidity(40.0);
        return reading;
    }

    public static Reading getReading(Long id, Sensor sensor, double temperature,
                                     double pressure, double humidity) {
        Reading reading = getValidReading(sensor);
        reading.setId(id);
        reading.setTemperature(temperature);
        reading.setPressure(pressure);
        reading.setHumidity(humidity);
        return reading;
    }

}
