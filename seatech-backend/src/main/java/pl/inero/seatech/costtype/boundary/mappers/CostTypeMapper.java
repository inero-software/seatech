package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.hibernate.envers.tools.Pair;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.DTOEntityMapper;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.boundary.controllers.dto.*;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.boundary.mappers.PlannedPriceMapper.PlannedPriceUpdateMappingContext;
import pl.inero.seatech.costtype.control.repositories.UnitRepository;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.quay.entity.Quay;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static pl.inero.seatech.account.boundary.services.AccountService.LOCALE_FALLBACK;

@Component
@RequiredArgsConstructor
public class CostTypeMapper extends DTOEntityMapper<CostType, CostTypeDTO, CostTypeCreationDTO, CostTypeMapper.CostTypeMappingContext> {
    private final AppProperties appProperties;
    private final QuayRepository quayRepository;
    private final UnitRepository unitRepository;
    private final PlannedPriceMapper plannedPriceMapper;
    private final TranslationMapper translationMapper;
    private final CostTypeIntervalMapper costTypeIntervalMapper;
    private final ShippingDueRulesMapper shippingDueRulesMapper;

    public record CostTypeMappingContext(String preferredLocale) {
    }

    private Optional<Translation> selectLocale(List<Translation> translations, String locale) {
        if (translations == null) return Optional.empty();

        return translations.stream()
                .filter(t -> t.getLocale().equals(locale))
                .findFirst();
    }

    private Pair<String, String> nameAndDescriptionOfCostType(CostType costType, String preferredLocale) {
        List<Translation> availableTranslations = costType.getTranslations();

        Translation selectedTranslation =
                selectLocale(availableTranslations, preferredLocale).orElse(
                        selectLocale(availableTranslations, LOCALE_FALLBACK)
                                .orElse(null)
                );

        return selectedTranslation == null
                ? new Pair<>("No translation available", "No translation available")
                : new Pair<>(selectedTranslation.getName(), selectedTranslation.getDescription());
    }

    public PlannedPriceUpdate mapToPlannedPriceUpdate(PlannedPriceUpdateDTO priceUpdate, CostType costType) {
        return plannedPriceMapper.mapToEntity(priceUpdate, new PlannedPriceUpdateMappingContext(costType, appProperties.getPortTimezoneId()));
    }

    public List<TranslationDTO> mapToTranslationsDTOList(CostType costType) {
        return translationMapper.mapToDTOList(costType.getTranslations());
    }

    @Override
    public CostTypeDTO mapToDTO(CostType entity, CostTypeMappingContext context) {
        List<UnitDTO> units = entity.getUnits().stream().map(this::mapToDTO).toList();

        String unit = entity.getUnits().stream().collect(
                () -> new StringBuilder(entity.getCurrency()),
                (sb, u) -> sb.append("/").append(u.getName()),
                StringBuilder::append
        ).toString();

        List<String> quays = entity.getQuays().stream()
                .map(Quay::getBid).map(UUID::toString).collect(Collectors.toList());

        PlannedPriceUpdateDTO plannedPriceUpdate = entity.getPlannedPriceUpdate() != null
                ? plannedPriceMapper.mapToDTO(entity.getPlannedPriceUpdate(), new PlannedPriceUpdateMappingContext(entity, appProperties.getPortTimezoneId()))
                : null;

        Pair<String, String> nameAndDescription = nameAndDescriptionOfCostType(entity, context.preferredLocale());

        return CostTypeDTO.builder()
                .bid(entity.getBid())
                .name(nameAndDescription.getFirst())
                .description(nameAndDescription.getSecond())
                .price(entity.getPrice())
                .currency(entity.getCurrency())
                .intervalsNoaField(entity.getIntervalsNoaField())
                .intervals(costTypeIntervalMapper.mapToDTOList(entity.getIntervals(), null))
                .units(units)
                .unit(unit)
                .quayBids(quays)
                .type(entity.getCategory())
                .tag(entity.getTag())
                .plannedPriceUpdate(plannedPriceUpdate)
                .disabled(entity.isDisabled())
                .shippingDueRules(shippingDueRulesMapper.safeMapToDTO(entity.getShippingDueRules(), null))
                .build();
    }

    private List<Unit> getOrCreateUnits(List<UnitDTO> units) {
        List<Unit> existing = unitRepository.findAllByNameIn(
                units.stream().map(UnitDTO::getName).toList()
        );
        List<String> existingNames = existing.stream().map(Unit::getName).toList();

        List<Unit> toCreate = units.stream()
                .filter(u -> !existingNames.contains(u.getName()))
                .map(u -> new Unit(u.getName(), u.getDecimalPlaces(), u.getStepSize()))
                .toList();

        existing.addAll(unitRepository.saveAll(toCreate));

        return existing;
    }

    public CostType mapToEntity(CostTypeCreationDTO dto, CostTypeMapper.CostTypeMappingContext unused) {
        CostType ct = new CostType();
        ct.setTranslations(
                dto.getTranslations().stream()
                        .map(translationMapper::mapToEntity)
                        .toList()
        );
        ct.setPrice(dto.getPrice());
        ct.setCurrency(dto.getCurrency());
        ct.setIntervalsNoaField(dto.getIntervalsNoaField());
        ct.setIntervals(costTypeIntervalMapper.mapToEntityList(dto.getIntervals(), new CostTypeIntervalMapper.CostTypeIntervalMapperMappingContext(ct)));
        ct.setQuays(getMatchingQuays(dto));
        ct.setUnits(getOrCreateUnits(dto.getUnits()));
        ct.setCategory(dto.getType());
        ct.getTranslations().forEach(t -> t.setCostType(ct));
        ct.setShippingDueRules(shippingDueRulesMapper.safeMapToEntity(dto.getShippingDueRules(), new ShippingDueRulesMapper.ShippingDueRulesMappingContext(ct)));
        return ct;
    }

    private List<Quay> getMatchingQuays(CostTypeCreationDTO dto) {
        return quayRepository.findAllByBidIn(
                dto.getQuayBids()
                        .stream()
                        .map(UUID::fromString)
                        .toList()
        );
    }

    public UnitDTO mapToDTO(Unit unit) {
        return UnitDTO.builder()
                .name(unit.getName())
                .decimalPlaces(unit.getDecimalPlaces())
                .stepSize(unit.getStepSize())
                .build();
    }

    public List<UnitDTO> mapToDTO(List<Unit> units) {
        return units.stream()
                .map(this::mapToDTO)
                .toList();
    }
}
