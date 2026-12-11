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
    private static final LocalDate START = LocalDate.of(2027, 1, 4);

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
        assertEquals(Optional.of(LocalDate.of(2027, 1, 5)), rule.nextOnOrAfter(START, START));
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
        input.add(DayOfWeek.SUNDAY);
        rule.days().add(DayOfWeek.SATURDAY);
        assertEquals(EnumSet.of(DayOfWeek.MONDAY), rule.days());
    }

    @Test
    void monthlyByDay_day31SkipsShortMonths() throws CalendarException {
        var rule = new MonthlyByDayRule(31);
        var jan31 = LocalDate.of(2027, 1, 31);
        assertEquals(Optional.of(LocalDate.of(2027, 3, 31)), rule.nextOnOrAfter(jan31, jan31.plusDays(1)));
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
        assertEquals(Optional.of(LocalDate.of(2027, 2, 9)), rule.nextOnOrAfter(START, LocalDate.of(2027, 1, 13)));
    }

    @Test
    void monthlyByWeekday_lastFridayHandlesFourAndFiveFridayMonths() {
        var rule = new MonthlyByWeekdayRule(WeekOrdinal.LAST, DayOfWeek.FRIDAY);
        assertEquals(Optional.of(LocalDate.of(2027, 1, 29)), rule.nextOnOrAfter(START, START));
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
        assertEquals(Optional.of(LocalDate.of(2104, 2, 29)), rule.nextOnOrAfter(from, from));
    }

    @Test
    void yearly_rejectsImpossibleDate() {
        var ex = assertThrows(CalendarException.class, () -> new YearlyRule(Month.APRIL, 31));
        assertEquals(Reason.INVALID_RULE, ex.reason());
        assertThrows(CalendarException.class, () -> new YearlyRule(Month.FEBRUARY, 30));
    }

    @Test
    void rulesWithSameParametersAreEqual() throws CalendarException {
        assertEquals(new EveryNDaysRule(7), new EveryNDaysRule(7));
        assertEquals(new EveryNDaysRule(7).hashCode(), new EveryNDaysRule(7).hashCode());
        assertEquals(new YearlyRule(Month.MARCH, 8), new YearlyRule(Month.MARCH, 8));
        assertFalse(new EveryNDaysRule(7).equals(new MonthlyByDayRule(7)));
    }

    @Test
    void describe_returnsReadableText() throws CalendarException {
        assertEquals("ежедневно", new EveryNDaysRule(1).describe());
        assertEquals("каждые 3 дн.", new EveryNDaysRule(3).describe());
        assertTrue(new YearlyRule(Month.FEBRUARY, 29).describe().contains("29 февраля"));
        assertTrue(new MonthlyByDayRule(31).describe().contains("31"));
    }
}
