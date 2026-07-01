package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.config.FeaturesConfig;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.noa.entity.ShipType;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;
import pl.inero.seatech.pricecalc.dto.QuantityDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class ShippingDuesEvaluationService {
    private final PriceCalculationService priceCalculationService;
    private final FeaturesConfig featuresConfig;

    private record ShippingDuesPeriod(boolean shippingDuesBasedOnAis, LocalDateTime from, LocalDateTime to) {
    }

    private boolean conditionsMatch(List<ShippingDueRulesCondition> conditions, boolean anyMatch, int days, int entries, ShipType shipType) {
        if (conditions == null) {
            return true;
        }

        for (ShippingDueRulesCondition condition : conditions) {
            ShippingDueRuleValueToCheck valueToCheck = condition.getValueToCheck();

            boolean matches = switch (valueToCheck) {
                case DAYS -> numericalConditionMatches(condition, new BigDecimal(days));
                case ENTRIES -> numericalConditionMatches(condition, new BigDecimal(entries));
                case SHIP_TYPE -> stringConditionMatches(condition, shipType == null ? "" : shipType.getValue());
            };

            if (anyMatch && matches) {
                return true;
            } else if (!anyMatch && !matches) {
                return false;
            }
        }

        return !anyMatch;
    }

    private boolean numericalConditionMatches(ShippingDueRulesCondition condition, BigDecimal value) {
        BigDecimal compareTo = condition.getNumValueToCompare();

        return switch (condition.getOperation()) {
            case EQUAL -> value.compareTo(compareTo) == 0;
            case GREATER_THAN_OR_EQUAL -> value.compareTo(compareTo) >= 0;
            case LESS_THAN_OR_EQUAL -> value.compareTo(compareTo) <= 0;
        };
    }

    private boolean stringConditionMatches(ShippingDueRulesCondition condition, String value) {
        String compareTo = condition.getStrValueToCompare();

        return switch (condition.getOperation()) {
            case EQUAL -> value.equals(compareTo);
            case GREATER_THAN_OR_EQUAL, LESS_THAN_OR_EQUAL -> false;
        };
    }

    private QuantityDTO createQuantityDTO(BigDecimal value, String unit, ShippingDueRulesMultiplyBy mult) {
        if (mult.getValueOffset().compareTo(BigDecimal.ZERO) != 0) {
            value = value.add(mult.getValueOffset());
            String operation = mult.getValueOffset().compareTo(BigDecimal.ZERO) > 0 ? "+" : "-";
            unit += " (" + operation + BigDecimalUtils.bigDecimalToCurrencyString(mult.getValueOffset().abs()) + ")";
        }

        if (mult.getValueMinimum().compareTo(value) > 0) {
            value = mult.getValueMinimum();
            unit += " (min " + BigDecimalUtils.bigDecimalToCurrencyString(mult.getValueMinimum()) + ")";
        }

        return new QuantityDTO(
                BigDecimalUtils.bigDecimalToCurrencyString(value),
                unit
        );
    }

    private ProvisionPriceDTO evaluateShippingDue(CostType ct, Ship ship, int days) {
        BigDecimal price = priceCalculationService.costTypePriceForShip(ct, ship);
        String pricePer = BigDecimalUtils.bigDecimalToCurrencyString(price);
        List<QuantityDTO> quantities = new ArrayList<>();

        if (!SafeAccess.isNotNull(ct.getShippingDueRules(), ShippingDueRules::getMultipliers) || ct.getShippingDueRules().getMultipliers().isEmpty()) {
            return new ProvisionPriceDTO(ct.getBid(), BigDecimalUtils.bigDecimalToCurrencyString(price), ct.getCurrency(), pricePer, null);
        }

        price = ct.getShippingDueRules().getMultipliers().stream()
                .map(mult -> {
                    BigDecimal multiplyBy = switch (mult.getValueToMultiplyBy()) {
                        case GT -> {
                            quantities.add(createQuantityDTO(ship.getGrossTonnage(), "GT", mult));
                            yield ship.getGrossTonnage();
                        }
                        case DAYS -> {
                            quantities.add(createQuantityDTO(new BigDecimal(days), "days", mult));
                            yield new BigDecimal(days);
                        }
                    };

                    return multiplyBy.add(mult.getValueOffset()).max(mult.getValueMinimum());
                })
                .reduce(price, BigDecimal::multiply);

        return new ProvisionPriceDTO(ct.getBid(), BigDecimalUtils.bigDecimalToCurrencyString(price), ct.getCurrency(), pricePer, quantities);
    }

    public Pair<Boolean, List<ProvisionPriceDTO>> calculateShippingDues(Entry entry, List<CostType> shippingDues) {
        ShippingDuesPeriod period = getShippingDuesPeriod(entry);

        Ship ship = entry.getNoa().getShip();
        if (
                period.from() == null ||
                period.to() == null ||
                !SafeAccess.isNotNull(ship, Ship::getGrossTonnage) ||
                !SafeAccess.isNotNull(ship, Ship::getLength)
        ) {
            return Pair.of(false, List.of());
        }

        int days = featuresConfig.isCalculateDaysByHours()
                ? DateUtils.daysBetween(period.from(), period.to())
                : DateUtils.datesBetween(period.from().toLocalDate(), period.to().toLocalDate());
        int entries = entry.getNoa().getEntries().size();

        List<ProvisionPriceDTO> result = evaluateShippingDues(shippingDues,
                ct -> !ct.getShippingDueRules().isPerNoa() || entry.getNoa().getEntries().size() == 1,
                days, entries, ship);

        return Pair.of(period.shippingDuesBasedOnAis(), result);
    }

    public List<ProvisionPriceDTO> calculateSharedShippingDues(Noa noa, List<CostType> shippingDues) {
        int summedDays;

        List<ShippingDuesPeriod> periods = noa.getEntries().stream()
                .map(this::getShippingDuesPeriod)
                .filter(period -> period.from() != null && period.to() != null)
                .sorted(Comparator.comparing(ShippingDuesPeriod::from))
                .toList();

        if (featuresConfig.isCalculateDaysByHours()) {
            summedDays = periods.stream()
                    .mapToInt(period -> DateUtils.daysBetween(period.from(), period.to()))
                    .sum();
        }
        else {
            summedDays = 0;

            for (int i = 0; i < periods.size(); i++) {
                LocalDate currentFrom = periods.get(i).from().toLocalDate();
                LocalDate currentTo = periods.get(i).to().toLocalDate();
                LocalDate previousTo = i == 0 ? null : periods.get(i - 1).to().toLocalDate();

                summedDays += DateUtils.datesBetween(currentFrom, currentTo);
                // Since periods do not overlap and are sorted, remove a day if it was counted twice
                if (previousTo != null && !currentFrom.isAfter(previousTo)) {
                    summedDays--;
                }
            }
        }

        return evaluateShippingDues(shippingDues,
                ct -> ct.getShippingDueRules().isPerNoa() && noa.getEntries().size() > 1,
                summedDays, noa.getEntries().size(), noa.getShip()
        );
    }

    private List<ProvisionPriceDTO> evaluateShippingDues(
            List<CostType> allShippingDues,
            Predicate<CostType> extraFilter,
            int days,
            int entries,
            Ship ship) {

        return allShippingDues.stream()
                .filter(ct -> !ct.isDisabled() && ct.getShippingDueRules() != null)
                .filter(extraFilter)
                .filter(ct -> conditionsMatch(
                        ct.getShippingDueRules().getConditions(),
                        ct.getShippingDueRules().isAnyCondition(),
                        days,
                        entries,
                        ship.getShipType()))
                .map(ct -> evaluateShippingDue(ct, ship, days))
                .toList();
    }

    private ShippingDuesPeriod getShippingDuesPeriod(Entry entry) {
        boolean shippingDuesBasedOnAis;
        LocalDateTime from;
        LocalDateTime to;

        if (entry.getAisArrival() != null && entry.getAisDeparture() != null) {
            from = entry.getAisArrival();
            to = entry.getAisDeparture();
            shippingDuesBasedOnAis = true;
        } else {
            from = entry.getEta();
            to = entry.getEtd();
            shippingDuesBasedOnAis = false;
        }

        return new ShippingDuesPeriod(shippingDuesBasedOnAis, from, to);
    }
}
