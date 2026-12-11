package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

public enum WeekOrdinal {
    FIRST(1, "1-й в месяце"),

    SECOND(2, "2-й в месяце"),

    THIRD(3, "3-й в месяце"),

    FOURTH(4, "4-й в месяце"),

    LAST(-1, "последний в месяце") {
        @Override
        public LocalDate resolve(YearMonth month, DayOfWeek day) {
            return month.atDay(1).with(TemporalAdjusters.lastInMonth(day));
        }
    };

    private final int number;
    private final String label;

    WeekOrdinal(int number, String label) {
        this.number = number;
        this.label = label;
    }

    public int number() {
        return number;
    }

    public String label() {
        return label;
    }

    public LocalDate resolve(YearMonth month, DayOfWeek day) {
        return month.atDay(1).with(TemporalAdjusters.dayOfWeekInMonth(number, day));
    }
}
