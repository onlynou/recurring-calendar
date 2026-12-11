package calendar.model;

import java.time.LocalDate;

public record Occurrence(EventId seriesId, String title, LocalDate date, LocalDate originalDate) {
    public boolean isMoved() {
        return !date.equals(originalDate);
    }
}
