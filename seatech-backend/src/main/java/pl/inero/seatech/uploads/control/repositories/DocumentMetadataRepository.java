package pl.inero.seatech.uploads.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.inero.seatech.uploads.entity.DocumentMetadata;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, Integer> {
    Optional<DocumentMetadata> findByBid(UUID bid);
    List<DocumentMetadata> findAllByBidIn(List<UUID> bids);
}
