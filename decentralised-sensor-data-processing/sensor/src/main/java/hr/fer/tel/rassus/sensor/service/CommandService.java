package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.dto.CommandMessage;
import hr.fer.tel.rassus.sensor.enumeration.SensorState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandService {

    private final RegistrationService registrationService;

    private final ReadingService readingService;

    public SensorState receiveCommandMessage(int id, SensorState sensorState, CommandMessage commandMessage) {
        return switch (commandMessage.type()) {
            case START -> handleStart(id, sensorState);
            case STOP -> handleStop(id, sensorState);
        };
    }

    private SensorState handleStart(int id, SensorState sensorState) {
        if (sensorState != SensorState.READY) {
            return sensorState;
        }
        log.info("Sensor with id={} has received Start message from Command topic.", id);
        registrationService.sendRegisterMessage(id);
        readingService.start(id);
        return SensorState.RUNNING;
    }

    private SensorState handleStop(int id, SensorState sensorState) {
        if (sensorState == SensorState.STOPPED) {
            return sensorState;
        }
        log.info("Sensor with id={} has received Stop message from Command topic.", id);
        return SensorState.STOPPED;
    }

}
