package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.inero.seatech.noa.entity.Quantity;

public interface QuantityRepository extends JpaRepository<Quantity, Integer> {
}
