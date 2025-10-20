package pl.inero.seatech.company.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.company.entity.Company;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CompanyRepository extends JpaRepository<Company, Integer> {
    Company findFirstBy();
    Optional<Company> findByBid(UUID bid);
}
