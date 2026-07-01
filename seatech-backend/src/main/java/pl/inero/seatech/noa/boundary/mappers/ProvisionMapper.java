package pl.inero.seatech.noa.boundary.mappers;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.control.repositories.UnitRepository;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.IntervalsNoaField;
import pl.inero.seatech.costtype.entity.Unit;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ProvisionDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ProvisionQuantity;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.noa.entity.Quantity;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.pricecalc.boundary.services.PriceCalculationService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@Validated
public class ProvisionMapper extends UniformDTOEntityMapper<Provision, ProvisionDTO, ProvisionMapper.ProvisionMappingContext> {
    private final CostTypeRepository costTypeRepository;
    private final PriceCalculationService priceCalculationService;
    private final UnitRepository unitRepository;

    public record ProvisionMappingContext(
            Entry entry,
            List<CostType> neededCostTypes,
            List<Unit> neededUnits,
            Ship ship
    ) {
    }

    @Override
    protected ProvisionDTO mapToDTO(Provision provision, ProvisionMappingContext unused) {List<ProvisionQuantity> quantities =
        provision.getQuantities().stream()
                .map(this::mapToQuantityDTO)
                .toList();

        return new ProvisionDTO(
                SafeAccess.getOrNull(provision.getCostType(), CostType::getBid),
                quantities,
                provision.getRecipient(),
                provision.getCommodityDirection()
        );
    }

    @Override
    public Provision mapToEntity(ProvisionDTO dto, ProvisionMappingContext context) {
        Provision provision = new Provision();
        provision.setEntry(context.entry());
        provision.setCostType(getNeededCostType(dto, context.neededCostTypes()));

        // When a cost_type has no units (for example a start-up fee), the provision of this
        // cost_type still has to have a quantity, but without any units.
        List<Quantity> quantities = mapQuantities(dto, provision, context.neededUnits());
        provision.setQuantities(quantities);

        BigDecimal valuesMultiplied = quantities.stream().map(Quantity::getValue).reduce(BigDecimal.ONE, BigDecimal::multiply);
        BigDecimal price = this.priceCalculationService.costTypePriceForShip(provision.getCostType(), context.ship());
        provision.setPrice(price.multiply(valuesMultiplied));

        provision.setRecipient(dto.getRecipient());
        provision.setCommodityDirection(dto.getCommodityDirection());
        return provision;
    }

    private List<Quantity> mapQuantities(ProvisionDTO dto, Provision provision, List<Unit> neededUnits) {
        return dto.getQuantities()
                .stream()
                .map(provisionQuantity -> createQuantity(provision, provisionQuantity, neededUnits))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private Quantity createQuantity(Provision provision, ProvisionQuantity provisionQuantity, List<Unit> neededUnits) {
        Quantity quantity = new Quantity();
        quantity.setProvision(provision);
        quantity.setUnit(getNeededUnits(provisionQuantity, neededUnits));
        quantity.setValue(provisionQuantity.getQuantity());
        return quantity;
    }

    private <T, I> List<T> getNeededEntities(
            @NotNull EntryDTO entryDTO,
            Function<Stream<ProvisionDTO>, Stream<I>> idExtractor,
            Function<List<I>, List<T>> entityGetter,
            BiFunction<I, T, Boolean> idMatch,
            boolean checkUniqueIds
    ) {
        List<I> ids = extractIds(entryDTO, idExtractor);
        if (checkUniqueIds) validateUniqueIds(ids);
        List<T> needed = entityGetter.apply(ids);
        validateAllEntitiesFound(ids, needed, idMatch);
        return needed;
    }

    private <I> List<I> extractIds(@NotNull EntryDTO entryDTO, Function<Stream<ProvisionDTO>, Stream<I>> idExtractor) {
        return entryDTO.getProvisions() == null
                ? List.of()
                : idExtractor.apply(
                    entryDTO.getProvisions().stream()
                ).toList();
    }

    private <I> void validateUniqueIds(List<I> ids) {
        boolean allUnique = ids.stream().distinct().count() == ids.size();
        if (!allUnique) throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.duplicate.provision.requests");
    }

    private <T, I> void validateAllEntitiesFound(List<I> ids, List<T> needed, BiFunction<I, T, Boolean> idMatch) {
        boolean allFound = ids.stream()
                .allMatch(id -> needed.stream().anyMatch(entity -> idMatch.apply(id, entity)));
        if (!allFound) throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.invalid.units.or.types");
    }

    private static CostType getNeededCostType(ProvisionDTO dto, List<CostType> neededCostTypes) {
        return neededCostTypes.stream()
                .filter(costType -> costType.getBid().equals(dto.getCostTypeBid()))
                .findFirst()
                .orElseThrow();
    }

    public List<CostType> getNeededCostTypes(@NotNull EntryDTO entryDTO) {
        return getNeededEntities(
                entryDTO,
                stream -> stream.map(ProvisionDTO::getCostTypeBid),
                costTypeRepository::findAllByBidIn,
                (bid, costType) -> costType.getBid().equals(bid),
                false
        );
    }

    private static Unit getNeededUnits(ProvisionQuantity dto, List<Unit> neededUnits) {
        return neededUnits.stream()
                .filter(unit -> unit.getName().equals(dto.getUnit()))
                .findFirst().orElse(null);
    }

    public List<Unit> getNeededUnits(@NotNull EntryDTO entryDTO) {
        return getNeededEntities(
                entryDTO,
                stream -> stream.map(ProvisionDTO::getQuantities).flatMap(List::stream).map(ProvisionQuantity::getUnit).filter(Objects::nonNull).distinct(),
                unitRepository::findAllByNameIn,
                (name, unit) -> name == null || unit.getName().equals(name),
                false
        );
    }

    public ProvisionQuantity mapToQuantityDTO(Quantity quantity) {
        String unitName = SafeAccess.getOrNull(quantity.getUnit(), Unit::getName);
        return new ProvisionQuantity(unitName, quantity.getValue());
    }
}
