package calendar.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Правило «каждое N-е число месяца».
 *
 * <p>Если в месяце нет такого числа (31-е в апреле, 30-е в феврале),
 * этот месяц пропускается.
 */
public final class MonthlyByDayRule implements RecurrenceRule {

    private final int dayOfMonth;

    /**
     * Создаёт правило.
     *
     * @param dayOfMonth число месяца от 1 до 31
     * @throws CalendarException если число вне диапазона
     */
    public MonthlyByDayRule(int dayOfMonth) throws CalendarException {
        if (dayOfMonth < 1 || dayOfMonth > 31) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "Число месяца должно быть от 1 до 31, получено: " + dayOfMonth);
        }
        this.dayOfMonth = dayOfMonth;
    }

    /**
     * Возвращает число месяца.
     *
     * @return число от 1 до 31
     */
    public int dayOfMonth() {
        return dayOfMonth;
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
        YearMonth month = YearMonth.from(begin);
        for (int i = 0; i < 12; i++) { // подходящий месяц найдётся максимум через 2-3
            if (dayOfMonth <= month.lengthOfMonth()) {
                LocalDate candidate = month.atDay(dayOfMonth);
                if (!candidate.isBefore(begin)) {
                    return Optional.of(candidate);
                }
            }
            month = month.plusMonths(1);
        }
        return Optional.empty();
    }

    @Override
    public String describe() {
        return "ежемесячно, " + dayOfMonth + "-го числа";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MonthlyByDayRule)) {
            return false;
        }
        MonthlyByDayRule other = (MonthlyByDayRule) o;
        return dayOfMonth == other.dayOfMonth;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(dayOfMonth);
    }
}
