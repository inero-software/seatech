package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.CargoOperations;

import java.util.List;

@Repository
public interface CargoOperationsRepository extends JpaRepository<CargoOperations, String> {
    void deleteAll();
    CargoOperations findFirstBy();
    CargoOperations findByValue(String value);
    List<CargoOperations> findAllByOrderByPriorityAsc();
}
