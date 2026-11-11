package hr.fer.tel.rassus.sensor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Bean
    public RestClient restClient(RestClient.Builder builder, SensorProperties sensorProperties) {
        return builder.baseUrl(sensorProperties.webServerBaseUrl()).build();
    }

}
