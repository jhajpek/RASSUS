package hr.fer.tel.rassus.server.repository;

import hr.fer.tel.rassus.server.entity.Sensor;
import hr.fer.tel.rassus.server.exception.SensorNotFoundException;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SensorRepository extends JpaRepository<Sensor, Long> {

    default Sensor findByIdOrThrow(Long id) {
        return findById(id).orElseThrow(() ->
                new SensorNotFoundException(String.format("Sensor with id %d does not exist", id)));
    }

}
