package calendar.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Проверка контракта equals/hashCode для класса-идентификатора. */
class EventIdTest {

    @Test
    void equalsIsReflexiveSymmetricTransitive() {
        var a = new EventId("meet");
        var b = new EventId("meet");
        var c = new EventId("meet");
        assertEquals(a, a);                              // рефлексивность
        assertTrue(a.equals(b) && b.equals(a));          // симметричность
        assertTrue(a.equals(b) && b.equals(c) && a.equals(c)); // транзитивность
    }

    @Test
    void equalObjectsHaveEqualHashCodes() {
        assertEquals(new EventId("meet").hashCode(), new EventId("meet").hashCode());
    }

    @Test
    void differentValuesAreNotEqual_nullAndForeignTypesToo() {
        assertNotEquals(new EventId("a"), new EventId("b"));
        assertFalse(new EventId("a").equals(null));
        assertFalse(new EventId("a").equals("a"));
    }

    @Test
    void worksAsHashSetKey() {
        Set<EventId> ids = new HashSet<>();
        ids.add(new EventId("x"));
        assertTrue(ids.contains(new EventId("x")));
        assertEquals(1, ids.size());
    }

    @Test
    void rejectsBlankAndNullValues() {
        assertThrows(IllegalArgumentException.class, () -> new EventId(""));
        assertThrows(IllegalArgumentException.class, () -> new EventId("   "));
        assertThrows(IllegalArgumentException.class, () -> new EventId(null));
    }
}
