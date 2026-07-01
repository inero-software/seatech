package pl.inero.seatech.noa.boundary.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.boundary.services.UserDataService;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.auth.entity.UserData_;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company_;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaCriteriaDTO;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.quay.entity.Quay;
import pl.inero.seatech.quay.entity.Quay_;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static pl.inero.seatech.auth.entity.Attributes.COMPANY_ATTRIBUTE_KEY;

@Service
@RequiredArgsConstructor
public class NoaFilterService {
    private final UserDataService userDataService;
    private final EntityManager entityManager;
    private final AuthContext authContext;
    private final AppProperties appProperties;

    private Expression<?> getSortExpression(CriteriaQuery<?> query, Root<Noa> root, CriteriaBuilder cb, NoaCriteriaDTO criteria) {
        switch (criteria.getSortBy()) {
            case ETA: {
                // Earliest ETA of all entries in the Noa
                Subquery<LocalDateTime> etaSubquery = query.subquery(LocalDateTime.class);
                Root<Noa> subRoot = etaSubquery.from(Noa.class);
                Join<Noa, Entry> subEntryJoin = subRoot.join(Noa_.entries, JoinType.LEFT);
                etaSubquery.select(cb.least(subEntryJoin.get(Entry_.eta)))
                        .where(cb.equal(subRoot, root));
                return etaSubquery;
            }
            case ETD: {
                // Latest ETD of all entries in the Noa
                Subquery<LocalDateTime> etdSubquery = query.subquery(LocalDateTime.class);
                Root<Noa> subRoot = etdSubquery.from(Noa.class);
                Join<Noa, Entry> subEntryJoin = subRoot.join(Noa_.entries, JoinType.LEFT);
                etdSubquery.select(cb.greatest(subEntryJoin.get(Entry_.etd)))
                        .where(cb.equal(subRoot, root));
                return etdSubquery;
            }
            case IMO: return root.get(Noa_.ship).get(Ship_.imo);
            case VESSEL_NAME: return root.get(Noa_.ship).get(Ship_.name);
            case BERTH_NUMBER: return cb.function(
                    "lpad",
                    String.class,
                    root.get(Noa_.berthNumber),
                    cb.literal(12),
                    cb.literal("0")
            );
            case ISSUER: return cb.concat(
                    cb.concat(
                            root.get(Noa_.currentEntry).get(Entry_.issuer).get(UserData_.givenName),
                            cb.literal(" ")
                    ),
                    root.get(Noa_.currentEntry).get(Entry_.issuer).get(UserData_.familyName)
            );
            case QUAY:
                Join<Noa, Entry> entryJoin = root.join(Noa_.currentEntry, JoinType.LEFT);
                Join<Entry, Quay> quayJoin = entryJoin.join(Entry_.quay, JoinType.LEFT);
                return quayJoin.get(Quay_.quayName);
            default: return root.get(Noa_.updatedAt);
        }
    }

    private void addUserPredicates(List<Predicate> predicates, NoaCriteriaDTO criteria, CriteriaBuilder cb, Root<Noa> root) {
        // Admin should be able to view all NoAs
        if (authContext.isUserInRole(Roles.ROLE_ADMIN)) {
            return;
        }

        UUID issuer = UUID.fromString(authContext.getSubject());
        UserData user = userDataService.get(issuer);
        int userId = user == null ? 0 : user.getId();
        Long companyClaim = authContext.<Long>getJwtClaim(COMPANY_ATTRIBUTE_KEY);
        Integer companyId = companyClaim != null ? companyClaim.intValue() : null;

        Join<Noa, Entry> entryJoin = root.join(Noa_.entries, JoinType.LEFT);
        Join<Entry, UserData> issuerJoin = entryJoin.join(Entry_.issuer, JoinType.LEFT);

        if (authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_PORT_CONTROLLER, Roles.ROLE_VIEWER)) {
            // Port staff: see all own NOAs (any state) and all NOAs from other users except private
            predicates.add(
                cb.or(
                    cb.equal(issuerJoin.get(UserData_.id), userId),
                    issuerJoin.isNull(),
                    cb.and(
                        cb.notEqual(issuerJoin.get(UserData_.id), userId),
                        cb.notEqual(entryJoin.get(Entry_.state), NoaState.PRIVATE)
                    )
                )
            );
            return;
        }

