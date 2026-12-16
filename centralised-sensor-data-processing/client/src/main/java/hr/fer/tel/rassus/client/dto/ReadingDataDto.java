package hr.fer.tel.rassus.client.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.io.Serializable;

public record ReadingDataDto(
        @NotNull Double temperature,
        @NotNull @Positive Double pressure,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double humidity,
        @Positive Double co,
        @Positive Double no2,
        @Positive Double so2) implements Serializable {

}
