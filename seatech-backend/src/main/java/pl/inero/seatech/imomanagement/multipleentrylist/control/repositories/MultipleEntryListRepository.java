package pl.inero.seatech.imomanagement.multipleentrylist.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.imomanagement.multipleentrylist.entity.MultipleEntryListItem;

@Repository
public interface MultipleEntryListRepository extends JpaRepository<MultipleEntryListItem, String> {
}

