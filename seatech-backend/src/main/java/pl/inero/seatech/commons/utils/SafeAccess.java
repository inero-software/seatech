package pl.inero.seatech.commons.utils;

import java.util.function.Function;

public class SafeAccess {
    /**
     * Safely retrieves a nested field value, returning null if any part of the chain is null.
     *
     * @param source The source object.
     * @param mapper A function to extract the desired field.
     * @param <T>    The type of the source object.
     * @param <R>    The type of the field to retrieve.
     * @return The field value or null if the source or any intermediate field is null.
     */
    public static <T, R> R getOrNull(T source, Function<T, R> mapper) {
        try {
            return source == null ? null : mapper.apply(source);
        } catch (NullPointerException e) {
            return null;
        }
    }

    public static <T, R> boolean isNotNull(T source, Function<T, R> mapper) {
        return getOrNull(source, mapper) != null;
    }
}
