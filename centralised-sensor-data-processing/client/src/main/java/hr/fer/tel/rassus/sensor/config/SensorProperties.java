package hr.fer.tel.rassus.sensor.config;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.Range;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("sensor")
public record SensorProperties(
        @NotBlank String webServerBaseUrl,
        @NotBlank String ip,
        @Range(min = 1, max = 65535) int port,
        @NotBlank String readingsFile) {

}
