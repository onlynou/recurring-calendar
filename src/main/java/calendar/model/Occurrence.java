package calendar.model;

import java.time.LocalDate;

/**
 * Конкретное вхождение серии на календаре — неизменяемое значение.
 *
 * @param seriesId     идентификатор серии
 * @param title        заголовок (может отличаться от заголовка серии, если вхождение переименовано)
 * @param date         фактическая дата вхождения
 * @param originalDate дата, на которую вхождение изначально выпадало по правилу
 */
public record Occurrence(EventId seriesId, String title, LocalDate date, LocalDate originalDate) {

    /**
     * Показывает, перенесено ли вхождение с исходной даты.
     *
     * @return {@code true}, если {@code date} не совпадает с {@code originalDate}
     */
    public boolean isMoved() {
        return !date.equals(originalDate);
    }
}
