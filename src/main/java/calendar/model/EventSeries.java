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
import java.util.function.Predicate;

/**
 * Серия повторяющихся событий: заголовок, дата начала, правило повторения и ограничение.
 *
 * <p>Поверх правила серия хранит исключения: отдельные вхождения можно удалить,
 * перенести на другую дату или переименовать, не затрагивая остальные.
 * Изменения привязаны к <em>исходной</em> дате вхождения, поэтому правило
 * продолжает работать как раньше.
 *
 * <p>Класс изменяем (исключения добавляются со временем), поэтому {@code equals}
 * и {@code hashCode} намеренно не переопределены: серия — сущность, различаемая
 * по {@link #id()}, а не по текущему содержимому. Равенство по изменяемым полям
 * сломало бы контракт для объектов в {@code HashSet}/{@code HashMap}.
 */
public final class EventSeries {

    private final EventId id;
    private final String title;
    private final LocalDate start;
    private final RecurrenceRule rule;
    private final SeriesLimit limit;
    /** Изменения вхождений: ключ — исходная дата по правилу. */
    private final Map<LocalDate, OccurrenceChange> changes = new TreeMap<>();

    /**
     * Создаёт серию.
     *
     * @param id    идентификатор
     * @param title непустой заголовок
     * @param start дата начала: вхождения раньше неё не бывает
     * @param rule  правило повторения
     * @param limit ограничение серии
     * @throws NullPointerException     если любой аргумент {@code null}
     * @throws IllegalArgumentException если заголовок пуст
     * @throws CalendarException        с причиной {@link Reason#INVALID_LIMIT},
     *                                  если конечная дата раньше даты начала
     */
    public EventSeries(EventId id, String title, LocalDate start,
                       RecurrenceRule rule, SeriesLimit limit) throws CalendarException {
        this.id = Objects.requireNonNull(id, "id");
        this.title = requireTitle(title);
        this.start = Objects.requireNonNull(start, "start");
        this.rule = Objects.requireNonNull(rule, "rule");
        this.limit = Objects.requireNonNull(limit, "limit");
        var lastDate = limit.lastDate();
        if (lastDate.isPresent() && lastDate.get().isBefore(start)) {
            throw new CalendarException(Reason.INVALID_LIMIT,
                    "Конечная дата " + DateText.of(lastDate.get()) + " раньше даты начала " + DateText.of(start));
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
     * Возвращает правило повторения (оно неизменяемо).
     *
     * @return правило
     */
    public RecurrenceRule rule() {
        return rule;
    }

    /**
     * Возвращает ограничение серии (оно неизменяемо).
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
     * @return даты вхождений по возрастанию; новый список, его можно менять
     * @throws NullPointerException     если любой аргумент {@code null}
     * @throws IllegalArgumentException если {@code from} позже {@code to}
     */
    public List<LocalDate> dates(LocalDate from, LocalDate to) {
        return occurrences(from, to).stream().map(Occurrence::date).toList();
    }

    /**
     * Разворачивает серию в список вхождений на интервале с учётом удалений,
     * переносов и переименований.
     *
     * @param from начало интервала, включительно
     * @param to   конец интервала, включительно
     * @return вхождения по возрастанию даты; новый список
     * @throws NullPointerException     если любой аргумент {@code null}
     * @throws IllegalArgumentException если {@code from} позже {@code to}
     */
    public List<Occurrence> occurrences(LocalDate from, LocalDate to) {
        requireInterval(from, to);
        List<Occurrence> result = new ArrayList<>();

        // 1. Нетронутые вхождения, порождённые правилом
        for (LocalDate date : generatedBetween(from, to)) {
            if (!changes.containsKey(date)) {
                result.add(new Occurrence(id, title, date, date));
            }
        }
        // 2. Изменённые вхождения: учитываем по новой дате (перенос мог вынести их на интервал)
        for (var entry : changes.entrySet()) {
            switch (entry.getValue()) {
                case OccurrenceChange.Removed removed -> { /* вхождения больше нет */ }
                case OccurrenceChange.Changed changed -> {
                    if (!changed.date().isBefore(from) && !changed.date().isAfter(to)) {
                        result.add(new Occurrence(id, titleOf(changed), changed.date(), entry.getKey()));
                    }
                }
            }
        }
        result.sort(Comparator.comparing(Occurrence::date));
        return result;
    }

    /**
     * Находит ближайшее вхождение строго после указанной даты (с учётом удалений и переносов).
     *
     * @param date дата, после которой ищем
     * @return дата следующего вхождения или пустое значение, если серия закончилась
     * @throws NullPointerException если {@code date == null}
     */
    public Optional<LocalDate> nextAfter(LocalDate date) {
        Objects.requireNonNull(date, "date");
        LocalDate best = null;

        for (var change : changes.values()) {
            if (change instanceof OccurrenceChange.Changed c && c.date().isAfter(date)
                    && (best == null || c.date().isBefore(best))) {
                best = c.date();
            }
        }
        LocalDate[] untouched = new LocalDate[1];
        forEachGeneratedFrom(date.plusDays(1), d -> {
            if (changes.containsKey(d)) {
                return true; // это вхождение удалено или перенесено — идём дальше
            }
            untouched[0] = d;
            return false;
        });
        if (untouched[0] != null && (best == null || untouched[0].isBefore(best))) {
            best = untouched[0];
        }
        return Optional.ofNullable(best);
    }

    /**
     * Удаляет одно вхождение; остальные не затрагиваются.
     *
     * @param date текущая дата удаляемого вхождения
     * @throws NullPointerException если {@code date == null}
     * @throws CalendarException    с причиной {@link Reason#OCCURRENCE_NOT_FOUND},
     *                              если на эту дату вхождения нет
     */
    public void removeOccurrence(LocalDate date) throws CalendarException {
        LocalDate original = locateOriginal(date);
        changes.put(original, new OccurrenceChange.Removed());
    }

    /**
     * Переносит одно вхождение на другую дату; остальные не затрагиваются.
     * Заголовок, заданный через {@link #renameOccurrence}, сохраняется.
     *
     * @param from текущая дата переносимого вхождения
     * @param to   новая дата
     * @throws NullPointerException если любой аргумент {@code null}
     * @throws CalendarException    с причиной {@link Reason#OCCURRENCE_NOT_FOUND},
     *                              если на дату {@code from} вхождения нет, либо с причиной
     *                              {@link Reason#DATE_OCCUPIED}, если на дату {@code to}
     *                              уже есть вхождение этой серии
     */
    public void moveOccurrence(LocalDate from, LocalDate to) throws CalendarException {
        Objects.requireNonNull(to, "to");
        LocalDate original = locateOriginal(from);
        if (!occurrences(to, to).isEmpty()) {
            throw new CalendarException(Reason.DATE_OCCUPIED,
                    "На " + DateText.of(to) + " уже есть вхождение серии «" + title + "»");
        }
        changes.put(original, new OccurrenceChange.Changed(to, currentCustomTitle(original)));
    }

    /**
     * Переопределяет заголовок одного вхождения.
     *
     * @param date     текущая дата вхождения
     * @param newTitle новый непустой заголовок
     * @throws NullPointerException     если любой аргумент {@code null}
     * @throws IllegalArgumentException если заголовок пуст
     * @throws CalendarException        с причиной {@link Reason#OCCURRENCE_NOT_FOUND},
     *                                  если на эту дату вхождения нет
     */
    public void renameOccurrence(LocalDate date, String newTitle) throws CalendarException {
        requireTitle(newTitle);
        LocalDate original = locateOriginal(date);
        changes.put(original, new OccurrenceChange.Changed(currentDate(original, date), newTitle));
    }

    // ---------- внутренняя кухня ----------

    private LocalDate locateOriginal(LocalDate currentDate) throws CalendarException {
        Objects.requireNonNull(currentDate, "date");
        for (var entry : changes.entrySet()) {
            if (entry.getValue() instanceof OccurrenceChange.Changed c && c.date().equals(currentDate)) {
                return entry.getKey();
            }
        }
        if (!changes.containsKey(currentDate) && !generatedBetween(currentDate, currentDate).isEmpty()) {
            return currentDate;
        }
        throw new CalendarException(Reason.OCCURRENCE_NOT_FOUND,
                "В серии «" + title + "» нет вхождения на " + DateText.of(currentDate));
    }

    private LocalDate currentDate(LocalDate original, LocalDate fallback) {
        return changes.get(original) instanceof OccurrenceChange.Changed c ? c.date() : fallback;
    }

    private String currentCustomTitle(LocalDate original) {
        return changes.get(original) instanceof OccurrenceChange.Changed c ? c.title() : null;
    }

    private String titleOf(OccurrenceChange.Changed changed) {
        return changed.title() != null ? changed.title() : title;
    }

    private List<LocalDate> generatedBetween(LocalDate from, LocalDate to) {
        List<LocalDate> dates = new ArrayList<>();
        forEachGeneratedFrom(from, d -> {
            if (d.isAfter(to)) {
                return false;
            }
            dates.add(d);
            return true;
        });
        return dates;
    }

    /**
     * Обходит даты, порождённые правилом и укладывающиеся в ограничение, начиная с {@code from},
     * пока посетитель возвращает {@code true}.
     */
    private void forEachGeneratedFrom(LocalDate from, Predicate<LocalDate> visitor) {
        int index = 0;
        // Если число повторений ограничено, нужно считать с самого начала серии;
        // иначе можно сразу перепрыгнуть к началу интервала.
        LocalDate searchFrom = limit.count().isPresent() ? start : from;
        Optional<LocalDate> next = rule.nextOnOrAfter(start, searchFrom);
        while (next.isPresent()) {
            LocalDate date = next.get();
            if (!limit.allows(index, date)) {
                return;
            }
            index++;
            if (!date.isBefore(from) && !visitor.test(date)) {
                return;
            }
            next = rule.nextOnOrAfter(start, date.plusDays(1));
        }
    }

    private static void requireInterval(LocalDate from, LocalDate to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Начало интервала " + DateText.of(from) + " позже конца " + DateText.of(to));
        }
    }

    private static String requireTitle(String title) {
        Objects.requireNonNull(title, "title");
        if (title.isBlank()) {
            throw new IllegalArgumentException("Заголовок не может быть пустым");
        }
        return title;
    }
}
