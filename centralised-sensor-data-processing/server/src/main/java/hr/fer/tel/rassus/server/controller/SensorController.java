package hr.fer.tel.rassus.server.controller;

import hr.fer.tel.rassus.server.dto.SensorDto;
import hr.fer.tel.rassus.server.dto.SensorDataDto;
import hr.fer.tel.rassus.server.service.SensorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/sensors")
@RequiredArgsConstructor
public class SensorController {

    private final SensorService sensorService;

    @PostMapping
    public ResponseEntity<SensorDto> createSensor(@RequestBody @Valid SensorDataDto sensorDataDto) {
        SensorDto sensorDto = sensorService.registerSensor(sensorDataDto);
        URI location = ServletUriComponentsBuilder.
                fromCurrentRequest().
                path("/{id}").
                buildAndExpand(sensorDto.id()).
                toUri();
        return ResponseEntity.created(location).body(sensorDto);
    }

    @GetMapping
    public ResponseEntity<List<SensorDto>> getAllSensors() {
        return ResponseEntity.ok(sensorService.getAllSensors());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SensorDto> getSensorById(@PathVariable Long id) {
        return ResponseEntity.ok(sensorService.getSensorById(id));
    }

    @GetMapping("/{id}/nearest-neighbour")
    public ResponseEntity<SensorDataDto> getNearestNeighbour(@PathVariable Long id) {
        return sensorService.getNearestNeighbour(id).
                map(ResponseEntity::ok).
                orElseGet(() -> ResponseEntity.noContent().build());
    }

}
