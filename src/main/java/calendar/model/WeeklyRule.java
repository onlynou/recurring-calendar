package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Правило «по указанным дням недели». */
public final class WeeklyRule implements RecurrenceRule {

    private final Set<DayOfWeek> days;

    /**
     * Создаёт правило. Переданная коллекция копируется.
     *
     * @param days дни недели, не пустая коллекция
     * @throws CalendarException если коллекция пуста
     */
    public WeeklyRule(Collection<DayOfWeek> days) throws CalendarException {
        if (days.isEmpty()) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "Нужно указать хотя бы один день недели");
        }
        this.days = EnumSet.copyOf(days);
    }

    /**
     * Возвращает дни недели.
     *
     * @return копия набора
     */
    public Set<DayOfWeek> days() {
        return EnumSet.copyOf(days);
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
        for (int i = 0; i < 7; i++) {
            LocalDate candidate = begin.plusDays(i);
            if (days.contains(candidate.getDayOfWeek())) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    @Override
    public String describe() {
        StringBuilder text = new StringBuilder("еженедельно:");
        Locale ru = Locale.forLanguageTag("ru");
        for (DayOfWeek day : days) { // EnumSet отдаёт дни по порядку пн..вс
            text.append(" ").append(day.getDisplayName(TextStyle.SHORT, ru));
        }
        return text.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WeeklyRule)) {
            return false;
        }
        WeeklyRule other = (WeeklyRule) o;
        return days.equals(other.days);
    }

    @Override
    public int hashCode() {
        return days.hashCode();
    }
}
