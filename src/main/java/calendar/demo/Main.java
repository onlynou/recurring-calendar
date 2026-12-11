package calendar.demo;

import calendar.model.CalendarException;
import calendar.model.EveryNDaysRule;
import calendar.model.EventCalendar;
import calendar.model.EventId;
import calendar.model.EventSeries;
import calendar.model.MonthlyByDayRule;
import calendar.model.MonthlyByWeekdayRule;
import calendar.model.Occurrence;
import calendar.model.RecurrenceRule;
import calendar.model.RuleDescriber;
import calendar.model.SeriesLimit;
import calendar.model.WeekOrdinal;
import calendar.model.WeeklyRule;
import calendar.model.YearlyRule;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/**
 * Консольная демонстрация: наполняет календарь 31 серией и последовательно
 * показывает каждую операцию базового уровня.
 */
public final class Main {

    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy (EE)", RU);

    private static final LocalDate JAN_1 = LocalDate.of(2027, 1, 1);

    private Main() {
    }

    /**
     * Точка входа.
     *
     * @param args не используются
     */
    public static void main(String[] args) {
        // чтобы кириллица одинаково выводилась в любой консоли
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        try {
            EventCalendar calendar = buildCalendar();
            showCatalog(calendar);
            showExpansion(calendar);
            showLimits(calendar);
            showRemoveMoveRename(calendar);
            showNextAfter(calendar);
            showErrorHandling(calendar);
            showAgenda(calendar);
        } catch (CalendarException e) {
            // ошибка в самих демо-данных — сообщаем и завершаем с кодом ошибки
            System.err.println("Не удалось подготовить демонстрацию [" + e.reason() + "]: " + e.getMessage());
            System.exit(1);
        }
    }

    // ---------- наполнение ----------

    private static EventSeries series(String id, String title, LocalDate start,
                                      RecurrenceRule rule, SeriesLimit limit) throws CalendarException {
        return new EventSeries(new EventId(id), title, start, rule, limit);
    }

