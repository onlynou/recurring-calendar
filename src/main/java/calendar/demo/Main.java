package calendar.demo;

import calendar.model.CalendarException;
import calendar.model.EventCalendar;
import calendar.model.EventId;
import calendar.model.EventSeries;
import calendar.model.EveryNDaysRule;
import calendar.model.MonthlyByDayRule;
import calendar.model.MonthlyByWeekdayRule;
import calendar.model.Occurrence;
import calendar.model.RecurrenceRule;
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
 * Консольная демонстрация: наполняет календарь 31 серией и по шагам
 * показывает каждую операцию базового уровня.
 */
public final class Main {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy (EE)", Locale.forLanguageTag("ru"));

    private static final LocalDate JAN_1 = LocalDate.of(2027, 1, 1);
    private static final LocalDate APR_30 = LocalDate.of(2027, 4, 30);
    private static final LocalDate DEC_31 = LocalDate.of(2027, 12, 31);

    private Main() {
    }

    /**
     * Точка входа.
     *
     * @param args не используются
     */
    public static void main(String[] args) {
        // чтобы русский текст нормально показывался в консоли
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        EventCalendar calendar = new EventCalendar();
        try {
            fillCalendar(calendar);
        } catch (CalendarException e) {
            System.out.println("Ошибка в демо-данных: " + e.getMessage());
            return;
        }

        showAllSeries(calendar);
        showExpansion(calendar);
        showLimits(calendar);
        try {
            showRemoveMoveRename(calendar);
        } catch (CalendarException e) {
            System.out.println("Не получилось изменить серию: " + e.getMessage());
        }
        showNextAfter(calendar);
        showErrors(calendar);
        showWeekAgenda(calendar);
    }

    // ---------- наполнение календаря ----------

    private static void add(EventCalendar calendar, String id, String title, LocalDate start,
                            RecurrenceRule rule, SeriesLimit limit) throws CalendarException {
        calendar.add(new EventSeries(new EventId(id), title, start, rule, limit));
    }

