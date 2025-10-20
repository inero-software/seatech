package pl.inero.seatech.generator.boundary.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.noa.boundary.controllers.dto.CommodityDirection;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.noa.entity.Quantity;
import pl.inero.seatech.pricecalc.boundary.services.PriceCalculationService;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProvisionGeneratorService {
    private final Random rand = new Random();
    private final CostTypeRepository costTypeRepository;
    private final NameGeneratorService nameGeneratorService;
    private final PriceCalculationService priceCalculationService;

    private List<CostType> randomServices() {
        List<CostType> all = costTypeRepository.findAllByCategory(CostCategory.SERVICE);
        Collections.shuffle(all);
        return all.subList(0, rand.nextInt(0, 7));
    }

    private List<CostType> randomCommodities() {
        List<CostType> all = costTypeRepository.findAllByCategory(CostCategory.COMMODITY_DUE);
        all.removeIf(c -> c.getTag() == CostTypeTag.ISPS_FEE);
        Collections.shuffle(all);
        return all.subList(0, rand.nextInt(0, 3));
    }

    private List<Quantity> generateProvisionQuantities(Provision provision) {
        CostType costType = provision.getCostType();

        if (costType.getUnits() == null || costType.getUnits().isEmpty()) {
            return List.of(new Quantity(provision, null, BigDecimal.valueOf(rand.nextInt(1, 100))));
        } else {
            return costType.getUnits().stream()
                    .map(u -> new Quantity(provision, u, BigDecimal.valueOf(rand.nextInt(1, 100))))
                    .toList();
        }
    }

    private List<Provision> generateProvisionQuantities(List<CostType> costTypes, Entry entry) {
        return costTypes.stream().map(costType -> {
            Provision provision = new Provision();
            provision.setCostType(costType);
            provision.setEntry(entry);

            provision.setQuantities(generateProvisionQuantities(provision));
            provision.setPrice(
                    provision.getQuantities().stream()
                            .map(Quantity::getValue)
                            .reduce(BigDecimal.ONE, BigDecimal::multiply)
                            .multiply(this.priceCalculationService.costTypePriceForShip(costType, entry.getNoa().getShip()))
            );

            if (costType.getCategory() == CostCategory.COMMODITY_DUE) {
                provision.setCommodityDirection(rand.nextBoolean() ? CommodityDirection.DISCHARGING : CommodityDirection.LOADING);
                provision.setRecipient(nameGeneratorService.companyName());
            }
            return provision;
        }).collect(Collectors.toCollection(ArrayList::new)); // .toList() creates an immutable list
    }

    /**
     * Requires noa to be already inserted to the DB
     */
    public List<Provision> generateProvisions(Entry entry) {
        List<CostType> costTypes = randomServices();
        costTypes.addAll(randomCommodities());

        // generate random quantities for each cost type and calculate prices
        return generateProvisionQuantities(costTypes, entry);
    }
}
