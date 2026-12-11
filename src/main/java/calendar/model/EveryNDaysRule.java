package calendar.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/** Правило «каждые N дней», отсчёт от даты начала серии. */
public final class EveryNDaysRule implements RecurrenceRule {

    private final int interval;

    /**
     * Создаёт правило.
     *
     * @param interval шаг в днях, не меньше 1
     * @throws CalendarException с причиной {@link CalendarException.Reason#INVALID_RULE},
     *                           если шаг меньше 1
     */
    public EveryNDaysRule(int interval) throws CalendarException {
        if (interval < 1) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "Шаг повторения должен быть не меньше 1 дня, получено: " + interval);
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
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(from, "from");
        LocalDate begin = RecurrenceRule.later(anchor, from);
        long gap = ChronoUnit.DAYS.between(anchor, begin);
        long steps = (gap + interval - 1) / interval; // округление вверх
        return Optional.of(anchor.plusDays(steps * interval));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EveryNDaysRule other && interval == other.interval;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(interval);
    }

    @Override
    public String toString() {
        return "EveryNDaysRule[" + interval + "]";
    }
}
