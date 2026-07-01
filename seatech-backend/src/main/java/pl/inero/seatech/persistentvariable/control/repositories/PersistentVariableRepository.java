package pl.inero.seatech.persistentvariable.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.inero.seatech.persistentvariable.entity.PersistentVariable;

public interface PersistentVariableRepository extends JpaRepository<PersistentVariable, Integer> {
    PersistentVariable findByName(String name);
}
