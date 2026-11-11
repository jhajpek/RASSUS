package hr.fer.tel.rassus.server.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReadingDto(
        Long id, Double temperature, Double pressure,
        Double humidity, Double co, Double no2, Double so2) implements Serializable {

}
