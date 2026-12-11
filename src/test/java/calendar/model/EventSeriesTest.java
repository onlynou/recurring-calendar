package calendar.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import calendar.model.CalendarException.Reason;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EventSeriesTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 4);

    private static LocalDate d(int month, int day) {
        return LocalDate.of(2027, month, day);
    }

    private static EventSeries daily(SeriesLimit limit) throws CalendarException {
        return new EventSeries(new EventId("daily"), "Зарядка", START, new EveryNDaysRule(1), limit);
    }

    private static EventSeries secondTuesday() throws CalendarException {
        return new EventSeries(new EventId("retro"), "Ретро", d(1, 1),
                new MonthlyByWeekdayRule(WeekOrdinal.SECOND, DayOfWeek.TUESDAY), SeriesLimit.unlimited());
    }

    // ---------- развёртка и ограничения ----------

    @Test
    void expansion_returnsSortedDatesInsideIntervalInclusive() throws CalendarException {
        var series = daily(SeriesLimit.unlimited());
        assertEquals(List.of(d(1, 6), d(1, 7), d(1, 8)), series.dates(d(1, 6), d(1, 8)));
    }

    @Test
    void expansion_singleDayInterval() throws CalendarException {
        var series = daily(SeriesLimit.unlimited());
        assertEquals(List.of(d(1, 10)), series.dates(d(1, 10), d(1, 10)));
    }

    @Test
    void expansion_intervalBeforeStartIsEmpty() throws CalendarException {
        assertTrue(daily(SeriesLimit.unlimited()).dates(d(1, 1), d(1, 3)).isEmpty());
    }

    @Test
    void expansion_rejectsReversedInterval() throws CalendarException {
        var series = daily(SeriesLimit.unlimited());
        assertThrows(IllegalArgumentException.class, () -> series.dates(d(2, 1), d(1, 1)));
    }

    @Test
    void limit_byCountStopsAfterNOccurrences() throws CalendarException {
        var series = daily(SeriesLimit.maxCount(3));
        assertEquals(List.of(d(1, 4), d(1, 5), d(1, 6)), series.dates(d(1, 1), d(12, 31)));
    }

    @Test
    void limit_byCountIsCountedFromSeriesStartNotFromIntervalStart() throws CalendarException {
        var series = daily(SeriesLimit.maxCount(3));
        // интервал начинается на втором вхождении — третье последнее, четвёртого нет
        assertEquals(List.of(d(1, 5), d(1, 6)), series.dates(d(1, 5), d(1, 20)));
    }

    @Test
    void limit_byCountRejectsZero() {
        var ex = assertThrows(CalendarException.class, () -> SeriesLimit.maxCount(0));
        assertEquals(Reason.INVALID_LIMIT, ex.reason());
    }

    @Test
    void limit_untilDateIsInclusive() throws CalendarException {
        var series = daily(SeriesLimit.until(d(1, 6)));
        assertEquals(List.of(d(1, 4), d(1, 5), d(1, 6)), series.dates(d(1, 1), d(1, 31)));
    }

    @Test
    void limit_untilBeforeStartIsRejected() {
        var ex = assertThrows(CalendarException.class, () -> daily(SeriesLimit.until(d(1, 3))));
        assertEquals(Reason.INVALID_LIMIT, ex.reason());
    }

    @Test
    void limit_countIncludesRemovedOccurrences() throws CalendarException {
        var series = daily(SeriesLimit.maxCount(3));
        series.removeOccurrence(d(1, 5));
        // удалённое вхождение «съело» одно из трёх повторений, замены не появляется
        assertEquals(List.of(d(1, 4), d(1, 6)), series.dates(d(1, 1), d(1, 31)));
    }

    // ---------- удаление и перенос ----------

    @Test
    void remove_deletesOnlyOneOccurrence() throws CalendarException {
        var series = secondTuesday();
        series.removeOccurrence(d(2, 9));
        assertEquals(List.of(d(1, 12), d(3, 9)), series.dates(d(1, 1), d(3, 31)));
    }

    @Test
    void remove_nonexistentOrAlreadyRemovedThrows() throws CalendarException {
        var series = secondTuesday();
        var notInSeries = assertThrows(CalendarException.class, () -> series.removeOccurrence(d(2, 10)));
        assertEquals(Reason.OCCURRENCE_NOT_FOUND, notInSeries.reason());

        series.removeOccurrence(d(2, 9));
        var twice = assertThrows(CalendarException.class, () -> series.removeOccurrence(d(2, 9)));
        assertEquals(Reason.OCCURRENCE_NOT_FOUND, twice.reason());
    }

    @Test
    void move_relocatesOneOccurrenceAndKeepsOthers() throws CalendarException {
        var series = secondTuesday();
        series.moveOccurrence(d(2, 9), d(2, 11));
        assertEquals(List.of(d(1, 12), d(2, 11), d(3, 9)), series.dates(d(1, 1), d(3, 31)));
        var moved = series.occurrences(d(2, 11), d(2, 11)).get(0);
        assertTrue(moved.isMoved());
        assertEquals(d(2, 9), moved.originalDate());
    }

    @Test
    void move_canCrossIntervalBoundary() throws CalendarException {
        var series = secondTuesday();
        series.moveOccurrence(d(2, 9), d(4, 20)); // перенос из февраля в апрель
        assertEquals(List.of(d(1, 12)), series.dates(d(1, 1), d(2, 28)));
        assertTrue(series.dates(d(4, 20), d(4, 20)).contains(d(4, 20)));
    }

    @Test
    void move_ontoOccupiedDateThrows() throws CalendarException {
        var series = daily(SeriesLimit.unlimited());
        var ex = assertThrows(CalendarException.class, () -> series.moveOccurrence(d(1, 5), d(1, 6)));
        assertEquals(Reason.DATE_OCCUPIED, ex.reason());
        // состояние не изменилось
        assertEquals(List.of(d(1, 5), d(1, 6)), series.dates(d(1, 5), d(1, 6)));
    }

    @Test
    void move_canMoveAnAlreadyMovedOccurrence() throws CalendarException {
        var series = secondTuesday();
        series.moveOccurrence(d(2, 9), d(2, 11));
        series.moveOccurrence(d(2, 11), d(2, 12));
        assertEquals(List.of(d(1, 12), d(2, 12), d(3, 9)), series.dates(d(1, 1), d(3, 31)));
    }

    @Test
    void move_vacatedOriginalDateBecomesFree() throws CalendarException {
        var series = secondTuesday();
        series.moveOccurrence(d(2, 9), d(2, 10));   // 9 февраля освободилось
        series.moveOccurrence(d(3, 9), d(2, 9));    // и теперь на него можно перенести другое вхождение
        assertEquals(List.of(d(1, 12), d(2, 9), d(2, 10)), series.dates(d(1, 1), d(3, 31)));
    }

    @Test
    void rename_overridesTitleOfSingleOccurrenceOnly() throws CalendarException {
        var series = secondTuesday();
        series.renameOccurrence(d(2, 9), "Ретро: итоги года");
        var titles = series.occurrences(d(1, 1), d(3, 31)).stream().map(Occurrence::title).toList();
        assertEquals(List.of("Ретро", "Ретро: итоги года", "Ретро"), titles);
    }

    @Test
    void rename_keepsMoveAndMovePreservesRename() throws CalendarException {
        var series = secondTuesday();
        series.renameOccurrence(d(2, 9), "Особое");
        series.moveOccurrence(d(2, 9), d(2, 10));
        var occ = series.occurrences(d(2, 10), d(2, 10)).get(0);
        assertEquals("Особое", occ.title());
        assertEquals(d(2, 9), occ.originalDate());
    }

    // ---------- «когда следующее вхождение после даты» ----------

    @Test
    void nextAfter_isStrictlyAfterGivenDate() throws CalendarException {
        var series = secondTuesday();
        assertEquals(Optional.of(d(2, 9)), series.nextAfter(d(1, 12)));
        assertEquals(Optional.of(d(1, 12)), series.nextAfter(d(1, 11)));
    }

    @Test
    void nextAfter_skipsRemovedAndSeesMoved() throws CalendarException {
        var series = secondTuesday();
        series.removeOccurrence(d(2, 9));
        assertEquals(Optional.of(d(3, 9)), series.nextAfter(d(1, 12)));

        series.moveOccurrence(d(3, 9), d(1, 20)); // перенос «назад» — оно ближе остальных
        assertEquals(Optional.of(d(1, 20)), series.nextAfter(d(1, 12)));
    }

    @Test
    void nextAfter_afterLastOccurrenceOfLimitedSeriesIsEmpty() throws CalendarException {
        var series = daily(SeriesLimit.maxCount(2));
        assertEquals(Optional.of(d(1, 5)), series.nextAfter(d(1, 4)));
        assertEquals(Optional.empty(), series.nextAfter(d(1, 5)));
    }

    @Test
    void nextAfter_dateBeforeStartReturnsFirstOccurrence() throws CalendarException {
        assertEquals(Optional.of(START), daily(SeriesLimit.unlimited()).nextAfter(START.minusDays(10)));
    }

    // ---------- инкапсуляция и валидация ----------

    @Test
    void returnedListsAreIndependentCopies() throws CalendarException {
        var series = daily(SeriesLimit.unlimited());
        var occurrences = series.occurrences(d(1, 4), d(1, 6));
        occurrences.clear();
        assertEquals(3, series.occurrences(d(1, 4), d(1, 6)).size());
    }

    @Test
    void constructorRejectsBlankTitleAndNulls() {
        assertThrows(IllegalArgumentException.class, () ->
                new EventSeries(new EventId("x"), "  ", START, new EveryNDaysRule(1), SeriesLimit.unlimited()));
        assertThrows(NullPointerException.class, () ->
                new EventSeries(null, "t", START, new EveryNDaysRule(1), SeriesLimit.unlimited()));
    }

    @Test
    void weeklySeriesWithMixedDaysAcrossMonthBoundary() throws CalendarException {
        var series = new EventSeries(new EventId("gym"), "Зал", START,
                new WeeklyRule(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)), SeriesLimit.unlimited());
        assertEquals(List.of(d(1, 31), d(2, 1)), series.dates(d(1, 30), d(2, 2)));
    }
}
