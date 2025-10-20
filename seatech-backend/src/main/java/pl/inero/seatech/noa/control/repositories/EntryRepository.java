package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.Entry;

@Repository
public interface EntryRepository extends JpaRepository<Entry, Integer> {
}
