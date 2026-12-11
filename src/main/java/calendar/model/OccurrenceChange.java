package calendar.model;

import java.time.LocalDate;

record OccurrenceChange(boolean removed, LocalDate date, String title) {
}
