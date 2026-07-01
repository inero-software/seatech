package pl.inero.seatech.noa.boundary.mappers;

import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.costtype.boundary.exceptions.CostTypeException;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.Unit;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.exceptions.NoaException;
import pl.inero.seatech.noa.control.repositories.CargoOperationsRepository;
import pl.inero.seatech.noa.control.repositories.ProposedDockingPositionRepository;
import pl.inero.seatech.noa.entity.CargoOperations;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.Ship;
import pl.inero.seatech.pricecalc.boundary.services.InvoiceDuesService;
import pl.inero.seatech.pricecalc.boundary.services.PriceCalculationService;
import pl.inero.seatech.quay.control.repositories.QuayRepository;
import pl.inero.seatech.quay.entity.Quay;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@Component
public class EntryMapper extends UniformDTOEntityMapper<Entry, EntryDTO, EntryMapper.EntryMappingContext> {

    private final QuayRepository quayRepository;
    private final ProvisionMapper provisionMapper;
    private final InvoiceDuesService invoiceDuesService;
    private final CargoOperationsRepository cargoOperationsRepository;
    private final ProposedDockingPositionRepository proposedDockingPositionRepository;
    private final ProposedDockingRepositoryMapper proposedDockingRepositoryMapper;

    public EntryMapper(QuayRepository quayRepository, PriceCalculationService priceCalculationService, ProvisionMapper provisionMapper, InvoiceDuesService invoiceDuesService, CargoOperationsRepository cargoOperationsRepository, ProposedDockingPositionRepository proposedDockingPositionRepository, ProposedDockingRepositoryMapper proposedDockingRepositoryMapper) {
        super();
        this.quayRepository = quayRepository;
        this.provisionMapper = provisionMapper;
        this.invoiceDuesService = invoiceDuesService;
        this.cargoOperationsRepository = cargoOperationsRepository;
        this.proposedDockingPositionRepository = proposedDockingPositionRepository;
        this.proposedDockingRepositoryMapper = proposedDockingRepositoryMapper;
    }

    public record EntryMappingContext(String timeZone, UserData issuer, Ship ship) {
    }

    @Override
    public EntryDTO mapToDTO(Entry entity, EntryMappingContext context) {
        return EntryDTO.builder()
                .noaBid(SafeAccess.getOrNull(entity.getNoa(), Noa::getBid))
                .bid(entity.getBid())
                .eta(DateUtils.localToZoned(entity.getEta(), context.timeZone()))
                .etd(DateUtils.localToZoned(entity.getEtd(), context.timeZone()))
                .aisArrival(DateUtils.localToZoned(entity.getAisArrival(), context.timeZone()))
                .aisDeparture(DateUtils.localToZoned(entity.getAisDeparture(), context.timeZone()))
                .maxDraftArrival(entity.getMaxDraftArrival())
                .maxDraftDeparture(entity.getMaxDraftDeparture())
                .completed(entity.getCompleted())
                .purpose(entity.getPurpose())
                .berthNumber(entity.getBerthNumber())
                .nextPort(entity.getNextPort())
                .nextPortCountryCode(entity.getNextPortCountryCode())
                .nextPortCode(entity.getNextPortCode())
                .lastPort(entity.getLastPort())
                .lastPortCountryCode(entity.getLastPortCountryCode())
                .lastPortCode(entity.getLastPortCode())
                .quayBid(SafeAccess.getOrNull(entity.getQuay(), Quay::getBid))
                .bollardFrom(entity.getBollardFrom())
                .bollardTo(entity.getBollardTo())
                .cargoOperations(SafeAccess.getOrNull(entity.getCargoOperations(), CargoOperations::getValue))
                .cargoOperationsNotes(entity.getCargoOperationsNotes())
                .remarks(entity.getRemarks())
                .invoiceDues(invoiceDuesService.getInvoiceDues(entity))
                .provisions(provisionMapper.mapToDTOList(entity.getProvisions()))
                .state(entity.getState())
                .rejectionComment(entity.getRejectionComment())
                .issuer(SafeAccess.getOrNull(entity.getIssuer(), UserData::getUserId))
                .issuerFullName(getIssuerFullName(entity))
                .issuerPortStaffMember(isIssuerPortStaffMember(entity))
                .companyId(SafeAccess.getOrNull(entity.getIssuerCompany(), Company::getId))
                .proposedDockingPosition(proposedDockingRepositoryMapper.mapToDTO(proposedDockingPositionRepository.findByEntry_Id(entity.getId()), new ProposedDockingRepositoryMapper.ProposedDockingPositionMappingContext(entity.getId())))
                .build();
    }

