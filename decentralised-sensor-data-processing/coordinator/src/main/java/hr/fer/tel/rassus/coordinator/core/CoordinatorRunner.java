package hr.fer.tel.rassus.coordinator.core;

import hr.fer.tel.rassus.coordinator.enumeration.CommandType;
import hr.fer.tel.rassus.coordinator.service.CommandService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class CoordinatorRunner implements CommandLineRunner {

    private final CommandService commandService;

    @Override
    public void run(String @NonNull ... args) throws Exception {
        log.info("Coordinator has started running.");
        Scanner scanner = new Scanner(System.in);

        log.info("Run all sensors then press Enter to send the message START to Command topic...");
        scanner.nextLine();
        commandService.send(CommandType.START);

        log.info("Press Enter to send the message STOP to Command topic...");
        scanner.nextLine();
        commandService.send(CommandType.STOP);

        scanner.close();
        log.info("Coordinator has stopped running.");
    }

}
