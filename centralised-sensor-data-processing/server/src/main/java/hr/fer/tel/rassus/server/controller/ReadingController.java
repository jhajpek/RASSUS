package hr.fer.tel.rassus.server.controller;

import hr.fer.tel.rassus.server.dto.ReadingDataDto;
import hr.fer.tel.rassus.server.dto.ReadingDto;
import hr.fer.tel.rassus.server.service.ReadingService;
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
@RequestMapping("/api/sensors/{sensorId}/readings")
@RequiredArgsConstructor
public class ReadingController {

    private final ReadingService readingService;

    @PostMapping
    public ResponseEntity<ReadingDto> createReading(
            @PathVariable Long sensorId, @RequestBody @Valid ReadingDataDto readingDataDto) {
        ReadingDto readingDto = readingService.createReading(sensorId, readingDataDto);
        URI location = ServletUriComponentsBuilder.
              fromCurrentRequest().
              path("/{id}").
              buildAndExpand(readingDto.id()).
              toUri();
        return ResponseEntity.created(location).body(readingDto);
    }

    @GetMapping
    public ResponseEntity<List<ReadingDto>> getReadingsBySensorId(@PathVariable Long sensorId) {
        return ResponseEntity.ok(readingService.getAllSensorReadings(sensorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReadingDto> getReadingById(
            @PathVariable Long sensorId, @PathVariable Long id) {
        return ResponseEntity.ok(readingService.getSpecificSensorReading(sensorId, id));
    }

}
