package pl.inero.seatech.costtype.boundary.services;

import jakarta.annotation.Nullable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.seatech.account.boundary.services.AccountService;
import pl.inero.seatech.commons.utils.BigDecimalUtils;
import pl.inero.seatech.costtype.boundary.controllers.dto.*;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.boundary.mappers.CostTypeMapper;
import pl.inero.seatech.costtype.boundary.mappers.ShippingDueRulesMapper;
import pl.inero.seatech.costtype.config.PlannedPriceUpdater;
import pl.inero.seatech.costtype.control.repositories.CostTypeRepository;
import pl.inero.seatech.costtype.control.repositories.UnitRepository;
import pl.inero.seatech.costtype.entity.*;
import pl.inero.seatech.noa.boundary.services.NoaService;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.Provision;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.quay.entity.Quay;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CostTypeService {
    private final AccountService accountService;
    private final CostTypeRepository costTypeRepository;
    private final QuayRepository quayRepository;
    private final CostTypeMapper costTypeMapper;
    private final EntityManager entityManager;
    private final NoaService noaService;
    private final UnitRepository unitRepository;
    private final PlannedPriceUpdater plannedPriceUpdater;
    private final ShippingDueRulesMapper shippingDueRulesMapper;

    public List<CostTypeDTO> getCostTypes(CostCategory category, @Nullable String locale) {
        return getCostTypes(category, locale, false, null);
    }

    public List<CostTypeDTO> getCostTypes(CostCategory category, @Nullable String locale, boolean excludeDisabled, UUID noaBid) {
        if (locale == null) {
            locale = accountService.getCurrentUserLocale();
        }

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<CostType> query = cb.createQuery(CostType.class);
        Root<CostType> root = query.from(CostType.class);

        query.orderBy(cb.asc(root.get(CostType_.disabled)), cb.asc(root.get(CostType_.id)));

        List<Predicate> criteria = new ArrayList<>();

        if (category != null) criteria.add(cb.equal(root.get(CostType_.category), category));

        if (excludeDisabled && noaBid == null) criteria.add(cb.equal(root.get(CostType_.disabled), false));

        if (excludeDisabled && noaBid != null) {
            Noa noa = noaService.getNoaByBid(noaBid);
            if (noa == null) throw new CostTypeException(HttpStatus.NOT_FOUND, "costtype.notfound");

            List<UUID> acceptedDisabled = noa.getEntries().stream()
                    .flatMap(entry -> entry.getProvisions().stream())
                    .map(Provision::getCostType)
                    .map(CostType::getBid)
                    .toList();

            criteria.add(cb.or(
                    cb.equal(root.get(CostType_.disabled), false),
                    root.get(CostType_.bid).in(acceptedDisabled)
            ));
        }

        query.where(criteria.toArray(new Predicate[0]));
        query.orderBy(cb.asc(root.get(CostType_.disabled)), cb.asc(root.get(CostType_.priority)));

        List<CostType> costTypes = entityManager.createQuery(query).getResultList();
        return costTypeMapper.mapToDTOList(costTypes, new CostTypeMapper.CostTypeMappingContext(locale));
    }

    private List<CostType> getEditSubjects(List<CostTypeEditDTO> edits) {
        List<UUID> bids = edits.stream()
                .map(CostTypeEditDTO::getBid)
                .toList();

        boolean uniqueBids = edits.stream()
                .map(CostTypeEditDTO::getBid)
                .distinct()
                .count() == edits.size();

        if (!uniqueBids) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.duplicate.updates");
        }

        return costTypeRepository.findAllByBidIn(bids);
    }

    private void validateCostTypeEdits(List<CostType> entities, List<CostTypeEditDTO> edits) {
        boolean allEntitiesFound = entities.size() == edits.size();
        if (!allEntitiesFound) {
            throw new CostTypeException(HttpStatus.NOT_FOUND, "costtype.not.found");
        }
    }

    private boolean plannedPriceUpdateMatchesCurrentState(CostType ct, PlannedPriceUpdateDTO ppu) {
        if (ppu == null || ct == null) {
            return false;
        }

        if (ppu.getPrice() != null && ppu.getPrice().compareTo(ct.getPrice()) != 0) {
            return false;
        }

        if (ppu.getIntervals() != null) {
            if (ppu.getIntervals().size() != ct.getIntervals().size()) {
                return false;
            }

            return ppu.getIntervals().stream()
                    .allMatch(interval -> ct.getIntervals().stream()
                            .anyMatch(existingInterval -> BigDecimalUtils.nullableBigDecimalEquals(existingInterval.getFromValue(), interval.getFrom())
                                    && BigDecimalUtils.nullableBigDecimalEquals(existingInterval.getToValue(), interval.getTo())
                                    && BigDecimalUtils.nullableBigDecimalEquals(existingInterval.getPrice(), interval.getPrice())));
        }

        return true;
    }

    private void updateCostTypeQuays(CostType costType, CostTypeEditDTO edit, List<Quay> allQuays) {
        if (edit.getQuayBids() == null) {
            return;
        }

        List<Quay> quays = allQuays.stream()
                .filter(q -> edit.getQuayBids().contains(q.getBid().toString()))
                .collect(Collectors.toCollection(ArrayList::new)); // .toList() produces an immutable list, which makes hibernate fail
        costType.setQuays(quays);
    }

    private void updateCostTypeShippingDueRules(CostType costType, CostTypeEditDTO edit) {
        if (edit.getRules() == null) {
            return;
        }

        ShippingDueRules shippingDueRules = shippingDueRulesMapper.mapToEntity(edit.getRules(), new ShippingDueRulesMapper.ShippingDueRulesMappingContext(costType));
        costType.setShippingDueRules(shippingDueRules);
    }

    private void updateCostTypePriceUpdate(CostType costType, CostTypeEditDTO edit) {
        if (edit.getPriceUpdate() == null) {
            return;
        }


        if (plannedPriceUpdateMatchesCurrentState(costType, edit.getPriceUpdate())) {
            // if matches, cancel the update
            costType.setPlannedPriceUpdate(null);
        }
        else if (edit.getPriceUpdate().getDate().isBefore(ZonedDateTime.now())) {
            // if the date is in the past, update the cost type immediately
            plannedPriceUpdater.applyChanges(
                    costType,
                    edit.getPriceUpdate().getPrice(),
                    edit.getPriceUpdate().getIntervals()
            );
        }
        else {
            // otherwise, save a planned update
            PlannedPriceUpdate plannedPriceUpdate = costTypeMapper.mapToPlannedPriceUpdate(edit.getPriceUpdate(), costType);
            costType.setPlannedPriceUpdate(plannedPriceUpdate);
        }
    }

    /**
     * Only updates the Java object, doesn't save to the DB
     */
    private void updateCostType(CostType costType, CostTypeEditDTO edit, List<Quay> allQuays) {
        updateCostTypeQuays(costType, edit, allQuays);
        updateCostTypeShippingDueRules(costType, edit);
        updateCostTypePriceUpdate(costType, edit);
    }

    public void updateCostTypes(List<CostTypeEditDTO> edits) {
        List<CostType> costTypes = getEditSubjects(edits);
        validateCostTypeEdits(costTypes, edits);

        List<Quay> allQuays = quayRepository.findAll();

        for (CostType costType : costTypes) {
            CostTypeEditDTO edit = edits.stream()
                    .filter(e -> e.getBid().equals(costType.getBid()))
                    .findFirst()
                    .orElseThrow();

            if (costType.getCategory() != CostCategory.SHIPPING_DUE && edit.getRules() != null) {
                throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.shipping.due.rules.only");
            }

            updateCostType(costType, edit, allQuays);
        }

        costTypeRepository.saveAll(costTypes);
    }

    public CostTypeDTO getCostType(UUID bid, String locale) {
        CostType costType = costTypeRepository.findByBid(bid);
        return costTypeMapper.mapToDTO(costType, new CostTypeMapper.CostTypeMappingContext(locale));
    }

    public List<TranslationDTO> getCostTypeTranslations(UUID bid) {
        CostType costType = costTypeRepository.findByBid(bid);
        return costTypeMapper.mapToTranslationsDTOList(costType);
    }

    private void updateTranslation(CostType costType, TranslationDTO newTranslation) {
        Translation translation = costType.getTranslations().stream()
                .filter(t -> t.getLocale().equals(newTranslation.getLocale()))
                .findFirst()
                .orElse(null);

        if (translation != null) {
            // update existing
            translation.setName(newTranslation.getName());
            translation.setDescription(newTranslation.getDescription());
        } else {
            // create new
            translation = new Translation(
                    newTranslation.getName(),
                    newTranslation.getDescription(),
                    newTranslation.getLocale(),
                    costType
            );
            costType.getTranslations().add(translation);
        }
    }

    public void updateCostTypeTranslations(UUID bid, List<TranslationDTO> translations) {
        CostType costType = costTypeRepository.findByBid(bid);

        if (CostTypeTag.VARIABLE_ELECTRICITY.equals(costType.getTag())) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.translations.immutable");
        }

        translations.forEach(t -> updateTranslation(costType, t));
        costTypeRepository.save(costType);
    }

    private void validateRulesPresence(CostCategory category, ShippingDueRulesDTO dto) {
        if (category == CostCategory.SHIPPING_DUE && dto == null) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.shipping.due.rules.required");
        }
        if (category != CostCategory.SHIPPING_DUE && dto != null) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.shipping.due.rules.only");
        }
    }

    public void createCostType(CostTypeCreationDTO dto) {
        validateRulesPresence(dto.getType(), dto.getShippingDueRules());
        CostType ct = costTypeMapper.mapToEntity(dto, null);
        costTypeRepository.save(ct);
    }

    public void setCostTypeDisabled(UUID bid, boolean disabled) {
        CostType ct = costTypeRepository.findByBid(bid);
        ct.setDisabled(disabled);
        costTypeRepository.save(ct);
    }

    public void orderCostTypes(List<UUID> uuids) {
        List<CostType> costTypes = costTypeRepository.findAllByBidIn(uuids);
        List<CostType> ordered = new ArrayList<>();

        for (UUID uuid : uuids) {
            CostType ct = costTypes.stream()
                    .filter(c -> c.getBid().equals(uuid))
                    .findFirst()
                    .orElseThrow(() -> new CostTypeException(HttpStatus.NOT_FOUND, "costtype.not.found.single"));
            ordered.add(ct);
        }

        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).setPriority(i);
        }

        costTypeRepository.saveAll(ordered);
    }

    public List<UnitDTO> getUnits() {
        return costTypeMapper.mapToDTO(unitRepository.findAll());
    }
}
