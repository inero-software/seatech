package pl.inero.seatech.pricecalc.boundary.services;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.ShippingDueRuleValueToCheck;
import pl.inero.seatech.costtype.entity.ShippingDueRules;
import pl.inero.seatech.costtype.entity.ShippingDueRulesCondition;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.noa.entity.ShipType;
import pl.inero.seatech.pricecalc.dto.ProvisionPriceDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class ShippingDuesEvaluationService {
    private final PriceCalculationService priceCalculationService;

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
                case SHIP_TYPE -> stringConditionMatches(condition, shipType.toString());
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

    private ProvisionPriceDTO evaluateShippingDue(CostType ct, Ship ship, int days) {
        BigDecimal price = priceCalculationService.costTypePriceForShip(ct, ship);

        if (!SafeAccess.isNotNull(ct.getShippingDueRules(), ShippingDueRules::getMultipliers)) {
            return new ProvisionPriceDTO(ct.getBid(), BigDecimalUtils.bigDecimalToCurrencyString(price), ct.getCurrency());
        }

        price = ct.getShippingDueRules().getMultipliers().stream()
                .map(mult -> {
                    BigDecimal multiplyBy = switch (mult.getValueToMultiplyBy()) {
                        case GT -> ship.getGrossTonnage();
                        case DAYS -> new BigDecimal(days);
                    };

                    return multiplyBy.add(mult.getValueOffset()).max(mult.getValueMinimum());
                })
                .reduce(price, BigDecimal::multiply);

        return new ProvisionPriceDTO(ct.getBid(), BigDecimalUtils.bigDecimalToCurrencyString(price), ct.getCurrency());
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

        int days = DateUtils.daysBetween(period.from(), period.to());
        int entries = entry.getNoa().getEntries().size();

        List<ProvisionPriceDTO> result = evaluateShippingDues(shippingDues,
                ct -> !ct.getShippingDueRules().isPerNoa() || entry.getNoa().getEntries().size() == 1,
                days, entries, ship);

        return Pair.of(period.shippingDuesBasedOnAis(), result);
    }

    public List<ProvisionPriceDTO> calculateSharedShippingDues(Noa noa, List<CostType> shippingDues) {
        int summedDays = noa.getEntries().stream()
                .map(this::getShippingDuesPeriod)
                .filter(period -> period.from() != null && period.to() != null)
                .mapToInt(period -> DateUtils.daysBetween(period.from(), period.to()))
                .sum();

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
