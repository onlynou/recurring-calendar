package calendar.model;

import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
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
     * @param day   число месяца (для февраля - до 29 включительно)
     * @throws CalendarException если такого числа в месяце не бывает
     */
    public YearlyRule(Month month, int day) throws CalendarException {
        Objects.requireNonNull(month);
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
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
        // между двумя 29 февраля бывает до 8 лет (2096 -> 2104), поэтому смотрим с запасом
        for (int year = begin.getYear(); year <= begin.getYear() + 9; year++) {
            if (day <= month.length(Year.isLeap(year))) {
                LocalDate candidate = LocalDate.of(year, month, day);
                if (!candidate.isBefore(begin)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public String describe() {
        // 2000 - високосный год, поэтому 29 февраля тоже форматируется
        LocalDate sample = LocalDate.of(2000, month, day);
        return "ежегодно, " + sample.format(DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru")));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof YearlyRule)) {
            return false;
        }
        YearlyRule other = (YearlyRule) o;
        return month == other.month && day == other.day;
    }

    @Override
    public int hashCode() {
        return Objects.hash(month, day);
    }
}
