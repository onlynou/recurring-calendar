package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Правило «по указанным дням недели» (каждую неделю). */
public final class WeeklyRule implements RecurrenceRule {

    private final Set<DayOfWeek> days;

    /**
     * Создаёт правило. Переданная коллекция копируется.
     *
     * @param days дни недели, не пустая коллекция
     * @throws NullPointerException если {@code days == null}
     * @throws CalendarException    с причиной {@link CalendarException.Reason#INVALID_RULE},
     *                              если коллекция пуста
     */
    public WeeklyRule(Collection<DayOfWeek> days) throws CalendarException {
        Objects.requireNonNull(days, "days");
        if (days.isEmpty()) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "Нужно указать хотя бы один день недели");
        }
        this.days = EnumSet.copyOf(days);
    }

    /**
     * Возвращает дни недели.
     *
     * @return копия набора; изменение копии правило не затрагивает
     */
    public Set<DayOfWeek> days() {
        return EnumSet.copyOf(days);
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(from, "from");
        LocalDate begin = RecurrenceRule.later(anchor, from);
        for (int shift = 0; shift < 7; shift++) {
            LocalDate candidate = begin.plusDays(shift);
            if (days.contains(candidate.getDayOfWeek())) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty(); // недостижимо: набор не пуст
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof WeeklyRule other && days.equals(other.days);
    }

    @Override
    public int hashCode() {
        return days.hashCode();
    }

    @Override
    public String toString() {
        return "WeeklyRule" + days;
    }
}
