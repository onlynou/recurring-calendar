package calendar.model;

import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.util.Objects;
import java.util.Optional;

/**
 * Правило «ежегодно в заданный день и месяц».
 *
 * <p>29 февраля допустимо: в невисокосные годы вхождение пропускается.
 */
public final class YearlyRule implements RecurrenceRule {

    private final Month month;
    private final int day;

    /**
     * Создаёт правило.
     *
     * @param month месяц
     * @param day   число месяца; не больше максимальной длины месяца
     *              (для февраля — до 29 включительно)
     * @throws NullPointerException если {@code month == null}
     * @throws CalendarException    с причиной {@link CalendarException.Reason#INVALID_RULE},
     *                              если такого числа в месяце не бывает ни в каком году
     */
    public YearlyRule(Month month, int day) throws CalendarException {
        Objects.requireNonNull(month, "month");
        if (day < 1 || day > month.maxLength()) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "В месяце " + month + " нет числа " + day);
        }
        this.month = month;
        this.day = day;
    }

    /**
     * Возвращает месяц.
     *
     * @return месяц
     */
    public Month month() {
        return month;
    }

    /**
     * Возвращает число месяца.
     *
     * @return число месяца
     */
    public int day() {
        return day;
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        Objects.requireNonNull(anchor, "anchor");
        Objects.requireNonNull(from, "from");
        LocalDate begin = RecurrenceRule.later(anchor, from);
        // Максимальный разрыв между 29 февраля — 8 лет (2096 -> 2104), берём с запасом
        for (int year = begin.getYear(); year <= begin.getYear() + 9; year++) {
            boolean exists = day <= month.length(Year.isLeap(year));
            if (exists) {
                LocalDate candidate = LocalDate.of(year, month, day);
                if (!candidate.isBefore(begin)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof YearlyRule other && month == other.month && day == other.day;
    }

    @Override
    public int hashCode() {
        return Objects.hash(month, day);
    }

    @Override
    public String toString() {
        return "YearlyRule[" + month + " " + day + "]";
    }
}
