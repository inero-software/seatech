package pl.inero.seatech.imomanagement.blacklist.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.imomanagement.blacklist.entity.BlacklistItem;

@Repository
public interface BlacklistRepository extends JpaRepository<BlacklistItem, String> {
}
