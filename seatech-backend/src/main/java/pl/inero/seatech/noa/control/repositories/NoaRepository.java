package pl.inero.seatech.noa.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NoaRepository extends JpaRepository<Noa, Integer> {
    Optional<Noa> findByBid(UUID uuid);

    @Query("SELECT DISTINCT e.noa FROM Entry e WHERE e.quay.bid = :quayBid AND e.state IN :states AND COALESCE(e.aisArrival, e.eta) <= :endDate AND COALESCE(e.aisDeparture, e.etd) >= :startDate")
    List<Noa> findByQuayAndStatesAndDateRange(
            @Param("quayBid") UUID quayBid,
            @Param("states") List<NoaState> states,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query("SELECT DISTINCT e.noa FROM Entry e WHERE e.state IN :states AND COALESCE(e.aisArrival, e.eta) <= :endDate AND COALESCE(e.aisDeparture, e.etd) >= :startDate")
    List<Noa> findByStatesAndDateRange(
            @Param("states") List<NoaState> states,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query("SELECT DISTINCT n FROM Noa n JOIN n.entries e WHERE n.ship.imo = :imo AND EXTRACT(YEAR FROM e.eta) = EXTRACT(YEAR FROM CAST(:date AS timestamp)) AND EXTRACT(MONTH FROM e.eta) = EXTRACT(MONTH FROM CAST(:date AS timestamp)) AND n.multipleEntry = true")
    List<Noa> findMultipleEntryNoasByImoAndEntryEtaMonth(
            @Param("imo") String imo,
            @Param("date") LocalDateTime date
    );
}
