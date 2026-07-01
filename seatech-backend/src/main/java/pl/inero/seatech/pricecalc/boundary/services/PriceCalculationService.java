package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.noa.entity.*;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// Keep in sync with seatech-frontend/src/app/services/price-calculation.service.ts
@Service
@RequiredArgsConstructor
public class PriceCalculationService {

    private BigDecimal getPriceFromIntervals(List<CostTypeInterval> intervals, BigDecimal value, BigDecimal defaultPrice) {
        if (intervals == null || intervals.isEmpty() || value == null) {
            return defaultPrice;
        }

        return intervals.stream()
                .filter(i -> (i.getFromValue() == null || value.compareTo(i.getFromValue()) >= 0) &&
                             (i.getToValue() == null || value.compareTo(i.getToValue()) < 0))
                .findFirst()
                .map(CostTypeInterval::getPrice)
                .orElse(defaultPrice);
    }

    public BigDecimal costTypePriceForShip(CostType costType, Ship ship) {
        if (costType == null || ship == null) {
            return BigDecimal.ZERO;
        }
        else if (costType.getIntervalsNoaField() == null) {
            return costType.getPrice();
        }
        else {
            BigDecimal value = switch (costType.getIntervalsNoaField()) {
                case GROSS_TONNAGE -> ship.getGrossTonnage();
                case LENGTH -> ship.getLength();
            };
            return getPriceFromIntervals(costType.getIntervals(), value, costType.getPrice());
        }

    }

    public Map<String, BigDecimal> sumPricesByCategory(List<Provision> provisions, Predicate<CostCategory> predicate) {
        if (provisions == null) {
            return Map.of();
        }

        return provisions.stream()
                .filter(p -> p.getCostType() != null && p.getCostType().getCurrency() != null)
                .filter(p -> predicate.test(p.getCostType().getCategory()))
                .collect(Collectors.groupingBy(
                        p -> p.getCostType().getCurrency(),
                        Collectors.mapping(
                                Provision::getPrice,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));
    }

    public Map<String, BigDecimal> sumPrices(List<ProvisionPriceDTO> prices) {
        if (prices == null) {
            return Map.of();
        }

        return prices.stream()
                .filter(p -> p.getCurrency() != null)
                .collect(Collectors.groupingBy(
                        ProvisionPriceDTO::getCurrency,
                        Collectors.mapping(
                                p -> new BigDecimal(p.getPrice()),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));
    }

    public Map<String, String> formatTotals(Map<String, BigDecimal> totals) {
        return totals.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> BigDecimalUtils.bigDecimalToCurrencyString(e.getValue())
                ));
    }

    public Map<String, BigDecimal> addTotalsByCurrency(
            Map<String, BigDecimal> totals1,
            Map<String, BigDecimal> totals2
    ) {
        Map<String, BigDecimal> result = new HashMap<>();
        if (totals1 != null) {
            totals1.forEach((currency, amount) ->
                    result.merge(currency, amount, BigDecimal::add)
            );
        }
        if (totals2 != null) {
            totals2.forEach((currency, amount) ->
                    result.merge(currency, amount, BigDecimal::add)
            );
        }
        return result;
    }

    public Map<String, BigDecimal> addFormattedTotals(Map<String, String> formatted, Map<String, BigDecimal> unformatted) {
        return addTotalsByCurrency(
                formatted != null ? formatted.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> new BigDecimal(e.getValue())
                        )) : Map.of(),
                unformatted
        );
    }
}