    private static EventCalendar buildCalendar() throws CalendarException {
        var none = SeriesLimit.unlimited();
        var workdays = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
        var list = List.of(
                // каждые N дней
                series("watering", "Полив цветов", LocalDate.of(2027, 1, 2), new EveryNDaysRule(3), none),
                series("exercise", "Зарядка", JAN_1, new EveryNDaysRule(1), none),
                series("bedding", "Смена белья", LocalDate.of(2027, 1, 9), new EveryNDaysRule(14), none),
                series("backup", "Бэкап сервера", JAN_1, new EveryNDaysRule(2), SeriesLimit.maxCount(10)),
                series("lab", "Сдача лабораторной", LocalDate.of(2027, 1, 11), new EveryNDaysRule(10),
                        SeriesLimit.until(LocalDate.of(2027, 3, 31))),
                series("sprint", "Спринт-ревью", LocalDate.of(2027, 1, 15), new EveryNDaysRule(14),
                        SeriesLimit.maxCount(6)),
                series("dentist", "Осмотр у стоматолога", LocalDate.of(2027, 2, 1), new EveryNDaysRule(180),
                        SeriesLimit.maxCount(3)),
                // по дням недели
                series("standup", "Планёрка", LocalDate.of(2027, 1, 4), new WeeklyRule(workdays), none),
                series("gym", "Спортзал", LocalDate.of(2027, 1, 4),
                        new WeeklyRule(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)), none),
                series("yoga", "Йога", LocalDate.of(2027, 1, 3), new WeeklyRule(EnumSet.of(DayOfWeek.SUNDAY)), none),
                series("english", "Английский", LocalDate.of(2027, 1, 4),
                        new WeeklyRule(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), none),
                series("java", "Лекция по Java", LocalDate.of(2027, 1, 8),
                        new WeeklyRule(EnumSet.of(DayOfWeek.FRIDAY)), none),
                series("parents", "Звонок родителям", JAN_1,
                        new WeeklyRule(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)), none),
                series("cleaning", "Уборка", LocalDate.of(2027, 1, 2),
                        new WeeklyRule(EnumSet.of(DayOfWeek.SATURDAY)), SeriesLimit.maxCount(8)),
                // каждое N-е число месяца
                series("subscription", "Оплата подписки", JAN_1, new MonthlyByDayRule(5), none),
                series("meters", "Показания счётчиков", JAN_1, new MonthlyByDayRule(25), none),
                series("salary", "Зарплата", JAN_1, new MonthlyByDayRule(15), none),
                series("advance", "Аванс", JAN_1, new MonthlyByDayRule(30), none),
                series("report", "Месячный отчёт", JAN_1, new MonthlyByDayRule(31), none),
                series("rent", "Аренда", JAN_1, new MonthlyByDayRule(1), none),
                // N-й день недели месяца
                series("retro", "Ретро команды", JAN_1,
                        new MonthlyByWeekdayRule(WeekOrdinal.SECOND, DayOfWeek.TUESDAY), none),
                series("planning", "Планирование", JAN_1,
                        new MonthlyByWeekdayRule(WeekOrdinal.FIRST, DayOfWeek.MONDAY), none),
                series("demo", "Демо для заказчика", JAN_1,
                        new MonthlyByWeekdayRule(WeekOrdinal.LAST, DayOfWeek.FRIDAY), none),
                series("bookclub", "Книжный клуб", JAN_1,
                        new MonthlyByWeekdayRule(WeekOrdinal.THIRD, DayOfWeek.THURSDAY), none),
                series("duty", "Дежурство", JAN_1,
                        new MonthlyByWeekdayRule(WeekOrdinal.FOURTH, DayOfWeek.WEDNESDAY), none),
                // ежегодно
                series("birthday", "День рождения Ани", JAN_1, new YearlyRule(Month.MARCH, 12), none),
                series("leap", "Праздник високосного дня", JAN_1, new YearlyRule(Month.FEBRUARY, 29), none),
                series("newyear", "Новый год", JAN_1, new YearlyRule(Month.JANUARY, 1), none),
                series("tax", "Налоговая декларация", JAN_1, new YearlyRule(Month.APRIL, 30), none),
                series("alumni", "Встреча выпускников", JAN_1, new YearlyRule(Month.JUNE, 15), none),
                series("anniv", "Годовщина свадьбы", JAN_1, new YearlyRule(Month.SEPTEMBER, 9), none)
        );
        var calendar = new EventCalendar();
        for (EventSeries s : list) {
            calendar.add(s);
        }
        return calendar;
    }

    // ---------- демонстрация операций ----------

    private static void header(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    private static EventSeries get(EventCalendar calendar, String id) {
        return calendar.find(new EventId(id)).orElseThrow();
    }

    private static void printDates(List<LocalDate> dates) {
        for (LocalDate date : dates) {
            System.out.println("   " + FMT.format(date));
        }
        if (dates.isEmpty()) {
            System.out.println("   (нет вхождений)");
        }
    }

    private static void showCatalog(EventCalendar calendar) {
        header("1. Календарь наполнен: серий — " + calendar.size());
        for (EventSeries s : calendar.allSeries()) {
            System.out.printf("   %-26s | %-38s | %s%n", s.title(), RuleDescriber.describe(s.rule()), s.limit());
        }
    }

    private static void showExpansion(EventCalendar calendar) {
        header("2. Развёртка серии в список дат (01.01.2027 – 30.04.2027)");
        var from = JAN_1;
        var to = LocalDate.of(2027, 4, 30);
        for (String id : List.of("retro", "demo", "report", "advance")) {
            var series = get(calendar, id);
            System.out.println(" «" + series.title() + "» — " + RuleDescriber.describe(series.rule()));
            printDates(series.dates(from, to));
        }
        System.out.println(" Граничный случай: 31-е число — в месяцах без 31-го вхождения нет (см. выше)");
        var leap = get(calendar, "leap");
        System.out.println(" «" + leap.title() + "»: 29 февраля есть только в високосных годах");
        printDates(leap.dates(LocalDate.of(2027, 1, 1), LocalDate.of(2032, 12, 31)));
    }

    private static void showLimits(EventCalendar calendar) {
        header("3. Ограничение серии числом повторений или конечной датой");
        var all = LocalDate.of(2027, 12, 31);
        var backup = get(calendar, "backup");
        System.out.println(" «" + backup.title() + "» — " + backup.limit() + ":");
        printDates(backup.dates(JAN_1, all));
        var lab = get(calendar, "lab");
        System.out.println(" «" + lab.title() + "» — " + lab.limit() + " (последняя дата включительно):");
        printDates(lab.dates(JAN_1, all));
    }

    private static void showRemoveMoveRename(EventCalendar calendar) throws CalendarException {
        header("4. Удаление, перенос и переименование одного вхождения");
        var retro = get(calendar, "retro");
        var from = JAN_1;
        var to = LocalDate.of(2027, 4, 30);
        System.out.println(" Было — «" + retro.title() + "»:");
        printDates(retro.dates(from, to));

        retro.removeOccurrence(LocalDate.of(2027, 2, 9));
        System.out.println(" Удалили вхождение 09.02.2027:");
        printDates(retro.dates(from, to));

        retro.moveOccurrence(LocalDate.of(2027, 3, 9), LocalDate.of(2027, 3, 11));
        System.out.println(" Перенесли 09.03.2027 на 11.03.2027 (остальные не тронуты):");
        printDates(retro.dates(from, to));

        retro.renameOccurrence(LocalDate.of(2027, 4, 13), "Ретро: итоги квартала");
        System.out.println(" Переименовали вхождение 13.04.2027:");
        for (Occurrence o : retro.occurrences(LocalDate.of(2027, 4, 1), to)) {
            System.out.println("   " + FMT.format(o.date()) + " — " + o.title());
        }
    }

    private static void showNextAfter(EventCalendar calendar) {
        header("5. Когда следующее вхождение после указанной даты");
        var retro = get(calendar, "retro");
        for (LocalDate date : List.of(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 2, 9), LocalDate.of(2027, 3, 10))) {
            System.out.println(" «" + retro.title() + "» после " + FMT.format(date) + " → "
                    + retro.nextAfter(date).map(FMT::format).orElse("больше не будет"));
        }
        var sprint = get(calendar, "sprint"); // серия из 6 повторений
        var last = sprint.dates(JAN_1, LocalDate.of(2027, 12, 31)).getLast();
        System.out.println(" «" + sprint.title() + "» (" + sprint.limit() + ") после последнего вхождения "
                + FMT.format(last) + " → " + sprint.nextAfter(last).map(FMT::format).orElse("больше не будет"));
    }

    private static void showErrorHandling(EventCalendar calendar) {
        header("6. Обработка собственного (проверяемого) исключения");
        var retro = get(calendar, "retro");

        attempt("удалить несуществующее вхождение 10.02.2027",
                () -> retro.removeOccurrence(LocalDate.of(2027, 2, 10)));
        attempt("перенести вхождение 12.01.2027 на занятую 11.03.2027",
                () -> retro.moveOccurrence(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 3, 11)));
        attempt("создать правило «32-го числа»", () -> new MonthlyByDayRule(32));
        attempt("создать серию, заканчивающуюся раньше начала",
                () -> series("bad", "Ошибка", LocalDate.of(2027, 5, 1), new EveryNDaysRule(1),
                        SeriesLimit.until(LocalDate.of(2027, 4, 1))));
        attempt("добавить серию с уже занятым идентификатором",
                () -> calendar.add(series("retro", "Дубликат", JAN_1, new EveryNDaysRule(1), SeriesLimit.unlimited())));
    }

    /** Действие, способное бросить проверяемое исключение календаря. */
    @FunctionalInterface
    private interface Action {
        void run() throws CalendarException;
    }

    private static void attempt(String what, Action action) {
        try {
            action.run();
            System.out.println(" Попытка «" + what + "» неожиданно удалась");
        } catch (CalendarException e) {
            // реакция зависит от причины — именно ради этого поле reason и введено
            String advice = switch (e.reason()) {
                case INVALID_RULE, INVALID_LIMIT -> "исправьте параметры правила или ограничения";
                case OCCURRENCE_NOT_FOUND -> "выберите дату из существующих вхождений";
                case DATE_OCCUPIED -> "выберите свободную дату";
                case DUPLICATE_SERIES -> "задайте другой идентификатор";
            };
            System.out.println(" Попытка «" + what + "» отклонена [" + e.reason() + "]: " + e.getMessage());
            System.out.println("   → что делать: " + advice);
        }
    }

    private static void showAgenda(EventCalendar calendar) {
        header("7. Повестка календаря на неделю 11.01.2027 – 17.01.2027 (все серии)");
        var agenda = calendar.agenda(LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 17));
        LocalDate current = null;
        for (Occurrence o : agenda) {
            if (!o.date().equals(current)) {
                current = o.date();
                System.out.println(" " + FMT.format(current));
            }
            System.out.println("    • " + o.title());
        }
        System.out.println(" Всего вхождений за неделю: " + agenda.size());
    }
}
