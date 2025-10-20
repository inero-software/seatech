package pl.inero.seatech.commons;


import java.util.List;
import java.util.Objects;

import static java.util.Collections.emptyList;

/**
 * @param <T> Entity class (must be a JPA @Entity)
 * @param <U> DTO class (data-transfer object)
 * @param <P> mapping context class (optional)
 */
public abstract class UniformDTOEntityMapper<T, U, P> extends DTOEntityMapper<T, U, U, P> {
}
