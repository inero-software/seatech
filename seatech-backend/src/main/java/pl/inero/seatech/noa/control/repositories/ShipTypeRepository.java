package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.ShipType;

import java.util.List;

@Repository
public interface ShipTypeRepository extends JpaRepository<ShipType, String> {
    void deleteAll();
    ShipType findFirstBy();
    List<ShipType> findAllByOrderByPriorityAsc();
    ShipType findByValue(String value);
}
