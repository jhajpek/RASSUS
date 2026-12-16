package hr.fer.tel.rassus.client;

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
