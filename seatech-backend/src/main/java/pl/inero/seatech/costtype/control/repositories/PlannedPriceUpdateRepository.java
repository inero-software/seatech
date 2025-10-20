package pl.inero.seatech.costtype.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.costtype.entity.PlannedPriceUpdate;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PlannedPriceUpdateRepository extends JpaRepository<PlannedPriceUpdate, Integer> {
    List<PlannedPriceUpdate> findAllByDateBefore(LocalDateTime now);
}
