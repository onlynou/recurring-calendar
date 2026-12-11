package calendar.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Правило повторения события.
 *
 * <p>Закрытая (sealed) иерархия: набор реализаций известен заранее, поэтому
 * {@code switch} по правилу проверяется компилятором на полноту
 * (см. {@link RuleDescriber}). Все реализации неизменяемы.
 *
 * <p>Правило не знает ни об исключениях из серии, ни об ограничениях по числу
 * повторений — оно лишь отвечает на вопрос «какие даты подходят под шаблон».
 * Остальным занимается {@link EventSeries}.
 */
public sealed interface RecurrenceRule
        permits EveryNDaysRule, WeeklyRule, MonthlyByDayRule, MonthlyByWeekdayRule, YearlyRule {

    /**
     * Полиморфный метод: ищет ближайшую дату правила, не раньше {@code from}
     * и не раньше {@code anchor}.
     *
     * @param anchor дата начала серии; правило не порождает дат раньше неё
     *               (для {@link EveryNDaysRule} от неё также ведётся отсчёт шага)
     * @param from   дата, начиная с которой (включительно) ищем
     * @return ближайшая подходящая дата или пустой результат, если её нет
     *         (например, 29 февраля для года вне окна поиска)
     * @throws NullPointerException если любой аргумент {@code null}
     */
    Optional<LocalDate> nextOnOrAfter(LocalDate anchor, LocalDate from);

    /**
     * Проверяет, подпадает ли дата под правило при данной дате начала серии.
     *
     * @param anchor дата начала серии
     * @param date   проверяемая дата
     * @return {@code true}, если дата порождается правилом
     * @throws NullPointerException если любой аргумент {@code null}
     */
    default boolean matches(LocalDate anchor, LocalDate date) {
        return nextOnOrAfter(anchor, date).filter(date::equals).isPresent();
    }

    /**
     * Возвращает позднюю из двух дат — общий шаг нормализации начала поиска.
     *
     * @param a первая дата
     * @param b вторая дата
     * @return {@code max(a, b)}
     */
    static LocalDate later(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }
}
