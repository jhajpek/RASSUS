package hr.fer.tel.rassus.client.util;

import java.util.Random;

public final class GeographyUtils {

    private GeographyUtils() {}

    public static double getRandomLongitude() {
        return new Random().nextDouble(15.87, Math.nextUp(16.0));
    }

    public static double getRandomLatitude() {
        return new Random().nextDouble(45.75, Math.nextUp(45.85));
    }

}
