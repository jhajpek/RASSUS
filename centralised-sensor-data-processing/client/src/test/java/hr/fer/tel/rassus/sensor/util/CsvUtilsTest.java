package hr.fer.tel.rassus.sensor.util;

import hr.fer.tel.rassus.sensor.dto.ReadingDataDto;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class CsvUtilsTest {

    @Test
    void ReadCsvFile_ValidCsv_MapsRowsWithCaseInsensitiveHeadersAndEmptyValuesAsNull() throws IOException {
        // Act
        List<ReadingDataDto> readings = CsvUtils.readCsvFile("test-readings.csv", ReadingDataDto.class);

        // Assert
        assertThat(readings).containsExactly(
                new ReadingDataDto(20.0, 1000.0, 40.0, 0.0, 50.0, null),
                new ReadingDataDto(22.0, 1002.0, 42.0, 70.0, null, 5.0)
        );
    }

    @Test
    void ReadCsvFile_HeaderOnly_ReturnsEmptyList() throws IOException {
        // Act
        List<ReadingDataDto> readings = CsvUtils.readCsvFile("test-readings-empty.csv", ReadingDataDto.class);

        // Assert
        assertThat(readings).isEmpty();
    }

    @Test
    void ReadCsvFile_MissingFile_ThrowsIOException() {
        // Act
        Throwable throwable = catchThrowable(() -> CsvUtils.readCsvFile("404.csv", ReadingDataDto.class));

        // Assert
        assertThat(throwable).isInstanceOf(IOException.class);
    }

}
