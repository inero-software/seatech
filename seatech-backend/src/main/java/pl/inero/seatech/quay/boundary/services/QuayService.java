package pl.inero.seatech.quay.boundary.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostType_;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ProvisionDTO;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Entry_;
import pl.inero.seatech.quay.boundary.controllers.dto.QuayBollardAvailabilityDTO;
import pl.inero.seatech.quay.boundary.controllers.dto.QuayDTO;
import pl.inero.seatech.quay.boundary.mappers.QuayMapper;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.quay.entity.Quay;
import pl.inero.seatech.quay.entity.Quay_;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class QuayService {
    private final QuayRepository quayRepository;
    private final EntityManager entityManager;
    private final QuayMapper quayMapper;
    private final AppProperties appProperties;

    public Quay getQuay(Integer quayId) {
        return quayRepository.findById(quayId).orElse(null);
    }

    public Quay getQuayByBid(UUID quayBid) {
        return quayRepository.findByBid(quayBid);
    }

    public List<QuayDTO> getQuays() {
        return quayRepository.findAll().stream().map(quayMapper::mapToDTO).toList();
    }

    /**
     * Retrieves the availability of quays and bollards based on the provided NOA request.
     * There are 2 main steps to this method:
     * 1. Filter quays based on the provided services (provisions).
     * 2. Check the availability of bollards at each quay based on the NOAs present at the quay.
     *
     * @param entryDTO the entry containing details and provisions
     * @return a DTO containing the list of unavailable bollards and fitting quays
     */
    public QuayBollardAvailabilityDTO getAvailableQuaysAndBollards(EntryDTO entryDTO) {
        List<Integer> unavailableBollards = new ArrayList<>();
        List<Quay> fittingQuays = new ArrayList<>();

        List<Quay> quays = filterQuaysBasedOnServices(entryDTO.getProvisions());
        quays.forEach(quay -> processQuayAvailability(entryDTO, quay, unavailableBollards, fittingQuays));

        List<QuayDTO> quayDTOs = quayMapper.mapToDTOList(fittingQuays);
        return new QuayBollardAvailabilityDTO(unavailableBollards, quayDTOs);
    }

    private void processQuayAvailability(EntryDTO entry, Quay quay, List<Integer> unavailableBollards, List<Quay> fittingQuays) {
        List<Entry> entriesAtQuay = getEntriesAtQuayInTimeRange(entry, quay);
        boolean[] bollardCoverage = updateBollardCoverage(entriesAtQuay, quay, entry.getBid());

        addUnavailableBollards(quay, bollardCoverage, unavailableBollards);
        if (isQuayAvailable(bollardCoverage)) {
            fittingQuays.add(quay);
        }
    }

    private void addUnavailableBollards(Quay quay, boolean[] bollardCoverage, List<Integer> unavailableBollards) {
        IntStream.range(0, quay.getBollardsTo() - quay.getBollardsFrom() + 1)
                .filter(bollard -> bollardCoverage[bollard])
                .map(bollard -> bollard + quay.getBollardsFrom())
                .forEach(unavailableBollards::add);
    }

    private boolean isQuayAvailable(boolean[] bollardCoverage) {
        return IntStream.range(0, bollardCoverage.length).anyMatch(i -> !bollardCoverage[i]);
    }

    /**
     * Filters quays based on the provided services (provisions).
     *
     * @param provisions the list of provisions to filter quays by
     * @return a list of quays that match the provided services
     */
    private List<Quay> filterQuaysBasedOnServices(List<ProvisionDTO> provisions) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Quay> quayQuery = cb.createQuery(Quay.class);
        Root<Quay> quayRoot = quayQuery.from(Quay.class);
        quayQuery.select(quayRoot).distinct(true);

        List<Predicate> quayPredicates = buildQuayPredicates(cb, quayQuery, quayRoot, provisions);
        quayQuery.where(cb.and(quayPredicates.toArray(new Predicate[0])));
        return entityManager.createQuery(quayQuery).getResultList();
    }

    private List<Predicate> buildQuayPredicates(CriteriaBuilder cb, CriteriaQuery<Quay> quayQuery, Root<Quay> quayRoot, List<ProvisionDTO> provisions) {
        return provisions.stream()
                .map(provision -> createProvisionPredicate(cb, quayQuery, quayRoot, provision))
                .toList();
    }

    private Predicate createProvisionPredicate(CriteriaBuilder cb, CriteriaQuery<Quay> quayQuery, Root<Quay> quayRoot, ProvisionDTO provision) {
        Subquery<CostType> subquery = quayQuery.subquery(CostType.class);
        Root<CostType> costTypeRoot = subquery.from(CostType.class);
        subquery.select(costTypeRoot);
        subquery.where(cb.equal(costTypeRoot.get(CostType_.bid), provision.getCostTypeBid()),
                cb.isMember(quayRoot, costTypeRoot.get(CostType_.quays)));
        return cb.exists(subquery);
    }

    /**
     * Retrieves the list of NOAs present at a given quay within the specified time range.
     *
     * @param entry the entry to use for the time range
     * @param quay the quay to check for NOAs
     * @return a list of NOAs present at the quay within the specified time range
     */
    private List<Entry> getEntriesAtQuayInTimeRange(EntryDTO entry, Quay quay) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Entry> entryQuery = cb.createQuery(Entry.class);
        Root<Entry> entryRoot = entryQuery.from(Entry.class);
        entryQuery.select(entryRoot);

        Predicate dateRangePredicate = cb.and(
            cb.lessThanOrEqualTo(
                cb.coalesce(entryRoot.get(Entry_.aisArrival), entryRoot.get(Entry_.eta)),
                DateUtils.zonedToLocal(
                    entry.getEffectiveDeparture(),
                    appProperties.getPortTimezoneId()
                )
            ),
            cb.greaterThanOrEqualTo(
                cb.coalesce(entryRoot.get(Entry_.aisDeparture), entryRoot.get(Entry_.etd)),
                DateUtils.zonedToLocal(
                    entry.getEffectiveArrival(),
                    appProperties.getPortTimezoneId()
                )
            )
        );

        Predicate quayPredicate = cb.equal(entryRoot.get(Entry_.quay).get(Quay_.id), quay.getId());
        entryQuery.where(cb.and(dateRangePredicate, quayPredicate));

        return entityManager.createQuery(entryQuery).getResultList();
    }

    /**
     * Updates the bollard coverage based on the NOAs present at the quay.
     *
     * @param entriesAtQuay the list of NOAs present at the quay
     * @param quay the quay to update the bollard coverage for
     * @param entryBid the NOA to exclude from the coverage
     * @return an array representing the bollard coverage
     */
    private boolean[] updateBollardCoverage(List<Entry> entriesAtQuay, Quay quay, UUID entryBid) {
        boolean[] bollardCoverage = new boolean[quay.getBollardsTo() - quay.getBollardsFrom() + 1];
        entriesAtQuay.forEach(entry -> {
            if (entry.getBollardFrom() != null && entry.getBollardTo() != null && !Objects.equals(entry.getBid(), entryBid)) {
                IntStream.rangeClosed(entry.getBollardFrom(), entry.getBollardTo())
                        .forEach(bollard -> bollardCoverage[bollard - quay.getBollardsFrom()] = true);
            }
        });
        return bollardCoverage;
    }
}
