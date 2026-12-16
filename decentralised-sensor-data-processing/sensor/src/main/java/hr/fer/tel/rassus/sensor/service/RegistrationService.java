package hr.fer.tel.rassus.sensor.service;

import hr.fer.tel.rassus.sensor.clock.VectorClock;
import hr.fer.tel.rassus.sensor.dto.RegisterMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static hr.fer.tel.rassus.sensor.config.TopicConfig.REGISTER_TOPIC;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {

    private final VectorClock vectorClock;

    private final KafkaMessageService kafkaMessageService;

    public void sendRegisterMessage(int id) {
        vectorClock.initializeCounterForIdIfNotExists(id);
        kafkaMessageService.send(REGISTER_TOPIC, new RegisterMessage(id));
        log.info("Sensor with id={} has sent registration to Register topic.", id);
    }

    public void receiveRegisterMessage(int id, RegisterMessage registerMessage) {
        if (registerMessage.id() == id) {
            return;
        }
        log.info("Sensor with id={} has received registration of sensor with id={}.", id, registerMessage.id());
        vectorClock.initializeCounterForIdIfNotExists(registerMessage.id());
    }

}
