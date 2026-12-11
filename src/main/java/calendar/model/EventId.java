package calendar.model;

public record EventId(String value) {
    public EventId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Идентификатор не может быть пустым");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
