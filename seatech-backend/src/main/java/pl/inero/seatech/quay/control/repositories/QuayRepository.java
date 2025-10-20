package pl.inero.seatech.quay.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.quay.entity.Quay;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuayRepository extends JpaRepository<Quay, Integer> {
    List<Quay> findAllByIdIn(List<Integer> quays);
    List<Quay> findAllByBidIn(List<UUID> quays);

    Quay findByBid(UUID bid);
}
