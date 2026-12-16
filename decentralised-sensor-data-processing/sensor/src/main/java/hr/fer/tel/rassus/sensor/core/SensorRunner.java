package hr.fer.tel.rassus.sensor.core;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.InputMismatchException;
import java.util.NoSuchElementException;
import java.util.Scanner;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SensorRunner implements CommandLineRunner {

    private final SensorNode sensorNode;

    @Override
    public void run(String @NonNull ... args) {
        Scanner scanner = new Scanner(System.in);
        int id = readSensorId(scanner);

        log.info("Sensor with id={} has started running.", id);
        sensorNode.run(id);
        log.info("Sensor with id={} has stopped running.", id);

        scanner.close();
    }

    private int readSensorId(Scanner scanner) {
        log.info("Enter a positive integer for the sensor id: ");

        while (true) {
            String input;
            try {
                int id = scanner.nextInt();
                if (id > 0) {
                    return id;
                }
                input = String.valueOf(id);
            } catch (InputMismatchException e) {
                input = scanner.next();
            } catch (NoSuchElementException e) {
                throw new IllegalStateException("Input ended before a sensor id was entered.", e);
            }

            log.warn("'{}' is not a positive integer, try again.", input);
        }
    }

}
