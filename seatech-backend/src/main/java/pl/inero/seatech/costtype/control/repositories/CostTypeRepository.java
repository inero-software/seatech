package pl.inero.seatech.costtype.control.repositories;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostTypeTag;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface CostTypeRepository extends JpaRepository<CostType, Integer> {
    List<CostType> findAllBy(Limit limit);
    List<CostType> findAllByCategoryIn(List<CostCategory> categories);
    List<CostType> findAllByCategory(CostCategory category);
    List<CostType> findAllByBidIn(Collection<UUID> bids);
    CostType findByBid(UUID bid);
    CostType findByTag(CostTypeTag tag);
    List<CostType> findAllByTag(CostTypeTag tag);
    List<CostType> findAllByTagAndMonthLessThanEqualAndDisabled(CostTypeTag tag, LocalDate maxMonth, boolean disabled);
    int countByBidInAndDisabled(Collection<UUID> bids, boolean disabled);
    CostType findByTagAndMonth(CostTypeTag tag, LocalDate month);
}
