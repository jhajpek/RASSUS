package hr.fer.tel.rassus.server.exception;

public class SensorNotFoundException extends ResourceNotFoundException {

    public SensorNotFoundException(String message) {
        super(message);
    }

}
