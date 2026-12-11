package calendar.model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Ограничение серии: без ограничения, не более N повторений или до конечной даты (включительно).
 *
 * <p>Экземпляры создаются фабричными методами; конструктор закрыт.
 */
public final class SeriesLimit {

    private static final SeriesLimit UNLIMITED = new SeriesLimit(0, null);

    private final int maxCount; // 0 — не ограничено
    private final LocalDate until; // null — не ограничено

    private SeriesLimit(int maxCount, LocalDate until) {
        this.maxCount = maxCount;
        this.until = until;
    }

    /**
     * Серия без ограничений.
     *
     * @return ограничение «нет»
     */
    public static SeriesLimit unlimited() {
        return UNLIMITED;
    }

    /**
     * Ограничение числом повторений. Считаются все вхождения, порождённые правилом,
     * включая позже удалённые или перенесённые (как COUNT в iCalendar).
     *
     * @param count число повторений, не меньше 1
     * @return ограничение
     * @throws CalendarException с причиной {@link CalendarException.Reason#INVALID_LIMIT},
     *                           если {@code count < 1}
     */
    public static SeriesLimit maxCount(int count) throws CalendarException {
        if (count < 1) {
            throw new CalendarException(CalendarException.Reason.INVALID_LIMIT,
                    "Число повторений должно быть не меньше 1, получено: " + count);
        }
        return new SeriesLimit(count, null);
    }

    /**
     * Ограничение конечной датой: вхождения позже неё не создаются, сама дата допустима.
     *
     * @param lastDate последняя допустимая дата
     * @return ограничение
     * @throws NullPointerException если {@code lastDate == null}
     */
    public static SeriesLimit until(LocalDate lastDate) {
        return new SeriesLimit(0, Objects.requireNonNull(lastDate, "lastDate"));
    }

    /**
     * Возвращает максимальное число повторений.
     *
     * @return число или пустое значение, если не задано
     */
    public OptionalInt count() {
        return maxCount == 0 ? OptionalInt.empty() : OptionalInt.of(maxCount);
    }

    /**
     * Возвращает конечную дату.
     *
     * @return дата или пустое значение, если не задана
     */
    public Optional<LocalDate> lastDate() {
        return Optional.ofNullable(until);
    }

    /**
     * Проверяет, укладывается ли вхождение в ограничение.
     *
     * @param index порядковый номер вхождения, считая с нуля
     * @param date  дата вхождения
     * @return {@code true}, если вхождение разрешено
     */
    boolean allows(int index, LocalDate date) {
        boolean countOk = maxCount == 0 || index < maxCount;
        boolean dateOk = until == null || !date.isAfter(until);
        return countOk && dateOk;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SeriesLimit other
                && maxCount == other.maxCount && Objects.equals(until, other.until);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxCount, until);
    }

    @Override
    public String toString() {
        if (maxCount > 0) {
            return "не более " + maxCount + " раз";
        }
        return until != null ? "до " + DateText.of(until) : "без ограничения";
    }
}
