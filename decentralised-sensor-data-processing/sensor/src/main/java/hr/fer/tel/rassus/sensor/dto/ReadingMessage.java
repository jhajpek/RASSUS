package hr.fer.tel.rassus.sensor.dto;

import java.util.Map;

public record ReadingMessage(
        int id,
        Double reading,
        long scalarTimestamp,
        Map<Integer, Integer> vectorTimestamp) {

}