        if (criteria.isSearchInCompany() && companyId != null) {
            // Regular user: see NOAs issued by self/company (except private from others), and own private NOAs
            predicates.add(
                cb.or(
                    // NOAs issued by self, any state
                    cb.equal(entryJoin.get(Entry_.issuer).get(UserData_.id), userId),
                    // NOAs issued by company, but not private
                    cb.and(
                        cb.equal(entryJoin.get(Entry_.issuer).get(UserData_.company).get(Company_.id), companyId),
                        cb.notEqual(entryJoin.get(Entry_.state), NoaState.PRIVATE)
                    )
                )
            );
        } else {
            // Search only for own NoAs
            predicates.add(cb.equal(entryJoin.get(Entry_.issuer).get(UserData_.id), userId));
        }
    }

    private void addGeneralPredicates(List<Predicate> predicates, NoaCriteriaDTO criteria, CriteriaBuilder cb, Root<Noa> root) {
        if (criteria.getDateFrom() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get(Noa_.updatedAt), DateUtils.zonedToLocal(criteria.getDateFrom(), appProperties.getPortTimezoneId())));
        }
        if (criteria.getDateTo() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get(Noa_.updatedAt), DateUtils.zonedToLocal(criteria.getDateTo(), appProperties.getPortTimezoneId())));
        }
        if (criteria.getStates() != null && !criteria.getStates().isEmpty()) {
            Join<Noa, Entry> entryJoin = root.join(Noa_.entries, JoinType.LEFT);
            predicates.add(entryJoin.get(Entry_.state).in(criteria.getStates()));
        }
        if (criteria.getSearchString() != null && !criteria.getSearchString().isBlank()) {
            Join<Noa, Entry> entryJoin = root.join(Noa_.entries, JoinType.LEFT);
            Join<Entry, Quay> quayJoin = entryJoin.join(Entry_.quay, JoinType.LEFT);
            Join<Entry, UserData> issuerJoin = entryJoin.join(Entry_.issuer, JoinType.LEFT);
            Join<Noa, Ship> shipJoin = root.join(Noa_.ship, JoinType.LEFT);
            Join<Ship, ShipType> shipTypeJoin = shipJoin.join(Ship_.shipType, JoinType.LEFT);

            List<Expression<String>> searchableFields = List.of(
                    root.get(Noa_.berthNumber),
                    shipJoin.get(Ship_.imo),
                    shipJoin.get(Ship_.name),
                    shipJoin.get(Ship_.callSign),
                    shipJoin.get(Ship_.nationalityCode),
                    shipJoin.get(Ship_.shipTypeOther),
                    shipTypeJoin.get(ShipType_.value),
                    entryJoin.get(Entry_.rejectionComment),
                    entryJoin.get(Entry_.lastPort),
                    entryJoin.get(Entry_.berthNumber),
                    entryJoin.get(Entry_.nextPort),
                    entryJoin.get(Entry_.purpose),
                    entryJoin.get(Entry_.remarks),
                    entryJoin.get(Entry_.cargoOperationsNotes),
                    cb.concat(
                            cb.concat(
                                    issuerJoin.get(UserData_.givenName),
                                    cb.literal(" ")
                            ),
                            issuerJoin.get(UserData_.familyName)
                    ),
                    quayJoin.get(Quay_.quayName)
            );

            String searchString = "%" + criteria.getSearchString().toLowerCase() + "%";
            predicates.add(cb.or(
                    searchableFields.stream()
                            .map(field -> cb.like(cb.lower(field), searchString))
                            .toArray(Predicate[]::new)
            ));
        }
    }

    private void applyPredicates(CriteriaBuilder cb, CriteriaQuery<?> query, Root<Noa> root, NoaCriteriaDTO criteria) {
        List<Predicate> predicates = new ArrayList<>();

        addGeneralPredicates(predicates, criteria, cb, root);
        addUserPredicates(predicates, criteria, cb, root);

        query.where(predicates.toArray(new Predicate[0]));
    }

    public List<Noa> list(NoaCriteriaDTO criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<Noa> root = query.from(Noa.class);

        query.distinct(true);
        Expression<?> sortExpr = getSortExpression(query, root, cb, criteria);
        query.multiselect(root, sortExpr);
        query.orderBy(criteria.getSortDirection() == Sort.Direction.ASC ? cb.asc(sortExpr) : cb.desc(sortExpr));
        applyPredicates(cb, query, root, criteria);

        int page = criteria.getPage();
        int perPage = criteria.getPageSize() == 0 ? 20 : criteria.getPageSize();
        int first = perPage * page;
        List<Tuple> tuples = entityManager.createQuery(query).setFirstResult(first).setMaxResults(perPage).getResultList();

        List<Noa> noas = new ArrayList<>(tuples.stream().map(t -> t.get(0, Noa.class)).toList());

        for (Noa noa : noas) {
            List<Entry> filteredEntries = filterEntriesForNoa(noa, criteria.isSearchInCompany());
            noa.setEntries(filteredEntries);
        }

        // filter by states from criteria
        if (criteria.getStates() != null && !criteria.getStates().isEmpty()) {
            for (Noa noa : noas) {
                List<Entry> filteredEntries = noa.getEntries().stream()
                        .filter(entry -> criteria.getStates().contains(entry.getState()))
                        .toList();
                noa.setEntries(filteredEntries);
            }
        }

        noas.removeIf(noa -> noa.getEntries().isEmpty());
        return noas;
    }

    public List<Entry> filterEntriesForNoa(Noa noa, boolean isSearchInCompany) {
        // Filter entries for admin
        if (authContext.isUserInRole(Roles.ROLE_ADMIN)) {
            return noa.getEntries().stream().toList();
        }

        // Filter entries for port staff
        if (authContext.isUserInAnyRole(Roles.ROLE_PORT_COORDINATOR, Roles.ROLE_PORT_CONTROLLER, Roles.ROLE_VIEWER)) {
            return noa.getEntries().stream()
                    .filter(entry -> entry.getState() != NoaState.PRIVATE || (entry.getIssuer() != null && Objects.equals(entry.getIssuer().getUserId().toString(), authContext.getSubject())))
                    .toList();
        }
        Long companyClaim = authContext.<Long>getJwtClaim(COMPANY_ATTRIBUTE_KEY);
        // Filter entries for searching in company
        if (isSearchInCompany && companyClaim != null) {
            return noa.getEntries().stream()
                    .filter(entry -> {
                        boolean isIssuerCurrentUser = entry.getIssuer() != null && entry.getIssuer().getUserId().toString().equals(authContext.getSubject());
                        Integer companyId = SafeAccess.getOrNull(entry.getIssuer(), iss -> iss.getCompany().getId());
                        boolean isCompanyMatch = Objects.equals(companyId, companyClaim.intValue()) && entry.getState() != NoaState.PRIVATE;
                        return isIssuerCurrentUser || isCompanyMatch;
                    })
                    .toList();
        }
        return noa.getEntries();
    }

    public Long getCount(NoaCriteriaDTO criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<Noa> root = query.from(Noa.class);

        applyPredicates(cb, query, root, criteria);

        query.select(cb.countDistinct(root));

        return entityManager.createQuery(query).getSingleResult();
    }

    public List<Entry> findDepartureCandidates(String imo, LocalDateTime eventTime) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Entry> query = cb.createQuery(Entry.class);
        Root<Noa> root = query.from(Noa.class);
        Join<Noa, Entry> entryJoin = root.join(Noa_.entries, JoinType.LEFT);

        query.select(entryJoin)
                .where(cb.and(
                        cb.equal(root.get(Noa_.ship).get(Ship_.imo), imo),
                        cb.isNotNull(entryJoin.get(Entry_.aisArrival)),
                        cb.isNull(entryJoin.get(Entry_.aisDeparture)),
                        cb.lessThan(entryJoin.get(Entry_.aisArrival), eventTime)
                ));

        return entityManager.createQuery(query).getResultList();
    }

    public List<Entry> findArrivalCandidates(String imo) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Entry> query = cb.createQuery(Entry.class);
        Root<Noa> noaRoot = query.from(Noa.class);
        Join<Noa, Entry> entryJoin = noaRoot.join(Noa_.entries, JoinType.LEFT);

        query.select(entryJoin)
                .where(cb.and(
                        cb.equal(noaRoot.get(Noa_.ship).get(Ship_.imo), imo),
                        cb.isNull(entryJoin.get(Entry_.aisDeparture)),
                        cb.isNull(entryJoin.get(Entry_.aisArrival)),
                        entryJoin.get(Entry_.state).in(
                                NoaState.CONFIRMED, NoaState.SUBMITTED, NoaState.REJECTED
                        )
                ));

        return entityManager.createQuery(query).getResultList();
    }
}
