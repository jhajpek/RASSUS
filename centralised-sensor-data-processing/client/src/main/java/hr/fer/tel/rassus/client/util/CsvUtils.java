package hr.fer.tel.rassus.client.util;

import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.MappingIterator;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvReadFeature;
import tools.jackson.dataformat.csv.CsvSchema;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvUtils {

    private static final CsvMapper CSV_MAPPER = CsvMapper.builder().
            enable(CsvReadFeature.EMPTY_STRING_AS_NULL).
            disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).
            enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES).
            build();

    private static final CsvSchema CSV_SCHEMA = CsvSchema.emptySchema().withHeader();

    private CsvUtils() {}

    public static <T> List<T> readCsvFile(String csvFilePath, Class<T> type) throws IOException {
        try (
                Reader reader = new InputStreamReader(
                        new ClassPathResource(csvFilePath).getInputStream(),
                        StandardCharsets.UTF_8
                );
                MappingIterator<T> rows = CSV_MAPPER.readerFor(type).with(CSV_SCHEMA).readValues(reader)
        ) {
            return rows.readAll();
        }
    }

}