    private void validateCostTypesAndUnits(List<Unit> neededUnits, List<CostType> neededCostTypes) {
        if (!neededCostTypes.stream().allMatch(costType -> new HashSet<>(neededUnits).containsAll(costType.getUnits()))) {
            throw new CostTypeException(HttpStatus.BAD_REQUEST, "costtype.units.mismatch");
        }
    }

    @Override
    public Entry mapToEntity(EntryDTO dto, EntryMappingContext context) {
        CargoOperations cargoOperations = cargoOperationsRepository.findByValue(dto.getCargoOperations());
        if (cargoOperations == null) {
            throw new NoaException(HttpStatus.BAD_REQUEST, "Invalid cargo operations value: " + dto.getCargoOperations());
        }

        Entry entry = new Entry();
        entry.setEta(DateUtils.zonedToLocal(dto.getEta(), context.timeZone()));
        entry.setEtd(DateUtils.zonedToLocal(dto.getEtd(), context.timeZone()));
        entry.setAisArrival(DateUtils.zonedToLocal(dto.getAisArrival(), context.timeZone()));
        entry.setAisDeparture(DateUtils.zonedToLocal(dto.getAisDeparture(), context.timeZone()));
        entry.setMaxDraftArrival(dto.getMaxDraftArrival());
        entry.setMaxDraftDeparture(dto.getMaxDraftDeparture());
        entry.setCompleted(dto.isCompleted());
        entry.setPurpose(dto.getPurpose());
        entry.setNextPort(dto.getNextPort());
        entry.setNextPortCountryCode(dto.getNextPortCountryCode());
        entry.setNextPortCode(dto.getNextPortCode());
        entry.setLastPort(dto.getLastPort());
        entry.setLastPortCountryCode(dto.getLastPortCountryCode());
        entry.setLastPortCode(dto.getLastPortCode());
        entry.setRemarks(dto.getRemarks());
        entry.setCargoOperations(cargoOperations);
        entry.setCargoOperationsNotes(dto.getCargoOperationsNotes());
        entry.setBollardFrom(dto.getBollardFrom());
        entry.setBollardTo(dto.getBollardTo());
        entry.setQuay(quayRepository.findByBid(dto.getQuayBid()));
        entry.setState(dto.getState());
        entry.setRejectionComment(dto.getRejectionComment());
        entry.setIssuer(context.issuer);

        List<CostType> neededCostTypes = provisionMapper.getNeededCostTypes(dto);
        List<Unit> neededUnits = provisionMapper.getNeededUnits(dto);
        validateCostTypesAndUnits(neededUnits, neededCostTypes);

        entry.setProvisions(provisionMapper.mapToEntityList(
            dto.getProvisions(),
            new ProvisionMapper.ProvisionMappingContext(
                entry,
                neededCostTypes,
                neededUnits,
                context.ship
            )
        ));
        return entry;
    }

    private static String getIssuerFullName(Entry entry) {
        return Optional.ofNullable(entry.getIssuer())
                .map(UserData::getFullName)
                .orElse(StringUtils.EMPTY);
    }

    private static boolean isIssuerPortStaffMember(Entry entry) {
        return Optional.ofNullable(entry.getIssuer())
                .map(UserData::isPortStaffMember)
                .orElse(false);
    }
}
