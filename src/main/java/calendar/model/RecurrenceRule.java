package calendar.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Правило повторения события.
 *
 * <p>Правило отвечает только на вопрос «какие даты подходят под шаблон».
 * Удаления, переносы и ограничения по числу повторений хранит {@link EventSeries}.
 */
public interface RecurrenceRule {

    /**
     * Ищет ближайшую дату правила, которая не раньше {@code from} и не раньше {@code anchor}.
     *
     * @param anchor дата начала серии; раньше неё дат не бывает
     * @param from   с какой даты (включительно) искать
     * @return ближайшая дата или пустой результат, если её нет
     */
    Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from);

    /**
     * Возвращает описание правила для вывода пользователю.
     *
     * @return текст вроде «каждые 3 дн.»
     */
    String describe();
}
