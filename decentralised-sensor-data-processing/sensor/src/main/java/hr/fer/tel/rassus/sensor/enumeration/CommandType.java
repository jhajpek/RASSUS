package hr.fer.tel.rassus.sensor.enumeration;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum CommandType {

    @JsonProperty("Start")
    START,

    @JsonProperty("Stop")
    STOP

}
