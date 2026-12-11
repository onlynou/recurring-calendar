package calendar.model;

import java.util.Objects;

/**
 * Идентификатор серии событий.
 *
 * <p>Это record, поэтому {@code equals}/{@code hashCode} согласованы и строятся
 * по единственному компоненту {@code value}: два идентификатора с одинаковой
 * строкой равны и дают одинаковый хеш-код.
 *
 * @param value непустая строка-идентификатор
 */
public record EventId(String value) {

    /**
     * Проверяет, что идентификатор не пуст.
     *
     * @throws NullPointerException     если {@code value == null}
     * @throws IllegalArgumentException если строка пуста или состоит из пробелов
     */
    public EventId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Идентификатор не может быть пустым");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
