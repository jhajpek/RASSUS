package hr.fer.tel.rassus.client.exception;

public class IllegalSensorStateException extends RuntimeException {

    public IllegalSensorStateException(String message) {
        super(message);
    }

    public IllegalSensorStateException(String message, Throwable cause) {
        super(message, cause);
    }

}
