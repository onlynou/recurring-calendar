package calendar.model;

import java.time.LocalDate;
import java.util.Optional;

public interface RecurrenceRule {
    Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from);

    String describe();
}
