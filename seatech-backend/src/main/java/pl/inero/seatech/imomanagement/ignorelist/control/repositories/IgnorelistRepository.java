package pl.inero.seatech.imomanagement.ignorelist.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.imomanagement.ignorelist.entity.IgnorelistItem;

@Repository
public interface IgnorelistRepository extends JpaRepository<IgnorelistItem, String> {
}

