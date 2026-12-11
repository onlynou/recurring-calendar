package calendar.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Формирует русскоязычное описание правила повторения.
 *
 * <p>Использует {@code switch} с сопоставлением с образцом по закрытой иерархии
 * {@link RecurrenceRule}: ветки {@code default} нет, и если добавить новую
 * реализацию правила, код перестанет компилироваться, пока описание не будет дописано.
 */
public final class RuleDescriber {

    private static final Locale RU = Locale.forLanguageTag("ru");

    private RuleDescriber() {
    }

    /**
     * Описывает правило.
     *
     * @param rule правило
     * @return короткое описание, например «каждые 3 дн.» или «ежемесячно: вторник (2-й в месяце)»
     * @throws NullPointerException если {@code rule == null}
     */
    public static String describe(RecurrenceRule rule) {
        return switch (rule) {
            case EveryNDaysRule r -> r.interval() == 1
                    ? "ежедневно"
                    : "каждые " + r.interval() + " дн.";
            case WeeklyRule r -> "еженедельно: " + r.days().stream()
                    .sorted(Comparator.naturalOrder())
                    .map(RuleDescriber::shortName)
                    .collect(Collectors.joining(", "));
            case MonthlyByDayRule r -> "ежемесячно, " + r.dayOfMonth() + "-го числа";
            case MonthlyByWeekdayRule r -> "ежемесячно: " + shortName(r.weekday())
                    + " (" + r.ordinal().label() + ")";
            case YearlyRule r -> "ежегодно, "
                    + LocalDate.of(2000, r.month(), r.day()).format(
                            java.time.format.DateTimeFormatter.ofPattern("d MMMM", RU));
        };
    }

    private static String shortName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, RU);
    }
}
