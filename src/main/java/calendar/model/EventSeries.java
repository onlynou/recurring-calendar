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

public final class EventSeries {
    private final EventId id;
    private final String title;
    private final LocalDate start;
    private final RecurrenceRule rule;
    private final SeriesLimit limit;
    private final Map<LocalDate, OccurrenceChange> changes = new TreeMap<>();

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

    public EventId id() {
        return id;
    }

    public String title() {
        return title;
    }

    public LocalDate start() {
        return start;
    }

    public RecurrenceRule rule() {
        return rule;
    }

    public SeriesLimit limit() {
        return limit;
    }

    public List<LocalDate> dates(LocalDate from, LocalDate to) {
        List<LocalDate> result = new ArrayList<>();
        for (Occurrence occurrence : occurrences(from, to)) {
            result.add(occurrence.date());
        }
        return result;
    }

    public List<Occurrence> occurrences(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Начало интервала " + from + " позже конца " + to);
        }
        List<Occurrence> result = new ArrayList<>();

        for (LocalDate date : generate(from, to)) {
            if (!changes.containsKey(date)) {
                result.add(new Occurrence(id, title, date, date));
            }
        }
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

    public Optional<LocalDate> nextAfter(LocalDate date) {
        LocalDate best = null;

        for (OccurrenceChange change : changes.values()) {
            if (!change.removed() && change.date().isAfter(date)) {
                if (best == null || change.date().isBefore(best)) {
                    best = change.date();
                }
            }
        }
        Optional<LocalDate> untouched = firstUntouchedAfter(date);
        if (untouched.isPresent()) {
            if (best == null || untouched.get().isBefore(best)) {
                best = untouched.get();
            }
        }
        return Optional.ofNullable(best);
    }

    public void removeOccurrence(LocalDate date) throws CalendarException {
        LocalDate original = findOriginal(date);
        changes.put(original, new OccurrenceChange(true, null, null));
    }

    public void moveOccurrence(LocalDate from, LocalDate to) throws CalendarException {
        LocalDate original = findOriginal(from);
        if (!occurrences(to, to).isEmpty()) {
            throw new CalendarException(Reason.DATE_OCCUPIED,
                    "На " + to + " уже есть вхождение серии «" + title + "»");
        }
        OccurrenceChange old = changes.get(original);
        String customTitle = old == null ? null : old.title();
        changes.put(original, new OccurrenceChange(false, to, customTitle));
    }

    public void renameOccurrence(LocalDate date, String newTitle) throws CalendarException {
        if (newTitle == null || newTitle.isBlank()) {
            throw new IllegalArgumentException("Заголовок не может быть пустым");
        }
        LocalDate original = findOriginal(date);
        changes.put(original, new OccurrenceChange(false, date, newTitle));
    }

    private LocalDate findOriginal(LocalDate currentDate) throws CalendarException {
        for (Map.Entry<LocalDate, OccurrenceChange> entry : changes.entrySet()) {
            OccurrenceChange change = entry.getValue();
            if (!change.removed() && change.date().equals(currentDate)) {
                return entry.getKey();
            }
        }
        boolean untouched = !changes.containsKey(currentDate);
        if (untouched && !generate(currentDate, currentDate).isEmpty()) {
            return currentDate;
        }
        throw new CalendarException(Reason.OCCURRENCE_NOT_FOUND,
                "В серии «" + title + "» нет вхождения на " + currentDate);
    }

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
