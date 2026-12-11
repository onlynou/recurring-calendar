package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Правило «N-й день недели месяца», например «второй вторник». */
public final class MonthlyByWeekdayRule implements RecurrenceRule {

    private final WeekOrdinal ordinal;
    private final DayOfWeek weekday;

    /**
     * Создаёт правило.
     *
     * @param ordinal порядковый номер дня недели в месяце
     * @param weekday день недели
     */
    public MonthlyByWeekdayRule(WeekOrdinal ordinal, DayOfWeek weekday) {
        this.ordinal = Objects.requireNonNull(ordinal);
        this.weekday = Objects.requireNonNull(weekday);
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
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
        YearMonth month = YearMonth.from(begin);
        for (int i = 0; i < 2; i++) { // если в этом месяце дата уже прошла - берём следующий
            LocalDate candidate = ordinal.resolve(month, weekday);
            if (!candidate.isBefore(begin)) {
                return Optional.of(candidate);
            }
            month = month.plusMonths(1);
        }
        return Optional.empty();
    }

    @Override
    public String describe() {
        String day = weekday.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("ru"));
        return "ежемесячно: " + day + " (" + ordinal.label() + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MonthlyByWeekdayRule)) {
            return false;
        }
        MonthlyByWeekdayRule other = (MonthlyByWeekdayRule) o;
        return ordinal == other.ordinal && weekday == other.weekday;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ordinal, weekday);
    }
}