    private static void fillCalendar(EventCalendar c) throws CalendarException {
        SeriesLimit none = SeriesLimit.unlimited();

        // каждые N дней
        add(c, "watering", "Полив цветов", LocalDate.of(2027, 1, 2), new EveryNDaysRule(3), none);
        add(c, "exercise", "Зарядка", JAN_1, new EveryNDaysRule(1), none);
        add(c, "bedding", "Смена белья", LocalDate.of(2027, 1, 9), new EveryNDaysRule(14), none);
        add(c, "backup", "Бэкап сервера", JAN_1, new EveryNDaysRule(2), SeriesLimit.maxCount(10));
        add(c, "lab", "Сдача лабораторной", LocalDate.of(2027, 1, 11), new EveryNDaysRule(10),
                SeriesLimit.until(LocalDate.of(2027, 3, 31)));
        add(c, "sprint", "Спринт-ревью", LocalDate.of(2027, 1, 15), new EveryNDaysRule(14),
                SeriesLimit.maxCount(6));
        add(c, "dentist", "Осмотр у стоматолога", LocalDate.of(2027, 2, 1), new EveryNDaysRule(180),
                SeriesLimit.maxCount(3));

        // по дням недели
        LocalDate monday = LocalDate.of(2027, 1, 4);
        add(c, "standup", "Планёрка", monday,
                new WeeklyRule(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)), none);
        add(c, "gym", "Спортзал", monday,
                new WeeklyRule(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)), none);
        add(c, "yoga", "Йога", monday, new WeeklyRule(EnumSet.of(DayOfWeek.SUNDAY)), none);
        add(c, "english", "Английский", monday,
                new WeeklyRule(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), none);
        add(c, "java", "Лекция по Java", monday, new WeeklyRule(EnumSet.of(DayOfWeek.FRIDAY)), none);
        add(c, "parents", "Звонок родителям", JAN_1,
                new WeeklyRule(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)), none);
        add(c, "cleaning", "Уборка", JAN_1, new WeeklyRule(EnumSet.of(DayOfWeek.SATURDAY)),
                SeriesLimit.maxCount(8));

        // каждое N-е число месяца
        add(c, "rent", "Аренда", JAN_1, new MonthlyByDayRule(1), none);
        add(c, "subscription", "Оплата подписки", JAN_1, new MonthlyByDayRule(5), none);
        add(c, "salary", "Зарплата", JAN_1, new MonthlyByDayRule(15), none);
        add(c, "meters", "Показания счётчиков", JAN_1, new MonthlyByDayRule(25), none);
        add(c, "advance", "Аванс", JAN_1, new MonthlyByDayRule(30), none);
        add(c, "report", "Месячный отчёт", JAN_1, new MonthlyByDayRule(31), none);

        // N-й день недели месяца
        add(c, "retro", "Ретро команды", JAN_1,
                new MonthlyByWeekdayRule(WeekOrdinal.SECOND, DayOfWeek.TUESDAY), none);
        add(c, "planning", "Планирование", JAN_1,
                new MonthlyByWeekdayRule(WeekOrdinal.FIRST, DayOfWeek.MONDAY), none);
        add(c, "demo", "Демо для заказчика", JAN_1,
                new MonthlyByWeekdayRule(WeekOrdinal.LAST, DayOfWeek.FRIDAY), none);
        add(c, "bookclub", "Книжный клуб", JAN_1,
                new MonthlyByWeekdayRule(WeekOrdinal.THIRD, DayOfWeek.THURSDAY), none);
        add(c, "duty", "Дежурство", JAN_1,
                new MonthlyByWeekdayRule(WeekOrdinal.FOURTH, DayOfWeek.WEDNESDAY), none);

        // ежегодно
        add(c, "newyear", "Новый год", JAN_1, new YearlyRule(Month.JANUARY, 1), none);
        add(c, "leap", "Праздник високосного дня", JAN_1, new YearlyRule(Month.FEBRUARY, 29), none);
        add(c, "birthday", "День рождения Ани", JAN_1, new YearlyRule(Month.MARCH, 12), none);
        add(c, "tax", "Налоговая декларация", JAN_1, new YearlyRule(Month.APRIL, 30), none);
        add(c, "alumni", "Встреча выпускников", JAN_1, new YearlyRule(Month.JUNE, 15), none);
        add(c, "anniversary", "Годовщина свадьбы", JAN_1, new YearlyRule(Month.SEPTEMBER, 9), none);
    }

    // ---------- шаги демонстрации ----------

    private static void title(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    private static EventSeries find(EventCalendar calendar, String id) {
        return calendar.find(new EventId(id)).get();
    }

    private static void printDates(List<LocalDate> dates) {
        if (dates.isEmpty()) {
            System.out.println("   (нет вхождений)");
        }
        for (LocalDate date : dates) {
            System.out.println("   " + FORMAT.format(date));
        }
    }

    private static void showAllSeries(EventCalendar calendar) {
        title("1. В календаре серий: " + calendar.size());
        for (EventSeries series : calendar.allSeries()) {
            System.out.printf("   %-26s | %-36s | %s%n",
                    series.title(), series.rule().describe(), series.limit());
        }
    }

    private static void showExpansion(EventCalendar calendar) {
        title("2. Развёртка серии в список дат (01.01.2027 - 30.04.2027)");
        for (String id : List.of("retro", "demo", "report", "advance")) {
            EventSeries series = find(calendar, id);
            System.out.println(" «" + series.title() + "», " + series.rule().describe());
            printDates(series.dates(JAN_1, APR_30));
        }
        System.out.println(" Граничные случаи: в месяцах без 31-го числа «Месячный отчёт» пропускается.");

        EventSeries leap = find(calendar, "leap");
        System.out.println(" «" + leap.title() + "»: 29 февраля бывает только в високосные годы");
        printDates(leap.dates(JAN_1, LocalDate.of(2032, 12, 31)));
    }

    private static void showLimits(EventCalendar calendar) {
        title("3. Ограничение числом повторений и конечной датой");
        EventSeries backup = find(calendar, "backup");
        System.out.println(" «" + backup.title() + "» (" + backup.limit() + "):");
        printDates(backup.dates(JAN_1, DEC_31));

        EventSeries lab = find(calendar, "lab");
        System.out.println(" «" + lab.title() + "» (" + lab.limit() + ", эта дата тоже входит):");
        printDates(lab.dates(JAN_1, DEC_31));
    }

    private static void showRemoveMoveRename(EventCalendar calendar) throws CalendarException {
        title("4. Удаление, перенос и переименование одного вхождения");
        EventSeries retro = find(calendar, "retro");
        System.out.println(" Было, «" + retro.title() + "»:");
        printDates(retro.dates(JAN_1, APR_30));

        retro.removeOccurrence(LocalDate.of(2027, 2, 9));
        System.out.println(" Удалили 09.02.2027:");
        printDates(retro.dates(JAN_1, APR_30));

        retro.moveOccurrence(LocalDate.of(2027, 3, 9), LocalDate.of(2027, 3, 11));
        System.out.println(" Перенесли 09.03.2027 на 11.03.2027:");
        printDates(retro.dates(JAN_1, APR_30));

        retro.renameOccurrence(LocalDate.of(2027, 4, 13), "Ретро: итоги квартала");
        System.out.println(" Переименовали вхождение 13.04.2027:");
        for (Occurrence occurrence : retro.occurrences(LocalDate.of(2027, 4, 1), APR_30)) {
            System.out.println("   " + FORMAT.format(occurrence.date()) + " - " + occurrence.title());
        }
    }

    private static void showNextAfter(EventCalendar calendar) {
        title("5. Когда следующее вхождение после указанной даты");
        EventSeries retro = find(calendar, "retro");
        List<LocalDate> dates = List.of(
                LocalDate.of(2027, 1, 12), LocalDate.of(2027, 2, 9), LocalDate.of(2027, 3, 10));
        for (LocalDate date : dates) {
            String next = retro.nextAfter(date).map(FORMAT::format).orElse("больше не будет");
            System.out.println(" «" + retro.title() + "» после " + FORMAT.format(date) + ": " + next);
        }

        EventSeries sprint = find(calendar, "sprint"); // всего 6 повторений
        List<LocalDate> all = sprint.dates(JAN_1, DEC_31);
        LocalDate last = all.get(all.size() - 1);
        String next = sprint.nextAfter(last).map(FORMAT::format).orElse("больше не будет");
        System.out.println(" «" + sprint.title() + "» после последнего вхождения "
                + FORMAT.format(last) + ": " + next);
    }

    private static void showErrors(EventCalendar calendar) {
        title("6. Обработка исключения CalendarException");
        EventSeries retro = find(calendar, "retro");

        try {
            retro.removeOccurrence(LocalDate.of(2027, 2, 10));
        } catch (CalendarException e) {
            System.out.println(" Удаление несуществующего вхождения: " + e.reason() + " - " + e.getMessage());
        }

        try {
            retro.moveOccurrence(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 3, 11));
        } catch (CalendarException e) {
            System.out.println(" Перенос на занятую дату: " + e.reason() + " - " + e.getMessage());
        }

        try {
            new MonthlyByDayRule(32);
        } catch (CalendarException e) {
            System.out.println(" Правило «32-го числа»: " + e.reason() + " - " + e.getMessage());
        }

        try {
            new EventSeries(new EventId("bad"), "Ошибка", LocalDate.of(2027, 5, 1),
                    new EveryNDaysRule(1), SeriesLimit.until(LocalDate.of(2027, 4, 1)));
        } catch (CalendarException e) {
            System.out.println(" Конечная дата раньше начала: " + e.reason() + " - " + e.getMessage());
        }

        try {
            calendar.add(new EventSeries(new EventId("retro"), "Дубликат", JAN_1,
                    new EveryNDaysRule(1), SeriesLimit.unlimited()));
        } catch (CalendarException e) {
            System.out.println(" Повторный идентификатор: " + e.reason() + " - " + e.getMessage());
        }
    }

    private static void showWeekAgenda(EventCalendar calendar) {
        title("7. Повестка на неделю 11.01.2027 - 17.01.2027 (все серии)");
        List<Occurrence> agenda = calendar.agenda(LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 17));
        LocalDate current = null;
        for (Occurrence occurrence : agenda) {
            if (!occurrence.date().equals(current)) {
                current = occurrence.date();
                System.out.println(" " + FORMAT.format(current));
            }
            System.out.println("    - " + occurrence.title());
        }
        System.out.println(" Всего вхождений за неделю: " + agenda.size());
    }
}
