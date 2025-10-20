package pl.inero.seatech.commons;


import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static java.util.Collections.emptyList;

/**
 * @param <T> Entity class (must be a JPA @Entity)
 * @param <U> DTO class to map entity to
 * @param <V> DTO class to map entity from
 * @param <P> mapping context class (optional)
 */
public abstract class DTOEntityMapper<T, U, V, P> {

    protected abstract U mapToDTO(T entity, P context);

    public U mapToDTO(T entity) {
        return mapToDTO(entity, null);
    }

    public U safeMapToDTO(T entity, P context) {
        if (entity == null) {
            return null;
        }
        return mapToDTO(entity, context);
    }

    protected abstract T mapToEntity(V dto, P context);

    public T mapToEntity(V dto) {
        return mapToEntity(dto, null);
    }

    public T safeMapToEntity(V dto, P context) {
        if (dto == null) {
            return null;
        }
        return mapToEntity(dto, context);
    }

    public List<U> mapToDTOList(List<T> entities, P context) {
        if (entities == null) {
            return emptyList();
        }
        return entities.stream()
                .map(entity -> safeMapToDTO(entity, context))
                .filter(Objects::nonNull)
                .toList();
    }

    public List<U> mapToDTOList(List<T> entities) {
        return mapToDTOList(entities, null);
    }

    public List<T> mapToEntityList(List<V> dtos, P context) {
        if (dtos == null) {
            return emptyList();
        }
        return new ArrayList<>(dtos.stream()
                .map(dto -> safeMapToEntity(dto, context))
                .filter(Objects::nonNull)
                .toList());
    }

    public List<T> mapToEntityList(List<V> dtos) {
        return mapToEntityList(dtos, null);
    }
}
