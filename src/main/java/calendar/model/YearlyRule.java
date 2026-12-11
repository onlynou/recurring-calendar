package calendar.model;

import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class YearlyRule implements RecurrenceRule {
    private final Month month;
    private final int day;

    public YearlyRule(Month month, int day) throws CalendarException {
        Objects.requireNonNull(month);
        if (day < 1 || day > month.maxLength()) {
            throw new CalendarException(CalendarException.Reason.INVALID_RULE,
                    "В месяце " + month + " нет числа " + day);
        }
        this.month = month;
        this.day = day;
    }

    public Month month() {
        return month;
    }

    public int day() {
        return day;
    }

    @Override
    public Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from) {
        LocalDate begin = from.isAfter(anchor) ? from : anchor;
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
