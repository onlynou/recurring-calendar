package calendar.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import calendar.model.CalendarException.Reason;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventCalendarTest {

    private static EventSeries series(String id, String title, int interval) throws CalendarException {
        return new EventSeries(new EventId(id), title, LocalDate.of(2027, 1, 4),
                new EveryNDaysRule(interval), SeriesLimit.unlimited());
    }

    @Test
    void duplicateSeriesIdIsRejected() throws CalendarException {
        var calendar = new EventCalendar();
        calendar.add(series("a", "A", 1));
        var ex = assertThrows(CalendarException.class, () -> calendar.add(series("a", "Другая", 2)));
        assertEquals(Reason.DUPLICATE_SERIES, ex.reason());
        assertEquals(1, calendar.size());
    }

    @Test
    void agendaIsSortedByDateThenTitle() throws CalendarException {
        var calendar = new EventCalendar();
        calendar.add(series("b", "Б", 1));
        calendar.add(series("a", "А", 2));
        var agenda = calendar.agenda(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 5));
        var titles = agenda.stream().map(Occurrence::title).toList();
        assertEquals(List.of("А", "Б", "Б"), titles); // 04.01: А, Б; 05.01: Б
    }

    @Test
    void allSeriesReturnsCopy() throws CalendarException {
        var calendar = new EventCalendar();
        calendar.add(series("a", "A", 1));
        assertThrows(UnsupportedOperationException.class, () -> calendar.allSeries().clear());
        assertTrue(calendar.find(new EventId("a")).isPresent());
    }
}
