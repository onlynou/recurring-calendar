package calendar.model;

import calendar.model.CalendarException.Reason;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import java.util.Optional;

public final class EventCalendar {
    private final Map<EventId, EventSeries> seriesById = new LinkedHashMap<>();

    public EventCalendar() {
    }

    public void add(EventSeries series) throws CalendarException {
        if (seriesById.putIfAbsent(series.id(), series) != null) {
            throw new CalendarException(Reason.DUPLICATE_SERIES,
                    "Серия с идентификатором " + series.id() + " уже есть в календаре");
        }
    }

    public Optional<EventSeries> find(EventId id) {
        return Optional.ofNullable(seriesById.get(id));
    }

    public int size() {
        return seriesById.size();
    }

    public List<EventSeries> allSeries() {
        return List.copyOf(seriesById.values());
    }

    public List<Occurrence> agenda(LocalDate from, LocalDate to) {
        List<Occurrence> all = new ArrayList<>();
        for (EventSeries series : seriesById.values()) {
            all.addAll(series.occurrences(from, to));
        }
        all.sort(Comparator.comparing(Occurrence::date).thenComparing(Occurrence::title));
        return all;
    }
}
