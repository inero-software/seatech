package pl.inero.seatech.imomanagement;

import org.springframework.data.domain.Sort;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class ImoListService<T, ID> {
    private final CrudRepository<T, ID> repository;
    private final Supplier<Sort> sortSupplier;
    private final Function<ImoListItem, T> entityCreator;

    public ImoListService(
            CrudRepository<T, ID> repository,
            Supplier<Sort> sortSupplier,
            Function<ImoListItem, T> entityCreator
    ) {
        this.repository = repository;
        this.sortSupplier = sortSupplier;
        this.entityCreator = entityCreator;
    }

    public void add(ImoListItem imoListItem) {
        repository.save(entityCreator.apply(imoListItem));
    }

    public void remove(String imo) {
        repository.deleteById((ID) imo);
    }

    public List<T> getAll() {
        if (repository instanceof org.springframework.data.jpa.repository.JpaRepository<T, ID> jpaRepo) {
            return jpaRepo.findAll(sortSupplier.get()).stream()
                    .toList();
        }
        throw new UnsupportedOperationException("Repository must be JpaRepository for sorting");
    }

    public boolean exists(String imo) {
        return repository.existsById((ID) imo);
    }
}
