package hr.fer.tel.rassus.sensor.clock;

import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class EmulatedSystemClock {

    private final long startTime;
    private final double jitter;

    private long offset;

    public EmulatedSystemClock() {
        startTime = System.currentTimeMillis();
        Random r = new Random();
        jitter = (r.nextInt(20 )) / 100d;
        offset = 0L;
    }

    public long currentTimeMillis() {
        long current = System.currentTimeMillis();
        long diff = current - startTime;
        double coef = diff / 1000.;
        return startTime + Math.round(diff * Math.pow((1 + jitter), coef)) + offset;
    }

    public void updateSystemClockOffsetIfBehind(long receivedTimestamp) {
        long currentTimestamp = currentTimeMillis();
        if (receivedTimestamp >= currentTimestamp) {
            offset += receivedTimestamp - currentTimestamp + 1;
        }
    }

}
