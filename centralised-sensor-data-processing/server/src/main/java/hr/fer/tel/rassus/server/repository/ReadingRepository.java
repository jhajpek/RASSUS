package hr.fer.tel.rassus.server.repository;

import hr.fer.tel.rassus.server.entity.Reading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReadingRepository extends JpaRepository<Reading, Long> {

    List<Reading> findAllBySensorIdOrderById(Long sensorId);

    Optional<Reading> findByIdAndSensorId(Long id, Long sensorId);

}
