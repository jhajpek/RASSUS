package hr.fer.tel.rassus.sensor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SensorApplication {

	static void main(String[] args) {
		SpringApplication.run(SensorApplication.class, args);
	}

}
