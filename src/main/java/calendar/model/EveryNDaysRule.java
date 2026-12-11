package calendar.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** Правило «каждые N дней», отсчёт от даты начала серии. */
public final class EveryNDaysRule implements RecurrenceRule {

    private final int interval;

    /**
     * Создаёт правило.
     *
     * @param interval шаг в днях, не меньше 1
     * @throws CalendarException если шаг меньше 1
     */
    public EveryNDaysRule(int interval) throws CalendarException {
        if (interval < 1) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "Шаг должен быть не меньше 1, получено: " + interval);
        }
        this.interval = interval;
    }

    /**
     * Возвращает шаг.
     *
     * @return шаг в днях
     */
    public int interval() {
        return interval;
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
        long days = ChronoUnit.DAYS.between(anchor, begin);
        long steps = (days + interval - 1) / interval; // округляем вверх
        return Optional.of(anchor.plusDays(steps * interval));
    }

    @Override
    public String describe() {
        if (interval == 1) {
            return "ежедневно";
        }
        return "каждые " + interval + " дн.";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EveryNDaysRule)) {
            return false;
        }
        EveryNDaysRule other = (EveryNDaysRule) o;
        return interval == other.interval;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(interval);
    }
}
