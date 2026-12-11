package calendar.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import calendar.model.CalendarException.Reason;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.util.EnumSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecurrenceRuleTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 4); // понедельник

    @Test
    void everyNDays_stepIsCountedFromAnchor() throws CalendarException {
        var rule = new EveryNDaysRule(3);
        assertEquals(Optional.of(START), rule.nextOnOrAfter(START, START));
        assertEquals(Optional.of(LocalDate.of(2027, 1, 7)), rule.nextOnOrAfter(START, START.plusDays(1)));
        assertEquals(Optional.of(LocalDate.of(2027, 1, 10)), rule.nextOnOrAfter(START, LocalDate.of(2027, 1, 10)));
    }

    @Test
    void everyNDays_searchBeforeAnchorReturnsAnchor() throws CalendarException {
        var rule = new EveryNDaysRule(5);
        assertEquals(Optional.of(START), rule.nextOnOrAfter(START, START.minusYears(1)));
    }

    @Test
    void everyNDays_rejectsNonPositiveInterval() {
        for (int bad : new int[]{0, -1}) {
            var ex = assertThrows(CalendarException.class, () -> new EveryNDaysRule(bad));
            assertEquals(Reason.INVALID_RULE, ex.reason());
        }
    }

    @Test
    void weekly_skipsToNextSelectedWeekday() throws CalendarException {
        var rule = new WeeklyRule(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY));
        // старт в понедельник — первое вхождение во вторник
        assertEquals(Optional.of(LocalDate.of(2027, 1, 5)), rule.nextOnOrAfter(START, START));
        // после вторника — пятница той же недели
        assertEquals(Optional.of(LocalDate.of(2027, 1, 8)), rule.nextOnOrAfter(START, LocalDate.of(2027, 1, 6)));
    }

    @Test
    void weekly_rejectsEmptySet() {
        var ex = assertThrows(CalendarException.class, () -> new WeeklyRule(EnumSet.noneOf(DayOfWeek.class)));
        assertEquals(Reason.INVALID_RULE, ex.reason());
    }

    @Test
    void weekly_daysAreDefensivelyCopied() throws CalendarException {
        var input = EnumSet.of(DayOfWeek.MONDAY);
        var rule = new WeeklyRule(input);
        input.add(DayOfWeek.SUNDAY);          // меняем исходную коллекцию
        rule.days().add(DayOfWeek.SATURDAY);  // меняем возвращённую копию
        assertEquals(EnumSet.of(DayOfWeek.MONDAY), rule.days());
    }

    @Test
    void monthlyByDay_day31SkipsShortMonths() throws CalendarException {
        var rule = new MonthlyByDayRule(31);
        var jan31 = LocalDate.of(2027, 1, 31);
        // после 31 января следующий — 31 марта (в феврале 31-го нет)
        assertEquals(Optional.of(LocalDate.of(2027, 3, 31)), rule.nextOnOrAfter(jan31, jan31.plusDays(1)));
        // после 31 марта — 31 мая (в апреле 31-го нет)
        assertEquals(Optional.of(LocalDate.of(2027, 5, 31)),
                rule.nextOnOrAfter(jan31, LocalDate.of(2027, 4, 1)));
    }

    @Test
    void monthlyByDay_rejectsDayOutOfRange() {
        for (int bad : new int[]{0, 32, -5}) {
            var ex = assertThrows(CalendarException.class, () -> new MonthlyByDayRule(bad));
            assertEquals(Reason.INVALID_RULE, ex.reason());
        }
    }

    @Test
    void monthlyByWeekday_secondTuesday() {
        var rule = new MonthlyByWeekdayRule(WeekOrdinal.SECOND, DayOfWeek.TUESDAY);
        assertEquals(Optional.of(LocalDate.of(2027, 1, 12)), rule.nextOnOrAfter(START, START));
        // после 12 января — второй вторник февраля
        assertEquals(Optional.of(LocalDate.of(2027, 2, 9)), rule.nextOnOrAfter(START, LocalDate.of(2027, 1, 13)));
    }

    @Test
    void monthlyByWeekday_lastFridayHandlesFourAndFiveFridayMonths() {
        var rule = new MonthlyByWeekdayRule(WeekOrdinal.LAST, DayOfWeek.FRIDAY);
        // январь 2027: пятницы 1, 8, 15, 22, 29 — пять
        assertEquals(Optional.of(LocalDate.of(2027, 1, 29)), rule.nextOnOrAfter(START, START));
        // февраль 2027: пятницы 5, 12, 19, 26 — четыре
        assertEquals(Optional.of(LocalDate.of(2027, 2, 26)), rule.nextOnOrAfter(START, LocalDate.of(2027, 2, 1)));
    }

    @Test
    void yearly_feb29OnlyInLeapYears() throws CalendarException {
        var rule = new YearlyRule(Month.FEBRUARY, 29);
        var anchor = LocalDate.of(2027, 1, 1);
        assertEquals(Optional.of(LocalDate.of(2028, 2, 29)), rule.nextOnOrAfter(anchor, anchor));
        assertEquals(Optional.of(LocalDate.of(2032, 2, 29)), rule.nextOnOrAfter(anchor, LocalDate.of(2028, 3, 1)));
    }

    @Test
    void yearly_feb29SkipsCenturyNonLeapYear() throws CalendarException {
        var rule = new YearlyRule(Month.FEBRUARY, 29);
        var from = LocalDate.of(2097, 1, 1);
        // 2100 не високосный, поэтому разрыв 2096 -> 2104
        assertEquals(Optional.of(LocalDate.of(2104, 2, 29)), rule.nextOnOrAfter(from, from));
    }

    @Test
    void yearly_rejectsImpossibleDate() {
        var ex = assertThrows(CalendarException.class, () -> new YearlyRule(Month.APRIL, 31));
        assertEquals(Reason.INVALID_RULE, ex.reason());
        assertThrows(CalendarException.class, () -> new YearlyRule(Month.FEBRUARY, 30));
    }

    @Test
    void matches_usesRuleAndAnchor() throws CalendarException {
        var rule = new MonthlyByDayRule(15);
        assertTrue(rule.matches(START, LocalDate.of(2027, 6, 15)));
        assertFalse(rule.matches(START, LocalDate.of(2027, 6, 16)));
        // дата раньше начала серии под правило не подпадает
        assertFalse(rule.matches(START, LocalDate.of(2026, 12, 15)));
    }

    @Test
    void rulesWithSameParametersAreEqual() throws CalendarException {
        assertEquals(new EveryNDaysRule(7), new EveryNDaysRule(7));
        assertEquals(new EveryNDaysRule(7).hashCode(), new EveryNDaysRule(7).hashCode());
        assertEquals(new YearlyRule(Month.MARCH, 8), new YearlyRule(Month.MARCH, 8));
        assertFalse(new EveryNDaysRule(7).equals(new MonthlyByDayRule(7)));
    }

    @Test
    void describer_coversEveryRuleKind() throws CalendarException {
        assertEquals("ежедневно", RuleDescriber.describe(new EveryNDaysRule(1)));
        assertEquals("каждые 3 дн.", RuleDescriber.describe(new EveryNDaysRule(3)));
        assertTrue(RuleDescriber.describe(new YearlyRule(Month.FEBRUARY, 29)).contains("29 февраля"));
        assertTrue(RuleDescriber.describe(new MonthlyByDayRule(31)).contains("31"));
    }
}
