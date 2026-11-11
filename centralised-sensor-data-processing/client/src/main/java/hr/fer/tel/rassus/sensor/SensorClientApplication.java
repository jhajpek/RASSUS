package hr.fer.tel.rassus.sensor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SensorClientApplication {

    static void main(String[] args) {
        SpringApplication.run(SensorClientApplication.class, args);
    }

}
