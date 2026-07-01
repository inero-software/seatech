package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.ProposedDockingPosition;

@Repository
public interface ProposedDockingPositionRepository extends JpaRepository<ProposedDockingPosition, Integer> {
    ProposedDockingPosition findByEntry_Id(int id);
}
