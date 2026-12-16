package hr.fer.tel.rassus.sensor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("sensor")
public record SensorProperties(
        String readingsFile,
        Duration pollTimeout,
        Duration readingInterval,
        Duration sortInterval) {

}
