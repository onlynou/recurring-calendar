package calendar.model;

public class CalendarException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Reason {
        INVALID_RULE,

        INVALID_LIMIT,

        OCCURRENCE_NOT_FOUND,

        DATE_OCCUPIED,

        DUPLICATE_SERIES
    }

    private final Reason reason;

    public CalendarException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
