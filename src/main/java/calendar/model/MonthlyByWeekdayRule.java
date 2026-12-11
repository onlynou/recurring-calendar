package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/** Правило «N-й день недели месяца», например «второй вторник» или «последняя пятница». */
public final class MonthlyByWeekdayRule implements RecurrenceRule {

    private final WeekOrdinal ordinal;
    private final DayOfWeek weekday;

    /**
     * Создаёт правило.
     *
     * @param ordinal порядковый номер дня недели в месяце
     * @param weekday день недели
     * @throws NullPointerException если любой аргумент {@code null}
     */
    public MonthlyByWeekdayRule(WeekOrdinal ordinal, DayOfWeek weekday) {
        this.ordinal = Objects.requireNonNull(ordinal, "ordinal");
        this.weekday = Objects.requireNonNull(weekday, "weekday");
    }

    /**
     * Возвращает порядковый номер.
     *
     * @return номер дня недели в месяце
     */
    public WeekOrdinal ordinal() {
        return ordinal;
    }

    /**
     * Возвращает день недели.
     *
     * @return день недели
     */
    public DayOfWeek weekday() {
        return weekday;
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(from, "from");
        LocalDate begin = RecurrenceRule.later(anchor, from);
        YearMonth month = YearMonth.from(begin);
        for (int i = 0; i < 2; i++) { // если в текущем месяце дата уже прошла — следующий
            LocalDate candidate = ordinal.resolve(month, weekday);
            if (!candidate.isBefore(begin)) {
                return Optional.of(candidate);
            }
            month = month.plusMonths(1);
        }
        return Optional.empty(); // недостижимо
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MonthlyByWeekdayRule other
                && ordinal == other.ordinal && weekday == other.weekday;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ordinal, weekday);
    }

    @Override
    public String toString() {
        return "MonthlyByWeekdayRule[" + ordinal + ", " + weekday + "]";
    }
}
