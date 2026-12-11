package calendar.model;

import calendar.model.CalendarException.Reason;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Серия повторяющихся событий: заголовок, дата начала, правило повторения и ограничение.
 *
 * <p>Отдельные вхождения можно удалить, перенести или переименовать, остальные при этом
 * не меняются. Изменения хранятся по <em>исходной</em> дате вхождения (той, на которую
 * оно выпало по правилу).
 *
 * <p>{@code equals}/{@code hashCode} не переопределены: серия изменяемая и различается
 * по {@link #id()}, а не по содержимому.
 */
public final class EventSeries {

    private final EventId id;
    private final String title;
    private final LocalDate start;
    private final RecurrenceRule rule;
    private final SeriesLimit limit;
    /** Изменения вхождений: ключ - исходная дата по правилу. */
    private final Map<LocalDate, OccurrenceChange> changes = new TreeMap<>();

    /**
     * Создаёт серию.
     *
     * @param id    идентификатор
     * @param title непустой заголовок
     * @param start дата начала серии
     * @param rule  правило повторения
     * @param limit ограничение серии
     * @throws IllegalArgumentException если заголовок пуст
     * @throws CalendarException        если конечная дата раньше даты начала
     */
    public EventSeries(EventId id, String title, LocalDate start,
                       RecurrenceRule rule, SeriesLimit limit) throws CalendarException {
        this.id = Objects.requireNonNull(id);
        this.start = Objects.requireNonNull(start);
        this.rule = Objects.requireNonNull(rule);
        this.limit = Objects.requireNonNull(limit);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Заголовок не может быть пустым");
        }
        this.title = title;
        if (limit.lastDate().isPresent() && limit.lastDate().get().isBefore(start)) {
            throw new CalendarException(Reason.INVALID_LIMIT,
                    "Конечная дата " + limit.lastDate().get() + " раньше даты начала " + start);
        }
    }

    /**
     * Возвращает идентификатор серии.
     *
     * @return идентификатор
     */
    public EventId id() {
        return id;
    }

    /**
     * Возвращает заголовок серии.
     *
     * @return заголовок
     */
    public String title() {
        return title;
    }

    /**
     * Возвращает дату начала серии.
     *
     * @return дата начала
     */
    public LocalDate start() {
        return start;
    }

    /**
     * Возвращает правило повторения.
     *
     * @return правило
     */
    public RecurrenceRule rule() {
        return rule;
    }

    /**
     * Возвращает ограничение серии.
     *
     * @return ограничение
     */
    public SeriesLimit limit() {
        return limit;
    }

    /**
     * Разворачивает серию в список дат на интервале с учётом удалений и переносов.
     *
     * @param from начало интервала, включительно
     * @param to   конец интервала, включительно
     * @return даты по возрастанию (новый список)
     * @throws IllegalArgumentException если {@code from} позже {@code to}
     */
    public List<LocalDate> dates(LocalDate from, LocalDate to) {
        List<LocalDate> result = new ArrayList<>();
        for (Occurrence occurrence : occurrences(from, to)) {
            result.add(occurrence.date());
        }
        return result;
    }

    /**
     * Разворачивает серию в список вхождений на интервале с учётом удалений,
     * переносов и переименований.
     *
     * @param from начало интервала, включительно
     * @param to   конец интервала, включительно
     * @return вхождения по возрастанию даты (новый список)
     * @throws IllegalArgumentException если {@code from} позже {@code to}
     */
    public List<Occurrence> occurrences(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Начало интервала " + from + " позже конца " + to);
        }
        List<Occurrence> result = new ArrayList<>();

        // вхождения по правилу, которые никто не трогал
        for (LocalDate date : generate(from, to)) {
            if (!changes.containsKey(date)) {
                result.add(new Occurrence(id, title, date, date));
            }
        }
        // изменённые вхождения смотрим по новой дате: перенос мог занести их в интервал
        for (Map.Entry<LocalDate, OccurrenceChange> entry : changes.entrySet()) {
            OccurrenceChange change = entry.getValue();
            if (change.removed()) {
                continue;
            }
            boolean inside = !change.date().isBefore(from) && !change.date().isAfter(to);
            if (inside) {
                String name = change.title() != null ? change.title() : title;
                result.add(new Occurrence(id, name, change.date(), entry.getKey()));
            }
        }
        result.sort(Comparator.comparing(Occurrence::date));
        return result;
    }

    /**
     * Находит ближайшее вхождение строго после указанной даты.
     *
     * @param date дата, после которой ищем
     * @return дата следующего вхождения или пустой результат, если серия закончилась
     */
    public Optional<LocalDate> nextAfter(LocalDate date) {
        LocalDate best = null;

        // среди перенесённых и переименованных ищем самую раннюю дату после date
        for (OccurrenceChange change : changes.values()) {
            if (!change.removed() && change.date().isAfter(date)) {
                if (best == null || change.date().isBefore(best)) {
                    best = change.date();
                }
            }
        }
        // среди нетронутых вхождений по правилу берём первое после date
        Optional<LocalDate> untouched = firstUntouchedAfter(date);
        if (untouched.isPresent()) {
            if (best == null || untouched.get().isBefore(best)) {
                best = untouched.get();
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Удаляет одно вхождение, остальные не затрагиваются.
     *
     * @param date текущая дата удаляемого вхождения
     * @throws CalendarException если на эту дату вхождения нет
     */
    public void removeOccurrence(LocalDate date) throws CalendarException {
        LocalDate original = findOriginal(date);
        changes.put(original, new OccurrenceChange(true, null, null));
    }

    /**
     * Переносит одно вхождение на другую дату, остальные не затрагиваются.
     *
     * @param from текущая дата вхождения
     * @param to   новая дата
     * @throws CalendarException если на дату {@code from} вхождения нет
     *                           или на дату {@code to} уже есть вхождение этой серии
     */
    public void moveOccurrence(LocalDate from, LocalDate to) throws CalendarException {
        LocalDate original = findOriginal(from);
        if (!occurrences(to, to).isEmpty()) {
            throw new CalendarException(Reason.DATE_OCCUPIED,
                    "На " + to + " уже есть вхождение серии «" + title + "»");
        }
        OccurrenceChange old = changes.get(original);
        String customTitle = old == null ? null : old.title(); // прежнее переименование сохраняем
        changes.put(original, new OccurrenceChange(false, to, customTitle));
    }

    /**
     * Переименовывает одно вхождение.
     *
     * @param date     текущая дата вхождения
     * @param newTitle новый непустой заголовок
     * @throws IllegalArgumentException если заголовок пуст
     * @throws CalendarException        если на эту дату вхождения нет
     */
    public void renameOccurrence(LocalDate date, String newTitle) throws CalendarException {
        if (newTitle == null || newTitle.isBlank()) {
            throw new IllegalArgumentException("Заголовок не может быть пустым");
        }
        LocalDate original = findOriginal(date);
        // если вхождение уже переносили, дата остаётся перенесённой, иначе - исходной
        changes.put(original, new OccurrenceChange(false, date, newTitle));
    }

    // ---------- вспомогательные методы ----------

    /** Находит исходную дату вхождения, которое сейчас стоит на {@code currentDate}. */
    private LocalDate findOriginal(LocalDate currentDate) throws CalendarException {
        // может быть, на эту дату что-то перенесли
        for (Map.Entry<LocalDate, OccurrenceChange> entry : changes.entrySet()) {
            OccurrenceChange change = entry.getValue();
            if (!change.removed() && change.date().equals(currentDate)) {
                return entry.getKey();
            }
        }
        // или это нетронутое вхождение по правилу
        boolean untouched = !changes.containsKey(currentDate);
        if (untouched && !generate(currentDate, currentDate).isEmpty()) {
            return currentDate;
        }
        throw new CalendarException(Reason.OCCURRENCE_NOT_FOUND,
                "В серии «" + title + "» нет вхождения на " + currentDate);
    }

    /**
     * Все даты, которые порождает правило с учётом ограничения, на интервале [from; to].
     * Всегда считаем с начала серии, потому что число повторений считается от начала.
     */
    private List<LocalDate> generate(LocalDate from, LocalDate to) {
        List<LocalDate> result = new ArrayList<>();
        int index = 0;
        Optional<LocalDate> next = rule.nextOnOrAfter(start, start);
        while (next.isPresent()) {
            LocalDate date = next.get();
            if (date.isAfter(to) || !limit.allows(index, date)) {
                break;
            }
            if (!date.isBefore(from)) {
                result.add(date);
            }
            index++;
            next = rule.nextOnOrAfter(start, date.plusDays(1));
        }
        return result;
    }

    /** Первая дата по правилу строго после {@code date}, к которой не применялись изменения. */
    private Optional<LocalDate> firstUntouchedAfter(LocalDate date) {
        int index = 0;
        Optional<LocalDate> next = rule.nextOnOrAfter(start, start);
        while (next.isPresent()) {
            LocalDate current = next.get();
            if (!limit.allows(index, current)) {
                break;
            }
            if (current.isAfter(date) && !changes.containsKey(current)) {
                return Optional.of(current);
            }
            index++;
            next = rule.nextOnOrAfter(start, current.plusDays(1));
        }
        return Optional.empty();
    }
}
