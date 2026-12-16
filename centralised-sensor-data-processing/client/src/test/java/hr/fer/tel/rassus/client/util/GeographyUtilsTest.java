package hr.fer.tel.rassus.client.util;

import org.junit.jupiter.api.RepeatedTest;

import static org.assertj.core.api.Assertions.assertThat;

public class GeographyUtilsTest {

    @RepeatedTest(10)
    void GetRandomLatitude_Always_ReturnsLatitudeWithinRange() {
        assertThat(GeographyUtils.getRandomLatitude()).isBetween(45.75, 45.85);
    }

    @RepeatedTest(10)
    void GetRandomLongitude_Always_ReturnsLongitudeWithinRange() {
        assertThat(GeographyUtils.getRandomLongitude()).isBetween(15.87, 16.0);
    }

}
