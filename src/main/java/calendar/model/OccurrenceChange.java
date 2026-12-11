package calendar.model;

import java.time.LocalDate;

/**
 * Изменение отдельного вхождения серии. Закрытая иерархия из двух вариантов:
 * вхождение удалено либо изменено (перенесено и/или переименовано).
 */
sealed interface OccurrenceChange {

    /** Вхождение удалено из серии. */
    record Removed() implements OccurrenceChange {
    }

    /**
     * Вхождение изменено.
     *
     * @param date  фактическая дата (равна исходной, если вхождение только переименовано)
     * @param title новый заголовок или {@code null}, если используется заголовок серии
     */
    record Changed(LocalDate date, String title) implements OccurrenceChange {
    }
}
