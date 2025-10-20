package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.Provision;

@Repository
public interface ProvisionRepository extends JpaRepository<Provision, Integer> {
}
