package pl.inero.seatech.noa.boundary.services;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.config.AppProperties;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.boundary.mappers.ProposedDockingRepositoryMapper;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.ProposedDockingPositionRepository;
import pl.inero.seatech.noa.control.repositories.ProvisionRepository;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.noa.entity.ProposedDockingPosition;
import pl.inero.seatech.noa.entity.Provision;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntryService {
    private final AppProperties appProperties;
    private final ProvisionRepository provisionRepository;
    private final ProvisionService provisionService;
    private final AuthContext authContext;
    private final CargoOperationsRepository cargoOperationsRepository;
    private final ProposedDockingPositionRepository proposedDockingPositionRepository;
    private final ProposedDockingRepositoryMapper proposedDockingRepositoryMapper;

    public void updateEntry(@NotNull Entry entry, EntryDTO dto, boolean updateAisDates) {
        if (entry.getCompleted()) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "noa.entry.update.completed.forbidden");
        }

        CargoOperations cargoOperations = cargoOperationsRepository.findByValue(dto.getCargoOperations());
        if (cargoOperations == null) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid cargo operations value: " + dto.getCargoOperations());
        }

        BeanUtils.copyProperties(dto, entry, "completed", "berthNumber", "aisArrival", "aisDeparture", "cargoOperations");
        entry.setEta(DateUtils.zonedToLocal(dto.getEta(), appProperties.getPortTimezoneId()));
        entry.setEtd(DateUtils.zonedToLocal(dto.getEtd(), appProperties.getPortTimezoneId()));
        entry.setRejectionComment(dto.getRejectionComment());
        entry.setCargoOperations(cargoOperations);

        if (updateAisDates) {
            entry.setAisArrival(DateUtils.zonedToLocal(dto.getAisArrival(), appProperties.getPortTimezoneId()));
            entry.setAisDeparture(DateUtils.zonedToLocal(dto.getAisDeparture(), appProperties.getPortTimezoneId()));
        }

        if (entry.getProvisions() == null) {
            entry.setProvisions(new ArrayList<>());
        }
        if (canEditOnlyCargoAmount(entry)) {
            List<Provision> cargoProvisions = entry.getProvisions().stream()
                    .filter(p -> p.getCostType().getCategory() == CostCategory.COMMODITY_DUE)
                    .toList();
            provisionService.updateAmountsOnly(cargoProvisions, dto.getProvisions(), entry.getNoa().getShip());
        } else {
            List<Provision> provisions = entry.getProvisions();
            provisions.clear();
            provisions.addAll(provisionService.getProvisions(entry, dto));
            provisionRepository.saveAll(entry.getProvisions());
        }

        // Save proposed location if provided in the DTO
        saveProposedDockingPosition(entry, dto);
    }

    public void saveProposedDockingPosition(Entry entry, EntryDTO dto) {
        if (dto.getProposedDockingPosition() != null && entry.getId() > 0) {
            ProposedDockingPosition proposedDockingPosition = proposedDockingPositionRepository.findByEntry_Id(entry.getId());
            if (proposedDockingPosition == null) {
                proposedDockingPosition = proposedDockingRepositoryMapper.mapToEntity(
                    dto.getProposedDockingPosition(),
                    new ProposedDockingRepositoryMapper.ProposedDockingPositionMappingContext(entry.getId())
                );
            } else {
                proposedDockingPosition.setWidth(dto.getProposedDockingPosition().getWidth());
                proposedDockingPosition.setHeight(dto.getProposedDockingPosition().getHeight());
                proposedDockingPosition.setX(dto.getProposedDockingPosition().getX());
                proposedDockingPosition.setY(dto.getProposedDockingPosition().getY());
                proposedDockingPosition.setRotation(dto.getProposedDockingPosition().getRotation());
            }
            proposedDockingPositionRepository.save(proposedDockingPosition);
        }
    }

    public boolean canEditOnlyCargoAmount(Entry entry) {
        UUID userId = UUID.fromString(authContext.getSubject());
        UUID issuerId = SafeAccess.getOrNull(entry.getIssuer(), UserData::getUserId);
        return authContext.isUserInAnyRole(Roles.ROLE_SHIP_ADMIN, Roles.ROLE_SHIPPING_AGENT) &&
                entry.getState() == NoaState.NOTICED_ABT_DEPARTURE &&
                Objects.equals(issuerId, userId);
    }

}
