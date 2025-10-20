package pl.inero.seatech.noa.boundary.mappers;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.springframework.stereotype.Service;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.Noa_;

import java.time.LocalDateTime;

@Service
@Log
@RequiredArgsConstructor
public class BerthNumberGenerator {
    private final EntityManager entityManager;

    public String generate(LocalDateTime arrival) {
        String year = String.valueOf(arrival.getYear());

        String maxBerth = maxNoaBerthNumber(year);
        if (maxBerth == null) {
            // First one this year
            return year + "/1";
        }

        try {
            String[] parts = maxBerth.split("/");
            int berthCount = Integer.parseInt(parts[1].trim()) + 1;

            return year + "/" + berthCount;
        } catch (NumberFormatException e) {
            // Should never happen - maxBerth is either null or a string with only a number after the first slash
            log.severe("Invalid berth number found as max: " + maxBerth);
            return year + "/1";
        }
    }

    private String maxNoaBerthNumber(String year) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Noa> query = cb.createQuery(Noa.class);
        Root<Noa> root = query.from(Noa.class);

        // order by berth number descending to get the most recent one as the first result
        // to get sorting by values and not by strings, we need to sort by length first
        query.orderBy(
                cb.desc(cb.length(root.get(Noa_.berthNumber))),
                cb.desc(root.get(Noa_.berthNumber))
        );

        query.where(
                // get only berth numbers from the current year
                cb.like(root.get(Noa_.berthNumber), year + "/%"),
                // filter out any berth numbers with many slashes (old format)
                cb.notLike(root.get(Noa_.berthNumber), "%/%/%")
        );

        return entityManager.createQuery(query)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .map(Noa::getBerthNumber)
                .orElse(null);
    }
}
