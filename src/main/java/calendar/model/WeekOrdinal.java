package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

/**
 * Порядковый номер дня недели внутри месяца: «первый», «второй», …, «последний».
 *
 * <p>Перечисление с полями и телом константы: у каждой константы есть номер и
 * подпись, а {@link #LAST} переопределяет алгоритм поиска даты.
 */
public enum WeekOrdinal {
    /** Первый такой день недели в месяце. */
    FIRST(1, "1-й в месяце"),
    /** Второй такой день недели в месяце. */
    SECOND(2, "2-й в месяце"),
    /** Третий такой день недели в месяце. */
    THIRD(3, "3-й в месяце"),
    /** Четвёртый такой день недели в месяце. */
    FOURTH(4, "4-й в месяце"),
    /** Последний такой день недели в месяце (четвёртый или пятый). */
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

    /**
     * Возвращает номер (1–4) либо {@code -1} для «последнего».
     *
     * @return порядковый номер
     */
    public int number() {
        return number;
    }

    /**
     * Возвращает подпись для вывода пользователю.
     *
     * @return подпись, например «2-й в месяце»
     */
    public String label() {
        return label;
    }

    /**
     * Находит дату нужного дня недели в указанном месяце.
     *
     * @param month месяц
     * @param day   день недели
     * @return дата, всегда существует (в каждом месяце есть минимум 4 одинаковых дня недели)
     */
    public LocalDate resolve(YearMonth month, DayOfWeek day) {
        return month.atDay(1).with(TemporalAdjusters.dayOfWeekInMonth(number, day));
    }
}
