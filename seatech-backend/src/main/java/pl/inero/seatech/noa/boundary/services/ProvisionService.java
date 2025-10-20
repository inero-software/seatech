package pl.inero.seatech.noa.boundary.services;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.Unit;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ProvisionDTO;
import pl.inero.seatech.noa.boundary.mappers.ProvisionMapper;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.noa.entity.Quantity;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.pricecalc.boundary.services.PriceCalculationService;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProvisionService {
    private final ProvisionMapper provisionMapper;
    private final PriceCalculationService priceCalculationService;

    private Quantity findQuantity(Provision provision, String unitName) {
        Predicate<Quantity> predicate = unitName == null
                ? pq -> pq.getUnit() == null
                : pq -> pq.getUnit().getName().equals(unitName);

        return provision.getQuantities().stream()
                .filter(predicate)
                .findFirst()
                .orElseThrow(() -> new CostTypeException(HttpStatus.BAD_REQUEST, "Invalid quantity."));
    }

    public void updateAmountsOnly(List<Provision> provisions, List<ProvisionDTO> edits, Ship ship) {
        for (ProvisionDTO edit : edits) {
            Provision provision = provisions.stream()
                    .filter(p ->
                            p.getCostType().getBid().equals(edit.getCostTypeBid()) &&
                                    Objects.equals(p.getRecipient(), edit.getRecipient()) &&
                                    Objects.equals(p.getCommodityDirection(), edit.getCommodityDirection())
                    )
                    .findFirst()
                    .orElse(null);

            if (provision == null) {
                continue;
            }

            edit.getQuantities().forEach(q -> {
                Quantity quantity = findQuantity(provision, q.getUnit());
                quantity.setValue(q.getQuantity());
            });

            BigDecimal valuesMultiplied = provision.getQuantities().stream().map(Quantity::getValue).reduce(BigDecimal.ONE, BigDecimal::multiply);
            BigDecimal price = priceCalculationService.costTypePriceForShip(provision.getCostType(), ship);
            provision.setPrice(price.multiply(valuesMultiplied));
        }
    }

    private boolean unitsAndCostTypesMatch(List<Unit> neededUnits, List<CostType> neededCostTypes) {
        return neededCostTypes.stream().allMatch(costType -> new HashSet<>(neededUnits).containsAll(costType.getUnits()));
    }

    public List<Provision> getProvisions(Entry entry, EntryDTO entryDTO) {
        List<CostType> neededCostTypes = provisionMapper.getNeededCostTypes(entryDTO);
        List<Unit> neededUnits = provisionMapper.getNeededUnits(entryDTO);

        if (!unitsAndCostTypesMatch(neededUnits, neededCostTypes)) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "Cost types and units do not match.");
        }

        return entryDTO.getProvisions().stream()
                .map(provisionRequest -> provisionMapper.mapToEntity(provisionRequest, new ProvisionMapper.ProvisionMappingContext(entry, neededCostTypes, neededUnits, entry.getNoa().getShip())))
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
