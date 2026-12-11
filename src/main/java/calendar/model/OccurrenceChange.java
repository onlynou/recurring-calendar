package calendar.model;

import java.time.LocalDate;

/**
 * Изменение одного вхождения серии.
 *
 * @param removed {@code true}, если вхождение удалено
 * @param date    новая дата вхождения (совпадает с исходной, если его только переименовали)
 * @param title   новый заголовок или {@code null}, если остался заголовок серии
 */
record OccurrenceChange(boolean removed, LocalDate date, String title) {
}
