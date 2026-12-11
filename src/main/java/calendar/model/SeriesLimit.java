package calendar.model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public final class SeriesLimit {
    private static final SeriesLimit UNLIMITED = new SeriesLimit(0, null);

    private final int maxCount;
    private final LocalDate until;

    private SeriesLimit(int maxCount, LocalDate until) {
        this.maxCount = maxCount;
        this.until = until;
    }

    public static SeriesLimit unlimited() {
        return UNLIMITED;
    }

    public static SeriesLimit maxCount(int count) throws CalendarException {
        if (count < 1) {
            throw new CalendarException(CalendarException.Reason.INVALID_LIMIT,
                    "Число повторений должно быть не меньше 1, получено: " + count);
        }
        return new SeriesLimit(count, null);
    }

    public static SeriesLimit until(LocalDate lastDate) {
        return new SeriesLimit(0, Objects.requireNonNull(lastDate, "lastDate"));
    }

    public OptionalInt count() {
        return maxCount == 0 ? OptionalInt.empty() : OptionalInt.of(maxCount);
    }

    public Optional<LocalDate> lastDate() {
        return Optional.ofNullable(until);
    }

    boolean allows(int index, LocalDate date) {
        boolean countOk = maxCount == 0 || index < maxCount;
        boolean dateOk = until == null || !date.isAfter(until);
        return countOk && dateOk;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SeriesLimit other
                && maxCount == other.maxCount && Objects.equals(until, other.until);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxCount, until);
    }

    @Override
    public String toString() {
        if (maxCount > 0) {
            return "не более " + maxCount + " раз";
        }
        return until != null ? "до " + until : "без ограничения";
    }
}
