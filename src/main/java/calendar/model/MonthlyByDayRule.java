package calendar.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/**
 * Правило «каждое N-е число месяца».
 *
 * <p>Если в месяце нет такого числа (31-е в апреле, 30-е в феврале), этот месяц
 * пропускается — как в iCalendar (RFC 5545). Дата не сдвигается на последний день.
 */
public final class MonthlyByDayRule implements RecurrenceRule {

    private final int dayOfMonth;

    /**
     * Создаёт правило.
     *
     * @param dayOfMonth число месяца, от 1 до 31
     * @throws CalendarException с причиной {@link CalendarException.Reason#INVALID_RULE},
     *                           если число вне диапазона 1..31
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
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(from, "from");
        LocalDate begin = RecurrenceRule.later(anchor, from);
        YearMonth month = YearMonth.from(begin);
        // 31-е число встречается минимум раз в 2 месяца, 12 — с запасом
        for (int i = 0; i < 12; i++) {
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
    public boolean equals(Object o) {
        return o instanceof MonthlyByDayRule other && dayOfMonth == other.dayOfMonth;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(dayOfMonth);
    }

    @Override
    public String toString() {
        return "MonthlyByDayRule[" + dayOfMonth + "]";
    }
}
