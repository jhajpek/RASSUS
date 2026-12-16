package hr.fer.tel.rassus.sensor.clock;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

@Component
public class VectorClock {

    public static final Comparator<Map<Integer, Integer>> COUNTER_VECTOR_COMPARATOR =
            Comparator.comparingInt(VectorClock::getCounterVectorSum);

    private final Map<Integer, Integer> counterVector = new HashMap<>();

    public Map<Integer, Integer> getCounterVector() {
        return Collections.unmodifiableMap(new TreeMap<>(counterVector));
    }

    public void initializeCounterForIdIfNotExists(int id) {
        counterVector.putIfAbsent(id, 0);
    }

    public void incrementCounterForId(int id) {
        counterVector.merge(id, 1, Integer::sum);
    }

    public void updateCounterVector(int id, Map<Integer, Integer> otherCounterVector) {
        otherCounterVector.forEach((k, v) -> counterVector.merge(k, v, Math::max));
        incrementCounterForId(id);
    }

    private static int getCounterVectorSum(Map<Integer, Integer> counterVector) {
        return counterVector.values().stream().mapToInt(Integer::intValue).sum();
    }

}
