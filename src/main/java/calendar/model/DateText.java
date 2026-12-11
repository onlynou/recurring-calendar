package calendar.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Единый формат дат в сообщениях об ошибках: {@code дд.мм.гггг}. */
final class DateText {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private DateText() {
    }

    /**
     * Форматирует дату.
     *
     * @param date дата
     * @return строка вида {@code 09.02.2027}
     */
    static String of(LocalDate date) {
        return FORMAT.format(date);
    }
}
