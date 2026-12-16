package hr.fer.tel.rassus.coordinator.enumeration;

public enum CommandType {

    START, STOP;

    @Override
    public String toString() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }

}
