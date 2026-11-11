package hr.fer.tel.rassus.sensor.dto;

import java.io.Serializable;

public record SensorDto(Long id, Double latitude, Double longitude,
                        String ip, Integer port) implements Serializable {

}
