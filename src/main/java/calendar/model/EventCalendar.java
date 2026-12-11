package calendar.model;

import calendar.model.CalendarException.Reason;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Календарь: набор серий событий с общим представлением «повестка на интервал». */
public final class EventCalendar {

    private final Map<EventId, EventSeries> seriesById = new LinkedHashMap<>();

    /** Создаёт пустой календарь. */
    public EventCalendar() {
    }

    /**
     * Добавляет серию.
     *
     * @param series серия
     * @throws NullPointerException если {@code series == null}
     * @throws CalendarException    с причиной {@link Reason#DUPLICATE_SERIES},
     *                              если серия с таким идентификатором уже есть
     */
    public void add(EventSeries series) throws CalendarException {
        Objects.requireNonNull(series, "series");
        if (seriesById.putIfAbsent(series.id(), series) != null) {
            throw new CalendarException(Reason.DUPLICATE_SERIES,
                    "Серия с идентификатором " + series.id() + " уже есть в календаре");
        }
    }

    /**
     * Ищет серию по идентификатору.
     *
     * @param id идентификатор
     * @return серия или пустое значение
     * @throws NullPointerException если {@code id == null}
     */
    public Optional<EventSeries> find(EventId id) {
        return Optional.ofNullable(seriesById.get(Objects.requireNonNull(id, "id")));
    }

    /**
     * Возвращает число серий.
     *
     * @return количество серий
     */
    public int size() {
        return seriesById.size();
    }

    /**
     * Возвращает все серии в порядке добавления.
     *
     * @return копия списка; изменение списка календарь не затрагивает
     */
    public List<EventSeries> allSeries() {
        return List.copyOf(seriesById.values());
    }

    /**
     * Строит повестку: все вхождения всех серий на интервале.
     *
     * @param from начало интервала, включительно
     * @param to   конец интервала, включительно
     * @return вхождения, отсортированные по дате, затем по заголовку
     * @throws NullPointerException     если любой аргумент {@code null}
     * @throws IllegalArgumentException если {@code from} позже {@code to}
     */
    public List<Occurrence> agenda(LocalDate from, LocalDate to) {
        List<Occurrence> all = new ArrayList<>();
        for (EventSeries series : seriesById.values()) {
            all.addAll(series.occurrences(from, to));
        }
        all.sort(Comparator.comparing(Occurrence::date).thenComparing(Occurrence::title));
        return all;
    }
}
